package plus.ruoyi.business.duty.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.time.LocalDate;

/**
 * 值班排班对象 b_duty_schedule
 * 一个区域一个班次一天一条记录，含主/备值班人员
 *
 * @author panchuang
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_duty_schedule")
public class DutySchedule extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @TableId(value = "id")
    private Long id;

    /** 值班区域id(b_duty_area.id) */
    private Long areaId;

    /** 班次id(b_duty_shift.id) */
    private Long shiftId;

    /** 值班日期(按班次开始日期记) */
    private LocalDate dutyDate;

    /** 主值班人员id(sys_user.user_id) */
    private Long primaryUserId;

    /** 备值班人员id(sys_user.user_id) */
    private Long backupUserId;

    /** 是否删除(0正常 1已删除) */
    @TableLogic
    private String isDeleted;
}
