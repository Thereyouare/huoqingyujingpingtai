package plus.ruoyi.business.framestrategy.dao;

import plus.ruoyi.business.framestrategy.domain.FrameStrategy;
import plus.ruoyi.business.framestrategy.domain.bo.FrameStrategyBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 抽帧策略数据访问接口
 *
 */
public interface IFrameStrategyDao extends IBaseDao<FrameStrategy> {

    /**
     * 根据业务对象构建查询条件（策略列表 / 总览筛选）
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    PlusLambdaQuery<FrameStrategy> buildQueryWrapper(FrameStrategyBo bo);

    /**
     * 查询全部生效策略（status=1），按 id 升序
     * <p>
     * 调度与解析都按这个顺序取，保证「设备命中多条策略时取最早创建的那条」这条规则只有一个实现。
     *
     * @return 生效策略列表
     */
    List<FrameStrategy> listEffective();

    /**
     * 判断策略名是否已存在（排除自身）
     *
     * @param strategyName 策略名称
     * @param excludeId    排除的策略ID，可为 null
     * @return 是否存在
     */
    boolean existsByName(String strategyName, Long excludeId);

    /**
     * 统计某条策略覆盖的设备数（按关联分组里的设备去重）
     *
     * @param strategyId 策略ID
     * @return 设备数
     */
    long countDevicesByStrategy(Long strategyId);

    /**
     * 按策略ID集合查询（用于把关联行的 strategyId 批量翻译成策略）
     *
     * @param strategyIds 策略ID集合
     * @return 策略列表
     */
    List<FrameStrategy> listByStrategyIds(List<Long> strategyIds);

    /**
     * 统计某算法被多少条策略引用（整词匹配 algo_ids 逗号串）
     *
     * @param algoId 算法ID
     * @return 策略数
     */
    long countByAlgoId(Long algoId);
}
