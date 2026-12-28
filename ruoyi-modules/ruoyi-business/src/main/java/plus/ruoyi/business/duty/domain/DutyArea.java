package plus.ruoyi.business.duty.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 值班区域对象 b_duty_area
 *
 * @author panchuang
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_duty_area")
public class DutyArea extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @TableId(value = "id")
    private Long id;

    /** 区域名称 */
    private String areaName;

    /** 区域状态(0禁用 1启用)，禁用后不参与告警路由 */
    private Integer areaStatus;

    /** 备注 */
    private String remark;

    /** 是否删除(0正常 1已删除) */
    @TableLogic
    private String isDeleted;
}
