package plus.ruoyi.business.duty.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

/**
 * 值班记录视图对象
 *
 * @author panchuang
 * @date 2026-09-14
 */
@Data
@ExcelIgnoreUnannotated
public class DutyRecordVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 排班id（值班记录唯一标识） */
    @ExcelProperty("排班id")
    private Long scheduleId;

    /** 值班区域id */
    private Long areaId;

    /** 值班区域名称 */
    @ExcelProperty("值班区域")
    private String areaName;

    /** 值班日期 */
    @ExcelProperty("值班日期")
    private LocalDate dutyDate;

    /** 班次id */
    private Long shiftId;

    /** 班次名称 */
    @ExcelProperty("班次")
    private String shiftName;

    /** 班次开始时间 HH:mm */
    private String startTime;

    /** 班次结束时间 HH:mm */
    private String endTime;

    /** 是否跨天(0否 1是) */
    private Integer crossDay;

    /** 主值班人员 */
    @ExcelProperty("主值班人员")
    private String primaryUserName;

    /** 备值班人员 */
    @ExcelProperty("备值班人员")
    private String backupUserName;

    /** 值班期间确认告警数 */
    @ExcelProperty("确认数")
    private Integer confirmedCount;

    /** 值班期间误报数 */
    @ExcelProperty("误报数")
    private Integer falseCount;

    /** 平均复核响应时长（分钟，复核时间-告警时间） */
    @ExcelProperty("平均复核响应(分钟)")
    private Long avgResponseMinutes;

    /** 交接班记录数 */
    @ExcelProperty("交接班次数")
    private Integer handoverCount;

    /** 交接班记录（详情用） */
    private List<DutyHandoverVo> handovers;
}
