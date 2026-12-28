package plus.ruoyi.business.device.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.business.device.domain.DeviceInspectPolicy;
import plus.ruoyi.business.device.domain.vo.DeviceInspectPolicyVo;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

import java.time.LocalTime;
import java.util.List;

/**
 * 设备自动巡检策略业务对象 b_device_inspect_policy
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = DeviceInspectPolicy.class, reverseConvertGenerate = false),
    @AutoMapper(target = DeviceInspectPolicyVo.class)
})
public class DeviceInspectPolicyBo extends BaseEntity {

    /** 主键id */
    @NotNull(message = "主键id不能为空", groups = EditGroup.class)
    private Long id;

    /** 策略名称 */
    @NotBlank(message = "策略名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 100, message = "策略名称长度不能超过100")
    private String policyName;

    /** 判定方式(1连续失败次数 2离线时长 3两者满足其一) */
    @NotBlank(message = "判定方式不能为空", groups = {AddGroup.class, EditGroup.class})
    @Pattern(regexp = "^[123]$", message = "判定方式只能是1、2或3")
    private String judgeMode;

    /** 连续失败次数阈值（判定方式含1时生效，非必填，服务层按判定方式兜底） */
    @Min(value = 1, message = "连续失败次数阈值不能小于1")
    @Max(value = 999, message = "连续失败次数阈值不能大于999")
    private Integer failThreshold;

    /** 离线时长阈值（分钟，判定方式含2时生效，非必填，服务层按判定方式兜底） */
    @Min(value = 1, message = "离线时长阈值不能小于1分钟")
    @Max(value = 43200, message = "离线时长阈值不能大于30天")
    private Integer offlineMinutes;

    /** 巡检开始时间 */
    @NotNull(message = "巡检开始时间不能为空", groups = {AddGroup.class, EditGroup.class})
    private LocalTime inspectStartTime;

    /** 巡检间隔（分钟） */
    @NotNull(message = "巡检间隔不能为空", groups = {AddGroup.class, EditGroup.class})
    @Min(value = 1, message = "巡检间隔不能小于1分钟")
    @Max(value = 1440, message = "巡检间隔不能大于1440分钟")
    private Integer inspectIntervalMinutes;

    /** 巡检次数（当天从开始时间起执行几次） */
    @NotNull(message = "巡检次数不能为空", groups = {AddGroup.class, EditGroup.class})
    @Min(value = 1, message = "巡检次数不能小于1次")
    @Max(value = 144, message = "巡检次数不能大于144次")
    private Integer inspectTimes;

    /** 重复抑制窗口（小时） */
    @NotNull(message = "重复抑制窗口不能为空", groups = {AddGroup.class, EditGroup.class})
    @Min(value = 0, message = "重复抑制窗口不能小于0小时")
    @Max(value = 168, message = "重复抑制窗口不能大于168小时")
    private Integer suppressHours;

    /** 设备恢复在线时自动关闭工单(0否 1是) */
    @Pattern(regexp = "^[01]$", message = "自动关单标识只能是0或1")
    private String autoClose;

    /** 启用状态(0停用 1启用) */
    @Pattern(regexp = "^[01]$", message = "启用状态只能是0或1")
    private String status;

    /** 备注 */
    @Size(max = 255, message = "备注长度不能超过255")
    private String remark;

    // ==================== 非表字段：关联分组（策略页多选） ====================

    /**
     * 关联的设备分组ID集合。
     * <p>
     * 策略与分组是一对多但外键在分组侧，这里只做接收与回写，
     * 保存时写入 b_device_group.inspect_policy_id。
     */
    private List<Long> groupIds;
}
