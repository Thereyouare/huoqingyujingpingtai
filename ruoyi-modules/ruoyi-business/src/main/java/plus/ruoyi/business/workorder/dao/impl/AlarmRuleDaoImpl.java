package plus.ruoyi.business.workorder.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.workorder.dao.IAlarmRuleDao;
import plus.ruoyi.business.workorder.domain.AlarmRule;
import plus.ruoyi.business.workorder.domain.bo.AlarmRuleBo;
import plus.ruoyi.business.workorder.mapper.AlarmRuleMapper;
import plus.ruoyi.common.core.dict.DictEnableStatus;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 告警规则数据访问实现
 *
 */
@Repository
public class AlarmRuleDaoImpl extends BaseDaoImpl<AlarmRuleMapper, AlarmRule> implements IAlarmRuleDao {

    /**
     * 构建查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    @Override
    public PlusLambdaQuery<AlarmRule> buildQueryWrapper(AlarmRuleBo bo) {
        Map<String, Object> params = bo.getParams();
        PlusLambdaQuery<AlarmRule> lqw = PlusLambdaQuery.of();

        lqw.eq(AlarmRule::getId, bo.getId());
        lqw.like(AlarmRule::getRuleName, bo.getRuleName());
        lqw.eq(AlarmRule::getAlgoId, bo.getAlgoId());
        lqw.eq(AlarmRule::getAlarmType, bo.getAlarmType());
        lqw.eq(AlarmRule::getLevel, bo.getLevel());
        lqw.eq(AlarmRule::getStatus, bo.getStatus());
        lqw.between(AlarmRule::getCreateTime, params.get("beginCreateTime"), params.get("endCreateTime"));

        // 模糊搜索多字段
        String searchValue = bo.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.and(w -> w
                .likeCast(AlarmRule::getId, searchValue)
                .or().like(AlarmRule::getRuleName, searchValue)
                .or().like(AlarmRule::getAlarmType, searchValue)
                .or().like(AlarmRule::getRemark, searchValue)
            );
        }

        return lqw;
    }

    /**
     * 按「算法 + 识别结果编码」查询唯一一条启用规则
     *
     * @param algoId    识别算法ID
     * @param alarmType 识别结果编码
     * @return 命中的规则，没有则返回 null
     */
    @Override
    public AlarmRule getEnabledByAlgoAndResult(Long algoId, String alarmType) {
        return getEnabledByAlgoAndResult(algoId, alarmType, null);
    }

    /**
     * 按「算法 + 识别结果编码」查询启用规则，并限制在给定规则白名单内
     *
     * @param algoId     识别算法ID
     * @param alarmType  识别结果编码
     * @param allowedIds 允许命中的规则ID集合；null 不限制；空集合一条都不允许
     * @return 命中的规则，没有则返回 null
     */
    @Override
    public AlarmRule getEnabledByAlgoAndResult(Long algoId, String alarmType, Collection<Long> allowedIds) {
        // 空集合代表「策略没绑任何规则」：此时识别结果只做记录，不该产生告警，直接短路
        if (allowedIds != null && allowedIds.isEmpty()) {
            return null;
        }
        PlusLambdaQuery<AlarmRule> lqw = PlusLambdaQuery.of();
        lqw.eq(AlarmRule::getAlgoId, algoId);
        lqw.eq(AlarmRule::getAlarmType, alarmType);
        lqw.eq(AlarmRule::getStatus, DictEnableStatus.ENABLE.getValue());
        if (allowedIds != null) {
            lqw.in(AlarmRule::getId, allowedIds);
        }
        return getOne(lqw);
    }

    /**
     * 查询全部启用规则
     *
     * @return 启用的规则列表
     */
    @Override
    public List<AlarmRule> listEnabled() {
        PlusLambdaQuery<AlarmRule> lqw = PlusLambdaQuery.of();
        lqw.eq(AlarmRule::getStatus, DictEnableStatus.ENABLE.getValue());
        lqw.orderByDesc(AlarmRule::getId);
        return list(lqw);
    }

    /**
     * 检查「算法 + 识别结果」组合是否已被某条规则占用
     *
     * @param algoId    识别算法ID
     * @param alarmType 识别结果编码
     * @param excludeId 排除的规则ID
     * @return 占用的规则，没有则返回 null
     */
    @Override
    public AlarmRule getOccupant(Long algoId, String alarmType, Long excludeId) {
        PlusLambdaQuery<AlarmRule> lqw = PlusLambdaQuery.of();
        lqw.eq(AlarmRule::getAlgoId, algoId);
        lqw.eq(AlarmRule::getAlarmType, alarmType);
        if (excludeId != null) {
            lqw.ne(AlarmRule::getId, excludeId);
        }
        return getOne(lqw);
    }
}
