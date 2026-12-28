package plus.ruoyi.business.nodemanage.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 节点事件留痕 b_node_event
 * <p>
 * 只写不改（没有 updateBy/updateTime），用于详情页时间轴与问题追溯。
 *
 */
@Data
@TableName("b_node_event")
public class NodeEvent implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 节点ID（订阅变更也记节点） */
    private Long nodeId;

    /** 节点编码冗余 */
    private String nodeCode;

    /** 事件类型，见 NodeEventTypeEnum */
    private String eventType;

    /** 级别：1提示 2重要 3严重 */
    private String eventLevel;

    /** 事件内容（含变更前后值） */
    private String eventContent;

    /** 操作人（系统事件填「系统」） */
    private String operatorName;

    /** 发生时间 */
    private Date createTime;
}
