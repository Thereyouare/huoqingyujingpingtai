package plus.ruoyi.business.duty.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * 值班排班视图对象 b_duty_schedule
 *
 * @author panchuang
 */
@Data
@ExcelIgnoreUnannotated
public class DutyScheduleVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @ExcelProperty("主键id")
    private Long id;

    /** 值班区域id */
    private Long areaId;

    /** 值班区域名称 */
    @ExcelProperty("值班区域")
    private String areaName;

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

    /** 值班日期 */
    @ExcelProperty("值班日期")
    private LocalDate dutyDate;

    /** 主值班人员id */
    private Long primaryUserId;

    /** 主值班人员姓名 */
    @ExcelProperty("主值班人员")
    private String primaryUserName;

    /** 备值班人员id */
    private Long backupUserId;

    /** 备值班人员姓名 */
    @ExcelProperty("备值班人员")
    private String backupUserName;
}
