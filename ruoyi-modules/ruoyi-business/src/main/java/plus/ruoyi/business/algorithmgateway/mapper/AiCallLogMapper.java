package plus.ruoyi.business.algorithmgateway.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import plus.ruoyi.business.algorithmgateway.domain.AiCallLog;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * AI调用日志 Mapper接口
 *
 */
public interface AiCallLogMapper extends BaseMapper<AiCallLog> {

    /**
     * 时间窗口内的调用统计（在库里聚合，不把明细拉进内存）
     * <p>
     * 调用记录按设计不设留存期，跑几个月就是几十万行，用 select 全量再遍历会让统计接口越来越慢。
     *
     * @param beginTime 统计开始时间
     * @param endTime   统计结束时间
     * @return 单行结果：total_count / success_count / alarm_count / avg_cost_time
     */
    @Select("""
        select count(*)                                                              as total_count,
               coalesce(sum(case when success = '1' then 1 else 0 end), 0)            as success_count,
               coalesce(sum(case when has_alarm = '1' then 1 else 0 end), 0)          as alarm_count,
               coalesce(avg(case when success = '1' then cost_time end), 0)           as avg_cost_time
          from b_ai_call_log
         where is_deleted = '0'
           and create_time between #{beginTime} and #{endTime}
        """)
    Map<String, Object> selectStatistics(@Param("beginTime") Date beginTime, @Param("endTime") Date endTime);

    /**
     * 按天调用量（最近几天，趋势图用），在库里分组
     *
     * @param beginTime 统计开始时间
     * @param endTime   统计结束时间
     * @return 每天一行：day / total_count / success_count
     */
    @Select("""
        select date(create_time)                                                    as day,
               count(*)                                                             as total_count,
               coalesce(sum(case when success = '1' then 1 else 0 end), 0)           as success_count
          from b_ai_call_log
         where is_deleted = '0'
           and create_time between #{beginTime} and #{endTime}
         group by date(create_time)
         order by day asc
        """)
    List<Map<String, Object>> selectDailyStatistics(@Param("beginTime") Date beginTime,
                                                    @Param("endTime") Date endTime);

    /**
     * 失败原因分布（只统计失败行，按 fail_reason 分组）
     *
     * @param beginTime 统计开始时间
     * @param endTime   统计结束时间
     * @return 每种失败原因一行：fail_reason / total_count
     */
    @Select("""
        select fail_reason                                                          as fail_reason,
               count(*)                                                              as total_count
          from b_ai_call_log
         where is_deleted = '0'
           and success = '2'
           and create_time between #{beginTime} and #{endTime}
         group by fail_reason
         order by total_count desc
        """)
    List<Map<String, Object>> selectFailReasonStatistics(@Param("beginTime") Date beginTime,
                                                         @Param("endTime") Date endTime);
}
