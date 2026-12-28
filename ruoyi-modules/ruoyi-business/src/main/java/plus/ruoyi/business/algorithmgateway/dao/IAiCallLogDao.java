package plus.ruoyi.business.algorithmgateway.dao;

import plus.ruoyi.business.algorithmgateway.domain.AiCallLog;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiCallLogBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * AI调用日志 DAO接口
 *
 */
public interface IAiCallLogDao extends IBaseDao<AiCallLog> {

    /**
     * 根据业务对象构建查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    PlusLambdaQuery<AiCallLog> buildQueryWrapper(AiCallLogBo bo);

    /**
     * 按抽帧任务号查全部算法调用记录（每帧 × 每算法一行）
     * <p>
     * 新记录按任务号归集（p14 batch9 已加 task_no）；老记录没有任务号，
     * 空任务号查不到任何结果，调用方按空列表继续，不视为异常。
     */
    List<AiCallLog> listByTaskNo(String taskNo);
}
