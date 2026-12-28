package plus.ruoyi.business.nodemanage.service;

import plus.ruoyi.business.nodemanage.domain.vo.NodeMetricVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

/**
 * 节点性能采集服务
 *
 */
public interface INodeMetricService {

    /**
     * 分页查询某节点最近 N 小时的采样点（带阈值线）
     * <p>
     * 详情页表格只能走分页：30 秒一个采样点，24 小时近三千行，全量查询没有意义。
     *
     * @param nodeId    节点ID
     * @param hours     取最近多少小时，非法值按 24 处理
     * @param pageQuery 分页参数
     * @return 分页结果（按采集时间倒序）
     */
    PageResult<NodeMetricVo> pageMetrics(Long nodeId, int hours, PageQuery pageQuery);

    /**
     * 采集本机一次并落库【执行端实现，控制面已停用】
     * <p>
     * 指标由执行端自己写 {@code b_node_metric}（心跳直写库），控制面不再有任何定时任务调用本方法——
     * 它采的永远是「调用方所在进程」的资源，留在控制面只会把控制面自己登记成一个节点。
     * 此处保留声明仅为兼容编译期引用，没有调用方后应连同实现一起删除。
     *
     * @return 落库条数（未到采集间隔时返回 0）
     */
    int collect();

    /**
     * 按各节点 metricKeepDays 清理过期指标（物理删除）
     *
     * @return 删除条数
     */
    int cleanExpired();
}
