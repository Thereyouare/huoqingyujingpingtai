package plus.ruoyi.business.duty.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import plus.ruoyi.business.duty.domain.DutyShift;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 值班班次视图对象 b_duty_shift
 *
 * @author panchuang
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = DutyShift.class)
public class DutyShiftVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @ExcelProperty("主键id")
    private Long id;

    /** 班次名称 */
    @ExcelProperty("班次名称")
    private String shiftName;

    /** 班次开始时间 HH:mm */
    @ExcelProperty("开始时间")
    private String startTime;

    /** 班次结束时间 HH:mm */
    @ExcelProperty("结束时间")
    private String endTime;

    /** 是否跨天(0否 1是) */
    @ExcelProperty("是否跨天")
    private Integer crossDay;

    /** 显示排序 */
    @ExcelProperty("显示排序")
    private Integer sortOrder;

    /** 创建时间 */
    private Date createTime;

    /** 备注 */
    @ExcelProperty("备注")
    private String remark;
}
