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
 * 设备抽帧运行态对象 b_frame_channel_state
 * <p>
 * 运行态原来挂在通道策略行上，策略改成「一策略覆盖多分组」后必须独立成表，
 * 否则一条策略只存得下一台设备的「最近抽帧时间 / 连续失败 / 运行状态」。
 * 按设备一行，设备新增时由设备建档时建行。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_frame_channel_state")
public class FrameChannelState extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @TableId(value = "id")
    private Long id;

    /** 设备主键(b_device_info.id) */
    private Long deviceId;

    /** 设备编码冗余 */
    private String deviceCode;

    /** 设备名称冗余 */
    private String deviceName;

    /** 当前生效策略ID（展示缓存，实际取值仍由 FrameStrategyResolver 现算） */
    private Long strategyId;

    /** 最近抽帧时间（间隔判定与「间隔未到」依据） */
    private Date lastGrabTime;

    /** 最近任务号 */
    private String lastTaskNo;

    /** 最近一次结果摘要 */
    private String lastResult;

    /** 连续失败次数 */
    private Integer continuousFail;

    /** 运行状态：1正常 2手动停用 3异常暂停（字典 frame_run_status） */
    private Integer runStatus;

    /** 暂停原因（手动停用/异常暂停都写，恢复时清空） */
    private String pauseReason;

    /** 是否删除(0正常 1已删除) */
    @TableLogic
    private String isDeleted;
}
