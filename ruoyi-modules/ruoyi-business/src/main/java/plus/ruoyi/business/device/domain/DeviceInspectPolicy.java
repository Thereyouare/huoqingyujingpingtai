package plus.ruoyi.business.device.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 设备自动巡检策略对象 b_device_inspect_policy
 * <p>
 * 巡检时间 = 开始时间 + 间隔 + 次数，不是全天连续巡检。
 * 例如：08:00 开始、间隔 60 分钟、共 3 次 → 当天 08:00 / 09:00 / 10:00 各巡检一次。
 * <p>
 * 一个分组只能关联一条巡检策略，但一条策略可关联多个分组（外键在分组侧 inspect_policy_id）。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_device_inspect_policy")
public class DeviceInspectPolicy extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @TableId(value = "id")
    private Long id;

    /** 策略名称 */
    private String policyName;

    /** 判定方式(1连续失败次数 2离线时长 3两者满足其一) */
    private String judgeMode;

    /** 连续失败次数阈值（判定方式含1时生效） */
    private Integer failThreshold;

    /** 离线时长阈值（分钟，判定方式含2时生效） */
    private Integer offlineMinutes;

    /** 巡检开始时间 */
    private LocalTime inspectStartTime;

    /** 巡检间隔（分钟） */
    private Integer inspectIntervalMinutes;

    /** 巡检次数（当天从开始时间起执行几次） */
    private Integer inspectTimes;

    /** 重复抑制窗口（小时），同一设备在此窗口内不重复生成工单 */
    private Integer suppressHours;

    /** 设备恢复在线时自动关闭工单(0否 1是) */
    private String autoClose;

    /** 启用状态(0停用 1启用) */
    private String status;

    /** 最近一次执行时间 */
    private LocalDateTime lastRunTime;

    /** 备注 */
    private String remark;

    /** 是否删除(0正常 1已删除) */
    @TableLogic
    private String isDeleted;
}
