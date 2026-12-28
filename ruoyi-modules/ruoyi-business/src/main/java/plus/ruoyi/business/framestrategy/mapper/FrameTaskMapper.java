package plus.ruoyi.business.framestrategy.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import plus.ruoyi.business.framestrategy.domain.FrameTask;
import plus.ruoyi.business.framestrategy.domain.vo.FrameApiCostVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameDeviceStatVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameFailReasonStatVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameStatusCountVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameTrendVo;

import java.util.Date;
import java.util.List;

/**
 * 抽帧任务 Mapper
 * <p>
 * 统计类查询全部落在 SQL 里：任务表一天可能上万行，把明细捞回 Java 再聚合会让观测页越用越慢。
 *
 */
public interface FrameTaskMapper extends BaseMapper<FrameTask> {

    /**
     * 按「状态 + 任务类型」分组计数（观测页概览用）
     *
     * @param begin 统计窗口起点
     * @return 分组计数
     */
    @Select("""
        SELECT status AS status, task_type AS taskType, COUNT(*) AS count
        FROM b_frame_task
        WHERE create_time >= #{begin}
        GROUP BY status, task_type
        """)
    List<FrameStatusCountVo> statusCounts(@Param("begin") Date begin);

    /**
     * 按设备分组统计（通道健康度用）
     * <p>
     * countedCount 只算「已完成 + 已失败」，跳过与未完成任务不进分母，
     * 否则一台设备整天被「非生效时段」跳过会把成功率算成 0。
     *
     * @param begin 统计窗口起点
     * @return 设备统计
     */
    @Select("""
        SELECT device_id AS deviceId,
               SUM(CASE WHEN status IN (3, 4) THEN 1 ELSE 0 END) AS countedCount,
               SUM(CASE WHEN status = 3 THEN 1 ELSE 0 END) AS doneCount,
               SUM(CASE WHEN status = 4 THEN 1 ELSE 0 END) AS failCount,
               ROUND(AVG(cost_ms), 0) AS avgCostMs,
               ROUND(AVG(stage_grab_ms), 0) AS avgGrabCostMs,
               MAX(create_time) AS lastTaskTime
        FROM b_frame_task
        WHERE create_time >= #{begin}
        GROUP BY device_id
        """)
    List<FrameDeviceStatVo> deviceStats(@Param("begin") Date begin);

    /**
     * 接口耗时聚合（观测页「平均接口耗时」）
     * <p>
     * 口径是 {@code api_end_time - api_begin_time}，只统计两个时间都有值的任务：
     * 执行端还没上线时这两列全空，返回 null 让页面显示「—」，而不是用 0 假装很快。
     * 用单独一条 SQL 而不是塞进 deviceStats，是因为这里要的是「全平台平均」，
     * 与按设备分组是两个维度，混在一起会让按设备加权平均算错。
     *
     * @param begin 统计窗口起点
     * @return 平均接口耗时与样本数，无样本时字段为 null
     */
    @Select("""
        SELECT ROUND(AVG(TIMESTAMPDIFF(MICROSECOND, api_begin_time, api_end_time) / 1000), 0) AS avgApiCostMs,
               COUNT(*) AS apiSampleCount
        FROM b_frame_task
        WHERE create_time >= #{begin}
          AND api_begin_time IS NOT NULL
          AND api_end_time IS NOT NULL
          AND api_end_time >= api_begin_time
        """)
    FrameApiCostVo apiCost(@Param("begin") Date begin);

    /**
     * 按时段/按天统计趋势
     *
     * @param begin 统计窗口起点
     * @param format DATE_FORMAT 的格式串（小时用 %Y-%m-%d %H:00，天用 %Y-%m-%d）
     * @return 趋势点
     */
    @Select("""
        SELECT DATE_FORMAT(create_time, #{format}) AS label,
               COUNT(*) AS taskCount,
               SUM(CASE WHEN status = 3 THEN 1 ELSE 0 END) AS doneCount,
               SUM(CASE WHEN status = 4 THEN 1 ELSE 0 END) AS failCount
        FROM b_frame_task
        WHERE create_time >= #{begin}
        GROUP BY label
        ORDER BY label
        """)
    List<FrameTrendVo> trend(@Param("begin") Date begin, @Param("format") String format);

    /**
     * 主要失败原因排行
     *
     * @param begin 统计窗口起点
     * @param limit 取前 N 条
     * @return 失败原因统计（ratio 由服务层按总数算）
     */
    @Select("""
        SELECT LEFT(fail_reason, 20) AS reason, COUNT(*) AS count, 0 AS ratio
        FROM b_frame_task
        WHERE create_time >= #{begin}
          AND status = 4
          AND fail_reason IS NOT NULL
          AND fail_reason <> ''
        GROUP BY reason
        ORDER BY count DESC
        LIMIT #{limit}
        """)
    List<FrameFailReasonStatVo> failReasons(@Param("begin") Date begin, @Param("limit") int limit);

    /**
     * 取流阶段耗时样本（P95 在 Java 里算：MySQL 8 没有 PERCENTILE_CONT）
     *
     * @param begin 统计窗口起点
     * @param limit 样本上限
     * @return 毫秒值
     */
    @Select("""
        SELECT stage_grab_ms FROM b_frame_task
        WHERE status = 3 AND create_time >= #{begin} AND stage_grab_ms IS NOT NULL
        ORDER BY create_time DESC LIMIT #{limit}
        """)
    List<Integer> grabStageSamples(@Param("begin") Date begin, @Param("limit") int limit);

    /**
     * 解码阶段耗时样本
     *
     * @param begin 统计窗口起点
     * @param limit 样本上限
     * @return 毫秒值
     */
    @Select("""
        SELECT stage_decode_ms FROM b_frame_task
        WHERE status = 3 AND create_time >= #{begin} AND stage_decode_ms IS NOT NULL
        ORDER BY create_time DESC LIMIT #{limit}
        """)
    List<Integer> decodeStageSamples(@Param("begin") Date begin, @Param("limit") int limit);

    /**
     * 编码阶段耗时样本
     *
     * @param begin 统计窗口起点
     * @param limit 样本上限
     * @return 毫秒值
     */
    @Select("""
        SELECT stage_encode_ms FROM b_frame_task
        WHERE status = 3 AND create_time >= #{begin} AND stage_encode_ms IS NOT NULL
        ORDER BY create_time DESC LIMIT #{limit}
        """)
    List<Integer> encodeStageSamples(@Param("begin") Date begin, @Param("limit") int limit);

    /**
     * 推送阶段耗时样本
     *
     * @param begin 统计窗口起点
     * @param limit 样本上限
     * @return 毫秒值
     */
    @Select("""
        SELECT stage_push_ms FROM b_frame_task
        WHERE status = 3 AND create_time >= #{begin} AND stage_push_ms IS NOT NULL
        ORDER BY create_time DESC LIMIT #{limit}
        """)
    List<Integer> pushStageSamples(@Param("begin") Date begin, @Param("limit") int limit);
}
