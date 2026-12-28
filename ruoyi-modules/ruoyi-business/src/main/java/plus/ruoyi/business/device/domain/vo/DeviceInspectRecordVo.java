package plus.ruoyi.business.device.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import plus.ruoyi.business.device.domain.DeviceInspectRecord;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 设备巡检记录视图对象 b_device_inspect_record
 *
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = DeviceInspectRecord.class)
public class DeviceInspectRecordVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @ExcelProperty("主键id")
    private Long id;

    /** 巡检策略ID */
    private Long policyId;

    /** 策略名称 */
    @ExcelProperty("策略名称")
    private String policyName;

    /** 本轮序号 */
    @ExcelProperty("本轮序号")
    private Integer roundNo;

    /** 巡检开始时间 */
    @ExcelProperty("巡检开始时间")
    private LocalDateTime startTime;

    /** 巡检结束时间 */
    @ExcelProperty("巡检结束时间")
    private LocalDateTime endTime;

    /** 巡检耗时（毫秒，由起止时间推算） */
    private Long costMs;

    /** 巡检设备总数 */
    @ExcelProperty("巡检设备数")
    private Integer totalCount;

    /** 异常设备数 */
    @ExcelProperty("异常设备数")
    private Integer abnormalCount;

    /** 实际生成工单数 */
    @ExcelProperty("生成工单数")
    private Integer hitCount;

    /** 因抑制窗口跳过数 */
    @ExcelProperty("抑制跳过数")
    private Integer suppressCount;

    /** 执行结果(0失败 1成功) */
    @ExcelProperty("执行结果")
    private String result;

    /** 失败原因 */
    @ExcelProperty("失败原因")
    private String failReason;
}
