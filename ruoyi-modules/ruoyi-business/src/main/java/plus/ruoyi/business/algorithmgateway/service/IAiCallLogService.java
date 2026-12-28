package plus.ruoyi.business.algorithmgateway.service;

import plus.ruoyi.business.algorithmgateway.domain.AiCallLog;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiCallLogBo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiCallLogVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiCallStatisticsVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiFailReasonStatVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * AI调用日志服务接口
 * <p>
 * 记录由系统写入，页面只读：不提供新增、修改入口，删除仅用于清理与运维。
 * 对外提供三层视图：明细（分页）、汇总（时间窗口内的次数/成功率/耗时）、分布（按天趋势、按失败原因）。
 */
public interface IAiCallLogService {

    /**
     * 根据ID查询
     *
     * @param id 主键
     * @return 调用记录详情
     */
    AiCallLogVo get(Long id);

    /**
     * 分页查询
     *
     * @param bo        查询参数
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    PageResult<AiCallLogVo> page(AiCallLogBo bo, PageQuery pageQuery);

    /**
     * 写入调用记录（失败只记日志，不影响识别主流程）
     *
     * @param log 调用记录
     * @return 新增ID，写入失败返回 null
     */
    Long record(AiCallLog log);

    /**
     * 批量删除
     *
     * @param ids 主键集合
     * @return 影响行数
     */
    int batchDelete(Collection<Long> ids);

    /**
     * 调用统计（指定时间窗口）
     * <p>
     * 窗口是「最近 N 小时」的滑动区间；一次调用都没有时成功率按 100% 计。
     *
     * @param hours 最近几小时
     * @return 统计结果
     */
    AiCallStatisticsVo getStatistics(int hours);

    /**
     * 按天统计（最近几天，折线图用）
     * <p>
     * 只回传有调用的日期，空日期由前端补零。
     *
     * @param days 天数
     * @return 每天的总量与成功量
     */
    List<Map<String, Object>> getDailyStatistics(int days);

    /**
     * 失败原因分布统计（指定时间窗口）
     * <p>
     * 只统计失败记录，按 fail_reason 分支，ratio 为占失败总数的百分比。
     *
     * @param hours 最近几小时
     * @return 失败原因分布
     */
    List<AiFailReasonStatVo> getFailReasonStatistics(int hours);
}
