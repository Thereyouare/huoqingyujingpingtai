package plus.ruoyi.business.duty.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.time.LocalTime;

/**
 * 值班班次定义对象 b_duty_shift
 *
 * @author panchuang
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_duty_shift")
public class DutyShift extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @TableId(value = "id")
    private Long id;

    /** 班次名称(白班/夜班等) */
    private String shiftName;

    /** 班次开始时间 */
    private LocalTime startTime;

    /** 班次结束时间 */
    private LocalTime endTime;

    /** 是否跨天(0否 1是)，结束时间小于开始时间时为跨天 */
    private Integer crossDay;

    /** 显示排序 */
    private Integer sortOrder;

    /** 备注 */
    private String remark;

    /** 是否删除(0正常 1已删除) */
    @TableLogic
    private String isDeleted;
}
