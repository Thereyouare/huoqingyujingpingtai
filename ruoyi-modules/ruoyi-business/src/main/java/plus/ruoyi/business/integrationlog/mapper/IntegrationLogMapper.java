package plus.ruoyi.business.integrationlog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import plus.ruoyi.business.integrationlog.domain.IntegrationLog;
import plus.ruoyi.business.integrationlog.domain.vo.IntegrationTrendVo;
import plus.ruoyi.business.integrationlog.domain.vo.IntegrationTypeStatVo;

import java.util.Date;
import java.util.List;

/**
 * 对接日志Mapper接口
 *
 * @author fire
 */
public interface IntegrationLogMapper extends BaseMapper<IntegrationLog> {

    /**
     * 按日志类型聚合统计。
     * 租户条件由租户插件自动拼接。
     *
     * @param since 统计窗口起点（含）
     * @return 每类型一行统计
     */
    @Select("""
        SELECT log_type AS logType,
               COUNT(*) AS total,
               SUM(CASE WHEN success = '1' THEN 1 ELSE 0 END) AS successCount,
               AVG(cost_ms) AS avgCostMs,
               MAX(call_time) AS lastCallTime
        FROM b_integration_log
        WHERE is_deleted = '0' AND call_time >= #{since}
        GROUP BY log_type
        """)
    List<IntegrationTypeStatVo> selectTypeStats(@Param("since") Date since);

    /**
     * 近N天按天按类型聚合趋势。
     *
     * @param since 统计窗口起点（含）
     * @return 天×类型聚合行，按日期升序
     */
    @Select("""
        SELECT DATE_FORMAT(call_time, '%Y-%m-%d') AS period,
               log_type AS logType,
               COUNT(*) AS total,
               SUM(CASE WHEN success = '1' THEN 1 ELSE 0 END) AS successCount
        FROM b_integration_log
        WHERE is_deleted = '0' AND call_time >= #{since}
        GROUP BY DATE_FORMAT(call_time, '%Y-%m-%d'), log_type
        ORDER BY period
        """)
    List<IntegrationTrendVo> selectTrend(@Param("since") Date since);
}
