package plus.ruoyi.business.framestrategy.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import plus.ruoyi.business.framestrategy.domain.FrameCallLog;
import plus.ruoyi.business.framestrategy.domain.vo.FrameCallTypeStatVo;

import java.util.Date;
import java.util.List;

/**
 * 抽帧接口调用记录 Mapper
 * <p>
 * 统计全部落在 SQL 里：一个任务有 5~15 次调用，一天上万任务就是十万行级别，
 * 捞回 Java 再聚合会让观测页越用越慢。
 *
 */
public interface FrameCallLogMapper extends BaseMapper<FrameCallLog> {

    /**
     * 按调用类型统计失败次数（取前 N 类）
     * <p>
     * 只数 {@code result_status=2}：同一帧同一接口重试 3 次、第 3 次成功时，
     * 前两次失败仍然要计入（那是真实发生的故障），但成功的那些不能计入。
     * {@code last_error} 取该类型最近一条错误信息，让运维不用点进明细就知道错在哪。
     *
     * @param begin 统计窗口起点
     * @param limit 取前 N 类
     * @return 按失败次数倒序
     */
    @Select("""
        SELECT call_type AS callType,
               COUNT(*) AS failCount,
               SUBSTRING_INDEX(GROUP_CONCAT(error_message ORDER BY create_time DESC SEPARATOR '||'), '||', 1) AS lastError
        FROM b_frame_call_log
        WHERE is_deleted = '0'
          AND result_status = 2
          AND create_time >= #{begin}
        GROUP BY call_type
        ORDER BY failCount DESC
        LIMIT #{limit}
        """)
    List<FrameCallTypeStatVo> countFailByCallType(@Param("begin") Date begin, @Param("limit") Integer limit);
}
