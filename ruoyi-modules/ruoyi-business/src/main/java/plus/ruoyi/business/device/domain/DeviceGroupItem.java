package plus.ruoyi.business.device.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 设备分组明细对象 b_device_group_item
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_device_group_item")
public class DeviceGroupItem extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @TableId(value = "id")
    private Long id;

    /** 分组id(b_device_group.id) */
    private Long groupId;

    /** 设备id(b_device_info.id) */
    private Long deviceId;
}
