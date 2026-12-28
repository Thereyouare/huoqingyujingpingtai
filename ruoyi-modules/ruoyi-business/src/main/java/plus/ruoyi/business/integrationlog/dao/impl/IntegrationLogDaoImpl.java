package plus.ruoyi.business.integrationlog.dao.impl;

import cn.hutool.core.collection.CollUtil;
import org.springframework.stereotype.Repository;
import plus.ruoyi.business.integrationlog.dao.IIntegrationLogDao;
import plus.ruoyi.business.integrationlog.domain.IntegrationLog;
import plus.ruoyi.business.integrationlog.domain.bo.IntegrationLogBo;
import plus.ruoyi.business.integrationlog.domain.vo.IntegrationTrendVo;
import plus.ruoyi.business.integrationlog.domain.vo.IntegrationTypeStatVo;
import plus.ruoyi.business.integrationlog.mapper.IntegrationLogMapper;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 对接日志数据访问实现
 *
 * @author fire
 */
@Repository
public class IntegrationLogDaoImpl extends BaseDaoImpl<IntegrationLogMapper, IntegrationLog> implements IIntegrationLogDao {

    /**
     * 根据业务对象构建对接日志查询条件。
     *
     * @param bo 查询参数，允许各字段为空
     * @return 对接日志查询条件
     */
    @Override
    public PlusLambdaQuery<IntegrationLog> buildQueryWrapper(IntegrationLogBo bo) {
        Map<String, Object> params = bo.getParams();
        PlusLambdaQuery<IntegrationLog> lqw = PlusLambdaQuery.of();
        lqw.eq(IntegrationLog::getLogType, bo.getLogType());
        lqw.like(IntegrationLog::getApiName, bo.getApiName());
        lqw.eq(IntegrationLog::getDirection, bo.getDirection());
        lqw.eq(IntegrationLog::getSuccess, bo.getSuccess());
        lqw.like(IntegrationLog::getBizKey, bo.getBizKey());
        lqw.between(IntegrationLog::getCallTime, params.get("beginCallTime"), params.get("endCallTime"));

        String searchValue = bo.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.and(w -> w
                .like(IntegrationLog::getApiName, searchValue)
                .or().like(IntegrationLog::getReqSummary, searchValue)
                .or().like(IntegrationLog::getBizKey, searchValue)
                .or().like(IntegrationLog::getFailReason, searchValue)
            );
        }
        return lqw;
    }

    /**
     * 按日志类型聚合统计。
     *
     * @param since 统计窗口起点（含）
     * @return 每类型一行统计
     */
    @Override
    public List<IntegrationTypeStatVo> selectTypeStats(Date since) {
        return baseMapper.selectTypeStats(since);
    }

    /**
     * 近N天按天按类型聚合趋势。
     *
     * @param since 统计窗口起点（含）
     * @return 天×类型聚合行，按日期升序
     */
    @Override
    public List<IntegrationTrendVo> selectTrend(Date since) {
        return baseMapper.selectTrend(since);
    }

    /**
     * 统计指定类型最近一次成功调用之后的连续失败次数。
     *
     * @param logType 日志类型
     * @param limit   参与计算的最近记录条数
     * @return 连续失败次数（无记录返回0）
     */
    @Override
    public int countConsecutiveFails(String logType, int limit) {
        PlusLambdaQuery<IntegrationLog> lqw = PlusLambdaQuery.of(IntegrationLog.class)
            .eq(IntegrationLog::getLogType, logType)
            .orderByDesc(IntegrationLog::getCallTime);
        List<IntegrationLog> latest = list(lqw.last("LIMIT " + limit));
        if (CollUtil.isEmpty(latest)) {
            return 0;
        }
        int fails = 0;
        for (IntegrationLog item : latest) {
            if ("1".equals(item.getSuccess())) {
                break;
            }
            fails++;
        }
        return fails;
    }
}
