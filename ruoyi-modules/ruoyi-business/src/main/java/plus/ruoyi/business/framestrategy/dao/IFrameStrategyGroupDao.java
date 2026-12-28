package plus.ruoyi.business.framestrategy.dao;

import plus.ruoyi.business.framestrategy.domain.FrameStrategyGroup;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;

import java.util.Collection;
import java.util.List;

/**
 * 抽帧策略-分组关联数据访问接口
 *
 */
public interface IFrameStrategyGroupDao extends IBaseDao<FrameStrategyGroup> {

    /**
     * 查询某条策略关联的分组
     *
     * @param strategyId 策略ID
     * @return 关联行列表
     */
    List<FrameStrategyGroup> listByStrategyId(Long strategyId);

    /**
     * 查询若干分组当前绑定了哪些策略（解析生效策略用；同一分组可被多条策略绑定）
     *
     * @param groupIds 分组ID集合
     * @return 关联行列表
     */
    List<FrameStrategyGroup> listByGroupIds(Collection<Long> groupIds);

    /**
     * 删除某条策略的全部分组关联（物理删除：关联行没有保留价值，逻辑删会撞唯一键）
     *
     * @param strategyId 策略ID
     * @return 影响行数
     */
    int deleteByStrategyId(Long strategyId);

    /**
     * 查询全部分组关联（调度预取用，400 台设备不该每条都查一次）
     *
     * @return 关联行列表
     */
    List<FrameStrategyGroup> listAllRelations();
}
