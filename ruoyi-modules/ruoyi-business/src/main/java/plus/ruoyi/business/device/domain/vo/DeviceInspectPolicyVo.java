package plus.ruoyi.business.device.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import plus.ruoyi.business.device.domain.DeviceInspectPolicy;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Date;
import java.util.List;

/**
 * 设备自动巡检策略视图对象 b_device_inspect_policy
 *
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = DeviceInspectPolicy.class)
public class DeviceInspectPolicyVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @ExcelProperty("主键id")
    private Long id;

    /** 策略名称 */
    @ExcelProperty("策略名称")
    private String policyName;

    /** 判定方式(1连续失败次数 2离线时长 3两者满足其一) */
    @ExcelProperty("判定方式")
    private String judgeMode;

    /** 判定方式中文名（展示用，由服务层填充） */
    @ExcelProperty("判定方式名称")
    private String judgeModeName;

    /** 连续失败次数阈值 */
    @ExcelProperty("连续失败次数阈值")
    private Integer failThreshold;

    /** 离线时长阈值（分钟） */
    @ExcelProperty("离线时长阈值(分钟)")
    private Integer offlineMinutes;

    /** 巡检开始时间 */
    @ExcelProperty("巡检开始时间")
    private LocalTime inspectStartTime;

    /** 巡检间隔（分钟） */
    @ExcelProperty("巡检间隔(分钟)")
    private Integer inspectIntervalMinutes;

    /** 巡检次数 */
    @ExcelProperty("巡检次数")
    private Integer inspectTimes;

    /** 重复抑制窗口（小时） */
    @ExcelProperty("重复抑制窗口(小时)")
    private Integer suppressHours;

    /** 设备恢复在线时自动关闭工单(0否 1是) */
    @ExcelProperty("自动关单")
    private String autoClose;

    /** 启用状态(0停用 1启用) */
    @ExcelProperty("启用状态")
    private String status;

    /** 最近一次执行时间 */
    @ExcelProperty("最近执行时间")
    private LocalDateTime lastRunTime;

    /** 备注 */
    @ExcelProperty("备注")
    private String remark;

    // ==================== 派生字段，非表字段 ====================

    /** 关联分组ID集合 */
    private List<Long> groupIds;

    /** 关联分组名称集合（展示用） */
    @ExcelProperty("关联分组")
    private List<String> groupNames;

    /** 关联分组数量 */
    @ExcelProperty("关联分组数")
    private Integer groupCount;

    /** 覆盖设备总数 */
    @ExcelProperty("覆盖设备数")
    private Integer deviceCount;

    /** 巡检时段描述，如 08:00 / 09:00 / 10:00（展示用） */
    @ExcelProperty("巡检时段")
    private String scheduleDesc;

    /** 创建时间 */
    @ExcelProperty("创建时间")
    private Date createTime;

    /** 更新时间 */
    @ExcelProperty("更新时间")
    private Date updateTime;
}
