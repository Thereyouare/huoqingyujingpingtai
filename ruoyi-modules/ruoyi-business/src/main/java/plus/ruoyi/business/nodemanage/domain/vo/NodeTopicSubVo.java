package plus.ruoyi.business.nodemanage.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import plus.ruoyi.business.nodemanage.domain.NodeTopicSub;
import plus.ruoyi.common.excel.annotation.ExcelDictFormat;
import plus.ruoyi.common.excel.convert.ExcelDictConvert;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 节点订阅关系 VO
 * <p>
 * 订阅健康状态是算出来的（不落库）：积压量持续增长=积压增长，长时间不消费=消费停滞。
 *
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = NodeTopicSub.class)
public class NodeTopicSubVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 节点ID */
    private Long nodeId;

    /** 主题名称 */
    @ExcelProperty("主题名称")
    private String topicName;

    /** 消费组 */
    @ExcelProperty("消费组")
    private String consumerGroup;

    /** 分区数 */
    @ExcelProperty("分区数")
    private Integer partitionCount;

    /** 当前已消费位点 */
    @ExcelProperty("已消费位点")
    private Long currentOffset;

    /** 最新位点 */
    @ExcelProperty("最新位点")
    private Long latestOffset;

    /** 积压量 */
    @ExcelProperty("积压量")
    private Long backlogCount;

    /** 最近消费时间 */
    @ExcelProperty("最近消费时间")
    private Date lastConsumeTime;

    /** 订阅健康状态：1正常 2积压增长 3消费停滞 4未订阅 */
    @ExcelProperty(value = "订阅状态", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "node_topic_state")
    private String topicState;

    /** 订阅状态中文名 */
    private String topicStateName;
}
