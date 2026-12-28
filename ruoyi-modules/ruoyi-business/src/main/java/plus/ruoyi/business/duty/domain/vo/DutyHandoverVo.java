package plus.ruoyi.business.duty.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 交接班记录视图对象 b_duty_handover
 *
 * @author panchuang
 * @date 2026-09-14
 */
@Data
@ExcelIgnoreUnannotated
public class DutyHandoverVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    private Long id;

    /** 排班id */
    private Long scheduleId;

    /** 值班区域名称 */
    @ExcelProperty("值班区域")
    private String areaName;

    /** 值班日期 */
    @ExcelProperty("值班日期")
    private LocalDate dutyDate;

    /** 班次名称 */
    @ExcelProperty("班次")
    private String shiftName;

    /** 交班人 */
    @ExcelProperty("交班人")
    private String fromUserName;

    /** 交接说明（待处理事项/注意事项） */
    @ExcelProperty("交接说明")
    private String handoverRemark;

    /** 交接时间 */
    @ExcelProperty("交接时间")
    private LocalDateTime createTime;
}
