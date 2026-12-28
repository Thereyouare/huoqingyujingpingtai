package plus.ruoyi.business.framestrategy.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import plus.ruoyi.business.framestrategy.domain.FrameStrategy;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 抽帧策略Mapper接口（12，含运行监控统计SQL）
 *
 */
public interface FrameStrategyMapper extends BaseMapper<FrameStrategy> {

    /**
     * 统计一条策略覆盖的设备数（按关联分组的设备去重）
     * <p>
     * 走 b_device_group_item 而不是 b_device_info.group_id：
     * 设备可以属于多个分组，group_id 只记「主分组」，按它统计会漏掉次要分组里的设备。
     *
     * @param strategyId 策略ID
     * @return 设备数
     */
    @Select("""
        SELECT COUNT(DISTINCT gi.device_id)
        FROM b_frame_strategy_group sg
        JOIN b_device_group_item gi ON gi.group_id = sg.group_id
        WHERE sg.strategy_id = #{strategyId}
          AND sg.is_deleted = '0'
        """)
    Long countDevicesByStrategy(@Param("strategyId") Long strategyId);

    /**
     * 统计某算法被多少条策略引用
     * <p>
     * 策略的 algo_ids 是逗号分隔串（一条策略可挂多个算法），用 FIND_IN_SET 整词匹配，
     * 避免 LIKE 把「12」误匹配进「123」。
     *
     * @param algoId 算法ID
     * @return 引用该算法的策略数
     */
    @Select("""
        SELECT COUNT(*)
        FROM b_frame_strategy
        WHERE is_deleted = '0'
          AND FIND_IN_SET(#{algoId}, algo_ids) > 0
        """)
    Long countByAlgoId(@Param("algoId") Long algoId);


    /**
     * 抽帧量趋势（按时间格式分组）
     *
     * @param beginTime 开始时间
     * @param fmt       日期格式（小时：%Y-%m-%d %H:00:00 / 天：%Y-%m-%d）
     */
    @Select("""
        SELECT DATE_FORMAT(grab_time, #{fmt}) AS period,
               COUNT(*) AS cnt,
               SUM(CASE WHEN success = 1 THEN 0 ELSE 1 END) AS failCnt
        FROM b_frame_grab_record
        WHERE grab_time >= #{beginTime}
        GROUP BY period
        ORDER BY period
        """)
    List<Map<String, Object>> selectGrabTrend(@Param("beginTime") LocalDateTime beginTime, @Param("fmt") String fmt);

    /**
     * AI调用量趋势（按时间格式分组）
     */
    @Select("""
        SELECT DATE_FORMAT(create_time, #{fmt}) AS period,
               COUNT(*) AS cnt,
               SUM(CASE WHEN success = '1' THEN 0 ELSE 1 END) AS failCnt,
               ROUND(AVG(cost_time), 0) AS avgCost
        FROM b_ai_call_log
        WHERE create_time >= #{beginTime}
        GROUP BY period
        ORDER BY period
        """)
    List<Map<String, Object>> selectAiTrend(@Param("beginTime") LocalDateTime beginTime, @Param("fmt") String fmt);

    /**
     * 按AI平台分布统计（最近N天）
     */
    @Select("""
        SELECT IFNULL(ai_platform, '未知') AS platform,
               COUNT(*) AS cnt,
               SUM(CASE WHEN success = '1' THEN 1 ELSE 0 END) AS succCnt
        FROM b_ai_call_log
        WHERE create_time >= #{beginTime}
        GROUP BY platform
        ORDER BY cnt DESC
        """)
    List<Map<String, Object>> selectPlatformStats(@Param("beginTime") LocalDateTime beginTime);

    /**
     * 按通道统计今日抽帧次数（device_code 为设备编码）
     */
    @Select("""
        SELECT device_code AS channelCode,
               COUNT(*) AS cnt,
               SUM(CASE WHEN success = 1 THEN 0 ELSE 1 END) AS failCnt
        FROM b_frame_grab_record
        WHERE grab_time >= #{beginTime}
        GROUP BY device_code
        """)
    List<Map<String, Object>> selectGrabCountByChannel(@Param("beginTime") LocalDateTime beginTime);

    /**
     * 按通道统计今日AI调用次数（channel_id 为数字设备编码）
     */
    @Select("""
        SELECT channel_id AS channelId,
               COUNT(*) AS cnt,
               SUM(CASE WHEN success = '1' THEN 0 ELSE 1 END) AS failCnt,
               ROUND(AVG(cost_time), 0) AS avgCost
        FROM b_ai_call_log
        WHERE create_time >= #{beginTime}
        GROUP BY channel_id
        """)
    List<Map<String, Object>> selectAiCountByChannel(@Param("beginTime") LocalDateTime beginTime);
}
