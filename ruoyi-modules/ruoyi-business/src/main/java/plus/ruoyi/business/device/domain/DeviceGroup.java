package plus.ruoyi.business.device.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 设备分组对象 b_device_group
 * <p>
 * 分组为平铺结构，不设层级；分组与设备是多对一（设备表持有 group_id）。
 * 分组与巡检策略是一对多但外键在分组侧：一个分组只能关联一条巡检策略。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_device_group")
public class DeviceGroup extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @TableId(value = "id")
    private Long id;

    /** 分组名称 */
    private String groupName;

    /** 关联责任人用户ID，逗号分隔（工单派单时优先匹配） */
    private String ownerUserIds;

    /** 订阅Topic，逗号分隔（设备经分组继承节点订阅关系） */
    private String topics;

    /** 启用状态(0停用 1启用) */
    private String status;

    /** 关联的巡检策略ID（一个分组只能关联一条策略） */
    private Long inspectPolicyId;

    /** 备注 */
    private String remark;

    /** 是否删除(0正常 1已删除) */
    @TableLogic
    private String isDeleted;
}
