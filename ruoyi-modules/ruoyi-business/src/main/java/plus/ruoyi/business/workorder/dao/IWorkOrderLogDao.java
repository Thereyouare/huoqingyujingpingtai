package plus.ruoyi.business.workorder.dao;

import plus.ruoyi.business.workorder.domain.WorkOrderLog;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 工单留痕 DAO接口
 *
 */
public interface IWorkOrderLogDao extends IBaseDao<WorkOrderLog> {

    /**
     * 按工单ID查询全部留痕，按时间正序（ID 自增即时间序），供详情页时间轴使用
     *
     * @param workOrderId 工单ID
     * @return 留痕列表，无记录时返回空列表
     */
    List<WorkOrderLog> listByWorkOrderId(Long workOrderId);

    /**
     * 构建查询条件
     *
     * @param workOrderId 工单ID，可为空
     * @param nodeType    环节编码，可为空
     * @return 查询条件
     */
    PlusLambdaQuery<WorkOrderLog> buildQueryWrapper(Long workOrderId, String nodeType);
}
