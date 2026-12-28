package plus.ruoyi.business.framestrategy.dao;

import plus.ruoyi.business.framestrategy.domain.FrameTask;
import plus.ruoyi.business.framestrategy.domain.bo.FrameTaskQuery;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Map;
import java.util.Date;
import java.util.List;

/**
 * 抽帧任务数据访问接口
 *
 */
public interface IFrameTaskDao extends IBaseDao<FrameTask> {

    /**
     * 根据业务对象构建查询条件
     *
     * @param query 查询参数
     * @return 查询条件
     */
    PlusLambdaQuery<FrameTask> buildQueryWrapper(FrameTaskQuery query);

    /**
     * 取某设备尚未结束的任务（状态 0/1/2 且创建时间在容差窗口内）
     * <p>
     * 用「创建时间」而不是「结束时间」判断超时：一个卡死的线程不会写结束时间，
     * 只看结束时间会让这台设备永久跳过。
     *
     * @param deviceId       设备主键
     * @param createdAfter   创建时间不早于该时刻才算「还在跑」
     * @return 未结束任务，没有返回 null
     */
    FrameTask getUnfinishedByDevice(Long deviceId, Date createdAfter);

    /**
     * 按任务号取任务（投递后执行侧回查）
     *
     * @param taskNo 任务号
     * @return 任务，不存在返回 null
     */
    FrameTask getByTaskNo(String taskNo);

    /**
     * 按轮次取任务（轮次汇总用）
     *
     * @param roundNo 轮次号
     * @return 任务列表
     */
    List<FrameTask> listByRound(String roundNo);

    /**
     * 取当天已用的最大任务序号（任务号末 6 位）
     * <p>
     * 任务号带唯一索引，序号必须当天全局递增；跳过与取流失败的行同样要占号，
     * 所以只能从库里续号，不能按「本轮已生成多少条」推算。
     *
     * @param taskNoPrefix 任务号前缀（FT + yyyyMMdd）
     * @return 已用的最大序号，当天还没有任务时返回 0
     */
    int maxSeqOfDay(String taskNoPrefix);

    /**
     * 物理删除某时刻之前的任务明细（调度页「明细保留天数」到期清理）
     *
     * @param before 截止时刻
     * @return 删除行数
     */
    int deleteBefore(Date before);

    /**
     * 统计某节点上尚未结束的任务数（删除/停用节点前的拦截条件）
     * <p>
     * 任务表里记的是执行节点的**主键**（{@code node_id}，关联节点注册表）：
     * 节点标识统一取注册表主键（1218 消息留痕 R2 口径），名字会改、主键稳定。
     *
     * @param nodeId 节点主键
     * @return 未结束（状态 0/1/2）的任务数
     */
    long countUnfinishedByNode(Long nodeId);

    /**
     * 统计某策略名下各状态的任务数（策略抽帧详情的状态数量条）
     * <p>
     * 归属按生成时刻快照（strategy_id），聚合在库端完成，任务量大时不能把列表载入内存再统计。
     *
     * @param strategyId 策略主键
     * @return 任务状态 -> 任务数
     */
    Map<Integer, Long> countByStatusOfStrategy(Long strategyId);
}
