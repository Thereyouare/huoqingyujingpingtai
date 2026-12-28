package plus.ruoyi.business.integrationlog.dao;

import plus.ruoyi.business.integrationlog.domain.IntegrationLog;
import plus.ruoyi.business.integrationlog.domain.bo.IntegrationLogBo;
import plus.ruoyi.business.integrationlog.domain.vo.IntegrationTrendVo;
import plus.ruoyi.business.integrationlog.domain.vo.IntegrationTypeStatVo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Date;
import java.util.List;

/**
 * 对接日志DAO接口
 *
 * @author fire
 */
public interface IIntegrationLogDao extends IBaseDao<IntegrationLog> {

    /**
     * 根据业务对象构建对接日志查询条件。
     *
     * @param bo 查询参数，允许各字段为空
     * @return 对接日志查询条件
     */
    PlusLambdaQuery<IntegrationLog> buildQueryWrapper(IntegrationLogBo bo);

    /**
     * 按日志类型聚合统计。
     *
     * @param since 统计窗口起点（含）
     * @return 每类型一行统计
     */
    List<IntegrationTypeStatVo> selectTypeStats(Date since);

    /**
     * 近N天按天按类型聚合趋势。
     *
     * @param since 统计窗口起点（含）
     * @return 天×类型聚合行，按日期升序
     */
    List<IntegrationTrendVo> selectTrend(Date since);

    /**
     * 统计指定类型最近一次成功调用之后的连续失败次数。
     * 取最近 {@code limit} 条倒序数开头连续失败条数，足够演示与常规监控使用。
     *
     * @param logType 日志类型
     * @param limit   参与计算的最近记录条数
     * @return 连续失败次数（无记录返回0）
     */
    int countConsecutiveFails(String logType, int limit);
}
