package plus.ruoyi.business.framestrategy.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.util.Date;

/**
 * 抽帧接口调用记录对象 b_frame_call_log
 * <p>
 * 执行端每调一次外部接口写一行：视频云取地址、拉流、抽帧、落盘、算法各算一次调用，
 * 重试也各算一次（靠 {@code attempt_no} 区分）。控制面只读。
 * <p>
 * 为什么和 {@code b_frame_grab_record} 两张表都留：
 * record 一行代表「一帧的结果」（出了什么图、判了什么），call_log 一行代表「一次调用的过程」。
 * 只留 record 查不出「第 2 次才成功、第 1 次错在哪」；只留 call_log 查不出「这帧到底出没出图」。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_frame_call_log")
public class FrameCallLog extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 任务主键（b_frame_task.id） */
    private Long taskId;

    /** 抽帧任务号 */
    private String taskNo;

    /** 设备编号 */
    private String deviceCode;

    /** 执行节点编码 */
    private String nodeCode;

    /**
     * 抽帧序号
     * <p>
     * 非帧级调用（如整任务的视频云取地址）写 -1 而不是 NULL：
     * MySQL 唯一键对 NULL 不去重，写 NULL 会让重试行重复插进来。
     */
    private Integer frameNo;

    /** 调用类型：VIDEO_CLOUD / STREAM / GRAB / FILE / AI */
    private String callType;

    /** 具体接口名，如 mediaPlay / ffmpeg-grab / oss-put */
    private String apiName;

    /** 调用开始时间 */
    private Date beginTime;

    /** 调用结束时间 */
    private Date endTime;

    /** 本次调用耗时（毫秒） */
    private Long costMs;

    /**
     * 第几次尝试（从 1 开始）
     * <p>
     * 唯一键里必须带上它：同一帧同一接口重试 3 次是 3 行，不带就会互相覆盖，
     * 排查「为什么一直失败」时会只剩最后一次。
     */
    private Integer attemptNo;

    /** HTTP 状态码，非 HTTP 调用留空 */
    private Integer httpStatus;

    /** 结果：1成功 2失败 */
    private Integer resultStatus;

    /** 错误信息（失败时填） */
    private String errorMessage;

    @TableLogic
    private String isDeleted;
}
