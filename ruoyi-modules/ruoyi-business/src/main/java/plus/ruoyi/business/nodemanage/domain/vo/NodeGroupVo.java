package plus.ruoyi.business.nodemanage.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import plus.ruoyi.business.nodemanage.domain.NodeGroup;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 节点分组 VO（树形）
 *
 */
@Data
@AutoMapper(target = NodeGroup.class)
public class NodeGroupVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 父分组 */
    private Long parentId;

    /** 分组名称 */
    private String groupName;

    /** 层级路径 */
    private String groupPath;

    /** 排序 */
    private Integer orderNum;

    /** 备注 */
    private String remark;

    /** 该分组下的节点数（只读统计） */
    private Long nodeCount;

    /** 子分组（两级结构，仅顶级节点带） */
    private List<NodeGroupVo> children;

    /** 创建时间 */
    private Date createTime;
}
