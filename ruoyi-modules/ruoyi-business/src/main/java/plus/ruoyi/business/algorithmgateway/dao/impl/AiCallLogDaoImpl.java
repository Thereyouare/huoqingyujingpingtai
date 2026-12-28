package plus.ruoyi.business.algorithmgateway.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.algorithmgateway.dao.IAiCallLogDao;
import plus.ruoyi.business.algorithmgateway.domain.AiCallLog;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiCallLogBo;
import plus.ruoyi.business.algorithmgateway.mapper.AiCallLogMapper;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * AI调用日志数据访问实现
 *
 */
@Repository
public class AiCallLogDaoImpl extends BaseDaoImpl<AiCallLogMapper, AiCallLog> implements IAiCallLogDao {

    /**
     * 构建查询条件
     * <p>
     * 查询维度按「调用编号 / 设备编号 / 算法名称 / 是否成功 / 失败原因 / 时间范围」组织，
     * 与页面搜索栏一一对应；日期区间直接用 Bo 的 beginTime/endTime，不再从 params 取。
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    @Override
    public PlusLambdaQuery<AiCallLog> buildQueryWrapper(AiCallLogBo bo) {
        PlusLambdaQuery<AiCallLog> lqw = PlusLambdaQuery.of();

        lqw.eq(AiCallLog::getId, bo.getId());
        lqw.like(AiCallLog::getCallNo, bo.getCallNo());
        lqw.eq(AiCallLog::getChannelId, bo.getChannelId());
        lqw.like(AiCallLog::getChannelName, bo.getChannelName());
        lqw.like(AiCallLog::getDeviceCode, bo.getDeviceCode());
        lqw.eq(AiCallLog::getAlgoName, bo.getAlgoName());
        lqw.eq(AiCallLog::getHasAlarm, bo.getHasAlarm());
        lqw.eq(AiCallLog::getAlarmType, bo.getAlarmType());
        lqw.eq(AiCallLog::getSuccess, bo.getSuccess());
        lqw.eq(AiCallLog::getFailReason, bo.getFailReason());
        lqw.between(AiCallLog::getCreateTime, bo.getBeginTime(), bo.getEndTime());

        // 模糊搜索（对非字符串字段使用 likeCast 确保跨数据库兼容）
        String searchValue = bo.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.and(w -> w
                .likeCast(AiCallLog::getId, searchValue)
                .or().like(AiCallLog::getCallNo, searchValue)
                .or().like(AiCallLog::getDeviceCode, searchValue)
                .or().like(AiCallLog::getAlgoName, searchValue)
                .or().like(AiCallLog::getTaskId, searchValue)
                .or().like(AiCallLog::getErrorMsg, searchValue)
            );
        }
        return lqw;
    }

    @Override
    public List<AiCallLog> listByTaskNo(String taskNo) {
        if (StringUtils.isBlank(taskNo)) {
            return List.of();
        }
        PlusLambdaQuery<AiCallLog> lqw = PlusLambdaQuery.of();
        lqw.eq(AiCallLog::getTaskNo, taskNo);
        // 同帧可能有多条算法结果，按调用时间倒序，最新一条排在前面
        lqw.orderByDesc(AiCallLog::getId);
        return list(lqw);
    }
}
