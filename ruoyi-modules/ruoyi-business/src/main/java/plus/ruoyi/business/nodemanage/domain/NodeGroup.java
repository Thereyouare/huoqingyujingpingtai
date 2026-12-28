package plus.ruoyi.business.nodemanage.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 节点分组 b_node_group（树形，最多两级）
 * <p>
 * 分组的用途是「批量绑定过载保护策略」与「任务迁移找同组目标」，不承担组织架构语义。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_node_group")
public class NodeGroup extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 父分组，0=顶级（最多两级） */
    private Long parentId;

    /** 分组名称 */
    private String groupName;

    /** 层级路径，如 /华东/机房A */
    private String groupPath;

    /** 排序 */
    private Integer orderNum;

    /** 备注 */
    private String remark;

    /** 是否删除 */
    @TableLogic
    private String isDeleted;
}
