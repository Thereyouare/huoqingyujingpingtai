package plus.ruoyi.business.nodemanage.dao;

import plus.ruoyi.business.nodemanage.domain.NodeMetric;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.Date;

/**
 * 节点性能数据访问接口
 *
 */
public interface INodeMetricDao extends IBaseDao<NodeMetric> {

    /**
     * 分页取某节点最近 N 小时的采样点（按采集时间倒序，表格先看最新）
     * <p>
     * 详情页的采样表格必须走分页：30 秒一个采样点，24 小时就是近三千行，
     * 一次性全量查出来既慢又占内存。
     *
     * @param nodeId    节点ID
     * @param begin     起始时间
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    PageResult<NodeMetric> pageByNode(Long nodeId, Date begin, PageQuery pageQuery);

    /**
     * 取某节点最近一条采样点（节点详情顶部实时值）
     *
     * @param nodeId 节点ID
     * @return 采样点或 null
     */
    NodeMetric getLatest(Long nodeId);
}
