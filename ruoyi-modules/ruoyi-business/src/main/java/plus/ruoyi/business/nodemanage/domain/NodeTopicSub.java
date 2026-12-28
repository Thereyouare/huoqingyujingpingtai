package plus.ruoyi.business.nodemanage.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 节点订阅关系 b_node_topic_sub
 * <p>
 * 存「运行态」：分区数、位点、积压量。节点表上的 subscribeTopics 是「配置」，
 * 本表由 位点采集任务刷新；未落地时列表返回空态。
 *
 */
@Data
@TableName("b_node_topic_sub")
public class NodeTopicSub implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 节点ID */
    private Long nodeId;

    /** 节点编码冗余 */
    private String nodeCode;

    /** 主题名称 */
    private String topicName;

    /** 消费组（不同组不重复消费） */
    private String consumerGroup;

    /** 分区数 */
    private Integer partitionCount;

    /** 当前已消费位点 */
    private Long currentOffset;

    /** 最新位点 */
    private Long latestOffset;

    /** 积压量 = 库内未消费完的消息条数（原字段名 lag 与 MySQL 关键字冲突，已更名） */
    @TableField("backlog_count")
    private Long backlogCount;

    /** 最近消费时间（长时间不动=停摆） */
    private Date lastConsumeTime;

    /** 本次采集时间 */
    private Date collectTime;
}
