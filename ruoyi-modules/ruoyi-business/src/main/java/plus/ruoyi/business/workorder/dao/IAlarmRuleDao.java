package plus.ruoyi.business.workorder.dao;

import plus.ruoyi.business.workorder.domain.AlarmRule;
import plus.ruoyi.business.workorder.domain.bo.AlarmRuleBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Collection;
import java.util.List;

/**
 * 告警规则 DAO接口
 *
 */
public interface IAlarmRuleDao extends IBaseDao<AlarmRule> {

    /**
     * 根据业务对象构建查询条件
     *
     * @param bo 业务对象
     * @return 查询条件
     */
    PlusLambdaQuery<AlarmRule> buildQueryWrapper(AlarmRuleBo bo);

    /**
     * 按「算法 + 识别结果编码」查询唯一一条启用规则
     * <p>
     * 唯一性由库层唯一索引保证，这里取第一条只为兜底，不会出现多条。
     *
     * @param algoId    识别算法ID
     * @param alarmType 识别结果编码
     * @return 命中的规则，没有则返回 null
     */
    AlarmRule getEnabledByAlgoAndResult(Long algoId, String alarmType);

    /**
     * 按「算法 + 识别结果编码」查询启用规则，并限制在给定规则白名单内
     * <p>
     * 抽帧策略上勾选的告警规则就是这里的白名单：策略只想让识别结果命中自己绑的规则，
     * 没绑的规则即便算法与结果完全一致也不该触发告警。
     *
     * @param algoId    识别算法ID
     * @param alarmType 识别结果编码
     * @param allowedIds 允许命中的规则ID集合；为 null 表示不限制；为空集合表示一条都不允许（返回 null）
     * @return 命中的规则，没有则返回 null
     */
    AlarmRule getEnabledByAlgoAndResult(Long algoId, String alarmType, Collection<Long> allowedIds);

    /**
     * 查询全部启用规则
     *
     * @return 启用的规则列表
     */
    List<AlarmRule> listEnabled();

    /**
     * 检查「算法 + 识别结果」组合是否已被某条规则占用
     * <p>
     * 停用的规则同样占用，避免启用时撞上库层唯一索引。
     *
     * @param algoId    识别算法ID
     * @param alarmType 识别结果编码
     * @param excludeId 排除的规则ID（修改时传自身ID）
     * @return 占用的规则，没有则返回 null
     */
    AlarmRule getOccupant(Long algoId, String alarmType, Long excludeId);
}
