package plus.ruoyi.business.nodemanage.service;

import plus.ruoyi.business.nodemanage.domain.bo.FrameNodeBo;
import plus.ruoyi.business.nodemanage.domain.bo.NodeGroupBo;
import plus.ruoyi.business.nodemanage.domain.bo.NodeHeartbeatBo;
import plus.ruoyi.business.nodemanage.domain.vo.FrameNodeVo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeDetailVo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeGroupVo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeHeartbeatResultVo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeStatVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.Collection;
import java.util.List;

/**
 * 节点登记与启停服务
 *
 */
public interface IFrameNodeService {

    /**
     * 分页查询节点
     *
     * @param bo        查询参数（名称模糊 / 分组多选 / 启用状态 / 运行状态 / 关键字）
     * @param pageQuery 分页参数
     * @return 分页结果（含「能否停用」「能否迁移」两个后端算好的标记）
     */
    PageResult<FrameNodeVo> page(FrameNodeBo bo, PageQuery pageQuery);

    /**
     * 查询单个节点
     *
     * @param id 节点ID
     * @return 节点；不存在抛业务异常
     */
    FrameNodeVo get(Long id);

    /**
     * 节点详情：基本信息 + 订阅关系 + 最近事件 + 命中策略
     * <p>
     * 性能采样点不在这里返回，由分页接口单独取。
     *
     * @param id 节点ID
     * @return 详情
     */
    NodeDetailVo getDetail(Long id);

    /**
     * 手工登记节点（也用于单机环境预置）
     *
     * @param bo 节点信息
     * @return 新增的节点ID
     */
    Long add(FrameNodeBo bo);

    /**
     * 修改节点
     *
     * @param bo 节点信息
     * @return 影响条数
     */
    int update(FrameNodeBo bo);

    /**
     * 批量删除节点：有在途任务时逐个拒绝
     *
     * @param ids 节点ID集合
     * @return 删除条数
     */
    int batchDelete(Collection<Long> ids);

    /**
     * 启用/停用节点：停用前强制校验在途任务
     *
     * @param id           节点ID
     * @param enableStatus 1启用 0停用
     * @return 影响条数
     */
    int changeStatus(Long id, String enableStatus);

    /**
     * 顶部指标卡
     *
     * @return 统计结果
     */
    NodeStatVo getStatistics();

    /**
     * 心跳上报入口：首次即注册
     *
     * @param bo 上报内容
     * @return 本次生效的采集配置与熔断态
     */
    NodeHeartbeatResultVo heartbeat(NodeHeartbeatBo bo);

    /**
     * 分组树
     *
     * @return 顶级分组列表（带 children）
     */
    List<NodeGroupVo> listGroups();

    /**
     * 判定心跳超时的节点为失联
     * <p>
     * 执行端挂了就不再上报，「谁都不上报」只能由控制面这个旁观者发现，
     * 所以失联判定留在控制面（采集反过来由执行端写库）。
     *
     * @return 本轮判为失联的节点数
     */
    int judgeOffline();

    /**
     * 判定心跳已恢复的失联节点为正常
     *
     * @return 本轮判为恢复的节点数
     */
    int judgeRecover();

    /**
     * 对账并补发订阅指令
     * <p>
     * 执行端心跳里带的是「实际生效的订阅清单」，与库里的管道清单不一致就补发一次 switchTopic。
     * 同节点 60 秒内最多补发一次，避免两边配置都没问题但一直对不上时刷指令。
     *
     * @return 本轮下发指令的节点数
     */
    int syncSubscribeTopics();

    /**
     * 手动下发订阅清单（立即生效，不等巡检）
     * <p>
     * 与 {@link #syncSubscribeTopics()} 走同一条指令通道，区别只是由人触发：
     * 巡检是「发现不一致再补发」，这里是「运维现在就要它改」。
     * 下发前会把清单写回 {@code b_frame_node.subscribe_topics}，
     * 否则下一轮巡检看到「表里还是旧值」会再发一次同样的指令。
     *
     * @param nodeId 节点主键
     * @param topics 完整订阅清单，逗号分隔；留空表示停止订阅
     * @param reason 下发原因，记入节点事件
     * @return 执行端是否确认收到
     */
    boolean pushSubscribe(Long nodeId, String topics, String reason);

    /**
     * 新增分组
     *
     * @param bo 分组信息
     * @return 新增的分组ID
     */
    Long addGroup(NodeGroupBo bo);

    /**
     * 修改分组
     *
     * @param bo 分组信息
     * @return 影响条数
     */
    int updateGroup(NodeGroupBo bo);

    /**
     * 删除分组：分组下有节点时拒绝
     *
     * @param ids 分组ID集合
     * @return 删除条数
     */
    int batchDeleteGroup(Collection<Long> ids);
}
