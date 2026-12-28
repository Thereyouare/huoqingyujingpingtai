package plus.ruoyi.business.workorder.service;

import plus.ruoyi.business.workorder.domain.bo.RuleMatchContext;
import plus.ruoyi.business.workorder.domain.vo.RuleMatchResultVo;

/**
 * 告警规则匹配器
 * <p>
 * 职责：拿一次识别结果，找出它对应的唯一一条告警规则，并判定这次是否构成正式告警。
 * <p>
 * 匹配口径（不要改，改了会直接影响告警是否产生）：
 * <ol>
 *   <li>规则用「算法 + 识别结果编码」唯一定位，查不到就是未命中，不遍历其他规则比较等级；</li>
 *   <li>置信度低于规则 {@code min_confidence} 视为未命中；</li>
 *   <li>统计判定窗口内该规则的历史命中次数，<b>抑制记录也要计入</b>，
 *       只数正式告警会让规则永远凑不满连续命中次数而形同失效；</li>
 *   <li>累计次数达到 {@code consecutive_hits} 时构成正式告警，否则本次记为抑制。</li>
 * </ol>
 * 规则不绑定设备分组，分组只用于派发时找负责人与统计。
 *
 */
public interface IAlarmRuleMatcher {

    /**
     * 匹配规则并判定是否构成正式告警。
     *
     * @param context 匹配上下文，必须带 algo 与 alarmType
     * @return 匹配结果；未命中任何规则时不抛异常，返回 {@code alarm=false} 的结果
     */
    RuleMatchResultVo match(RuleMatchContext context);
}
