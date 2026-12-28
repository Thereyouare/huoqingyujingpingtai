package plus.ruoyi.business.duty.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 值班区域设备分组关联对象 b_duty_area_group
 * 一个值班区域可绑定多个设备分组，一个设备分组只归属一个值班区域
 *
 * @author panchuang
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_duty_area_group")
public class DutyAreaGroup extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @TableId(value = "id")
    private Long id;

    /** 值班区域id(b_duty_area.id) */
    private Long areaId;

    /** 设备分组id(b_device_group.id) */
    private Long groupId;
}
