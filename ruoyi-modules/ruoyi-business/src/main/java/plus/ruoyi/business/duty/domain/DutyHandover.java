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
 * 交接班记录对象 b_duty_handover
 *
 * @author panchuang
 * @date 2026-09-14
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_duty_handover")
public class DutyHandover extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 排班id（交接对应的值班记录）
     */
    private Long scheduleId;

    /**
     * 值班区域id
     */
    private Long areaId;

    /**
     * 值班区域名称（冗余）
     */
    private String areaName;

    /**
     * 值班日期
     */
    private LocalDate dutyDate;

    /**
     * 班次id
     */
    private Long shiftId;

    /**
     * 班次名称（冗余）
     */
    private String shiftName;

    /**
     * 交班人id
     */
    private Long fromUserId;

    /**
     * 交班人姓名（冗余）
     */
    private String fromUserName;

    /**
     * 交接说明（待处理事项/注意事项）
     */
    private String handoverRemark;

    /**
     * 是否删除(0正常 1已删除)
     */
    @TableLogic
    private String isDeleted;
}
