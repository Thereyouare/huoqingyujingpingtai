package plus.ruoyi.business.workorder.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.workorder.dao.IAlarmRuleDao;
import plus.ruoyi.business.workorder.dao.IAlarmTicketDao;
import plus.ruoyi.business.workorder.domain.AlarmRule;
import plus.ruoyi.business.workorder.domain.AlarmTicket;
import plus.ruoyi.business.workorder.domain.bo.RuleMatchContext;
import plus.ruoyi.business.workorder.domain.vo.RuleMatchResultVo;
import plus.ruoyi.business.workorder.enums.AlarmLevelEnum;
import plus.ruoyi.business.workorder.enums.AlarmTicketStatusEnum;
import plus.ruoyi.business.workorder.service.IAlarmRuleMatcher;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Date;
import java.util.concurrent.TimeUnit;

/**
 * 告警规则匹配器实现
 * <p>
 * 输入一条识别结果（算法 + 识别结果编码 + 置信度 + 告警时间），输出「是否构成正式告警、等级是多少、是否抑制」。
 * 匹配是五级串联判定，任何一级不通过都不会产生告警：
 * <ol>
 *   <li>算法与识别结果编码为空 → 无规则；</li>
 *   <li>在抽帧策略绑定的规则白名单内找启用规则，白名单为空表示这条链路只识别不告警；</li>
 *   <li>置信度低于规则阈值 → 不命中，也不计入连续命中；</li>
 *   <li>统计判定窗口内的历史命中次数，加上本次得到累计命中数；</li>
 *   <li>累计命中数达到规则要求的连续命中次数才告警，否则记为「抑制」——抑制记录同样入库，
 *       它占住这次命中，下一次命中才能继续累加。</li>
 * </ol>
 * <p>
 * 两条不可动摇的口径，改动前务必读懂：
 * <ol>
 *   <li>规则按「算法 + 识别结果编码」唯一命中，不遍历规则比较等级；</li>
 *   <li>统计历史命中时<b>必须包含抑制记录（suppressed 0 和 1 都算）</b>。
 *       抑制记录本身就是中间命中，如果只数正式告警，累计次数永远是 0 或 1，
 *       连续命中次数大于 1 的规则会永远不触发，规则形同失效；</li>
 *   <li>抑制标记对外完全不可见，这里只负责算出来，不往外传。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlarmRuleMatcherImpl implements IAlarmRuleMatcher {

    private final IAlarmRuleDao alarmRuleDao;

    private final IAlarmTicketDao alarmTicketDao;

    /**
     * 默认连续命中次数：规则未配置时按 1 次处理，即一次命中就告警
     */
    private static final int DEFAULT_CONSECUTIVE_HITS = 1;

    /**
     * 默认判定窗口（分钟）：规则未配置时按 10 分钟处理
     */
    private static final int DEFAULT_JUDGE_WINDOW_MINUTES = 10;

    /**
     * 匹配规则并判定是否构成正式告警
     * <p>
     * 规则未配置连续命中次数与判定窗口时取默认值（1 次、10 分钟），即「一命中就告警」；
     * 阈值与窗口只在规则上配置，匹配器本身不留全局可调参数，避免同一份配置出现两个来源。
     *
     * @param context 匹配上下文（算法、识别结果编码、置信度、告警时间、规则白名单）
     * @return 匹配结果，未命中时也返回结果对象，不返回 null
     */
    @Override
    public RuleMatchResultVo match(RuleMatchContext context) {
        if (context == null || context.getAlgoId() == null || StringUtils.isBlank(context.getAlarmType())) {
            return RuleMatchResultVo.noRule("算法或识别结果编码为空");
        }

        AlarmRule rule = alarmRuleDao.getEnabledByAlgoAndResult(context.getAlgoId(), context.getAlarmType(),
            context.getAllowedRuleIds());
        if (rule == null) {
            // 白名单为空说明这条链路（抽帧策略）压根没绑规则，解释清楚比只说「未找到规则」有用
            String hint = context.getAllowedRuleIds() != null && context.getAllowedRuleIds().isEmpty()
                ? "（所属抽帧策略未绑定告警规则，只识别不告警）" : "";
            String algoText = StringUtils.isNotBlank(context.getAlgoName())
                ? context.getAlgoName() : String.valueOf(context.getAlgoId());
            return RuleMatchResultVo.noRule("未找到启用的告警规则：算法[" + algoText
                + "] 识别结果[" + context.getAlarmType() + "]" + hint);
        }

        // 置信度不达标直接视为不命中，不构成告警也不计入连续命中
        if (!passConfidence(rule, context.getConfidence())) {
            RuleMatchResultVo result = RuleMatchResultVo.noRule("置信度[" + context.getConfidence()
                + "]低于规则阈值[" + rule.getMinConfidence() + "]");
            result.setRule(rule);
            return result;
        }

        int requiredHits = rule.getConsecutiveHits() == null || rule.getConsecutiveHits() < 1
            ? DEFAULT_CONSECUTIVE_HITS : rule.getConsecutiveHits();

        // 本次是第 1 次命中，再叠加窗口内已有的历史命中次数
        int historyHits = countHistoryHits(rule, context);
        int hitCount = historyHits + 1;

        RuleMatchResultVo result = new RuleMatchResultVo();
        result.setRule(rule);
        result.setLevel(rule.getLevel());
        result.setHitCount(hitCount);
        result.setRequiredHits(requiredHits);

        if (hitCount >= requiredHits) {
            result.setAlarm(true);
            result.setSuppressed(false);
            result.setReason("连续命中[" + hitCount + "/" + requiredHits + "]达到阈值");
        } else {
            result.setAlarm(false);
            result.setSuppressed(true);
            result.setReason("连续命中[" + hitCount + "/" + requiredHits + "]未达阈值，记为抑制");
        }
        return result;
    }

    /**
     * 判断置信度是否达到规则阈值。规则未配置阈值时不限制。
     * <p>
     * 置信度缺失按 0 处理：宁可把一次没有分数的识别当成不达标，也不要凭空缺的数值触发紧急告警。
     *
     * @param rule       规则
     * @param confidence 本次置信度
     * @return 达标返回 true
     */
    private boolean passConfidence(AlarmRule rule, Double confidence) {
        if (rule.getMinConfidence() == null) {
            return true;
        }
        // 置信度缺失时按 0 处理：宁可不报警，也不要拿无依据的分数触发一次紧急告警
        double actual = confidence == null ? 0D : confidence;
        return actual >= rule.getMinConfidence();
    }

    /**
     * 统计判定窗口内该规则的历史命中次数
     * <p>
     * 窗口按「本次告警时间往前推 N 分钟」计算，而不是按入库时间：一次告警的连续命中
     * 由画面里真实发生的时刻决定，补投或延迟到达的结果不该改变窗口归属。
     * 告警时间缺失时退回当前时间。
     * <p>
     * 必须把抑制记录算进来，否则连续命中次数永远凑不满，见类注释第 2 条。
     *
     * @param rule    命中的规则
     * @param context 匹配上下文
     * @return 历史命中次数（不含本次）
     */
    private int countHistoryHits(AlarmRule rule, RuleMatchContext context) {
        int windowMinutes = rule.getJudgeWindowMinutes() == null || rule.getJudgeWindowMinutes() < 1
            ? DEFAULT_JUDGE_WINDOW_MINUTES : rule.getJudgeWindowMinutes();

        long nowMillis = context.getAlarmTimeMillis() == null
            ? System.currentTimeMillis() : context.getAlarmTimeMillis();
        Date windowStart = new Date(nowMillis - TimeUnit.MINUTES.toMillis(windowMinutes));

        PlusLambdaQuery<AlarmTicket> lqw = PlusLambdaQuery.of();
        lqw.eq(AlarmTicket::getMatchRuleId, rule.getId());
        lqw.ge(AlarmTicket::getAlarmTime, windowStart);
        // 只统计落在判定窗口里的记录；刻意不按 suppressed 过滤，抑制记录也是中间命中
        Long count = alarmTicketDao.count(lqw);
        return count == null ? 0 : count.intValue();
    }
}
