package plus.ruoyi.business.nodemanage.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 节点可订阅 Topic 选项
 * <p>
 * 选项只来自消息中枢里已启用的抽帧任务管道，页面不再允许手填：
 * 手填会写出执行端根本消费不到的 Topic，任务生成后投递到无人订阅的主题，
 * 表现为「任务一直是已投递、节点一直空转」。
 *
 */
@Data
public class NodeTopicOptionVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 订阅值：实际 Kafka Topic（已按 kafka.topic-prefix 拼好前缀）
     */
    private String topicName;

    /**
     * 管道里的 Topic 短名（不含前缀），便于页面比对配置
     */
    private String shortName;

    /**
     * 管道名称，页面下拉里显示「管道名（Topic）」
     */
    private String pipelineName;

    /**
     * 管道业务类型字典值
     */
    private String bizType;

    /**
     * 管道业务类型中文
     */
    private String bizTypeName;

    /**
     * 消费组，执行端据此建消费者
     */
    private String consumerGroup;
}
