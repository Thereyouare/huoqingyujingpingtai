package plus.ruoyi.business.workorder.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.workorder.dao.IWorkOrderLogDao;
import plus.ruoyi.business.workorder.domain.WorkOrderLog;
import plus.ruoyi.business.workorder.mapper.WorkOrderLogMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 工单留痕数据访问实现
 *
 */
@Repository
public class WorkOrderLogDaoImpl extends BaseDaoImpl<WorkOrderLogMapper, WorkOrderLog> implements IWorkOrderLogDao {

    /**
     * 按工单ID查询全部留痕，按时间正序
     *
     * @param workOrderId 工单ID
     * @return 留痕列表，无记录时返回空列表
     */
    @Override
    public List<WorkOrderLog> listByWorkOrderId(Long workOrderId) {
        return this.list(buildQueryWrapper(workOrderId, null));
    }

    /**
     * 构建查询条件
     *
     * @param workOrderId 工单ID，可为空
     * @param nodeType    环节编码，可为空
     * @return 查询条件
     */
    @Override
    public PlusLambdaQuery<WorkOrderLog> buildQueryWrapper(Long workOrderId, String nodeType) {
        PlusLambdaQuery<WorkOrderLog> lqw = PlusLambdaQuery.of();
        lqw.eq(WorkOrderLog::getWorkOrderId, workOrderId);
        lqw.eq(WorkOrderLog::getNodeType, nodeType);
        // 时间轴按发生顺序展示，ID 为雪花ID不自增，必须按 createTime 升序再按 id 兜底
        lqw.orderByAsc(WorkOrderLog::getCreateTime);
        lqw.orderByAsc(WorkOrderLog::getId);
        return lqw;
    }
}
