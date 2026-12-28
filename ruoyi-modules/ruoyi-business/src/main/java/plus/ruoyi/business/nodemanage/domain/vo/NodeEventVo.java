package plus.ruoyi.business.nodemanage.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import plus.ruoyi.business.nodemanage.domain.NodeEvent;
import plus.ruoyi.common.excel.annotation.ExcelDictFormat;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 节点事件 VO（详情页时间轴）
 *
 */
@Data
@AutoMapper(target = NodeEvent.class)
public class NodeEventVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 节点ID */
    private Long nodeId;

    /** 节点编码 */
    private String nodeCode;

    /** 事件类型 */
    @ExcelDictFormat(dictType = "node_event_type")
    private String eventType;

    /** 事件类型中文名 */
    private String eventTypeName;

    /** 级别：1提示 2重要 3严重 */
    private String eventLevel;

    /** 事件内容 */
    private String eventContent;

    /** 操作人 */
    private String operatorName;

    /** 发生时间 */
    private Date createTime;
}
