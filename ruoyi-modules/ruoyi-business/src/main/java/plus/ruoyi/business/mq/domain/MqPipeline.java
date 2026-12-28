package plus.ruoyi.business.mq.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 消息消费管道配置实体 b_mq_pipeline。
 * <p>
 * 一条管道 = 一个业务类型 + 一个 Topic + 一个消费组 + 一套重试/保留策略。
 * 重试次数、重试间隔、积压阈值、保留天数都放在这里，不允许写死在 Java 里：
 * 现场按设备和业务量调整这些参数时，只能改表，不能改代码。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_mq_pipeline")
public class MqPipeline extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 管道名称（全局唯一） */
    private String pipelineName;

    /** 业务类型(字典 mq_biz_type：1抽帧任务[含图片识别] 5抽帧回写；2/3/4 已停用，存量消息仍按字典翻译) */
    private String bizType;

    /** Kafka Topic（短名，发送时由 KFTopicUtil 拼接前缀） */
    private String topicName;

    /** 消费者组 */
    private String consumerGroup;

    /** 消费节点分组ID集合，逗号分隔（仅用于展示/筛选，不校验分组是否存在） */
    private String nodeGroupIds;

    /** 最大重试次数（用尽后按 over_limit_action 处理） */
    private Integer retryMax;

    /** 重试间隔秒数，决定 next_retry_time = 失败时刻 + 该值 */
    private Integer retryIntervalSeconds;

    /** 超限后处理动作(字典 mq_over_limit_action：1标记失败并告警 2仅标记失败) */
    private String overLimitAction;

    /** 积压预警阈值（待消费条数），0 视为不预警由服务层兜底 */
    private Long lagWarnThreshold;

    /** 积压预警抑制间隔分钟数，同一管道在该窗口内最多写一条预警 */
    private Integer lagWarnIntervalMinutes;

    /** 预警接收人用户ID集合，逗号分隔（为空则只记录不发送） */
    private String warnReceiverIds;

    /** 补投批量大小，每轮每个管道最多补投/重投多少条 */
    private Integer dispatchBatchSize;

    /** 消息保留天数，终态消息超过该天数由清理任务物理删除 */
    private Integer messageKeepDays;

    /** 启用状态(字典 sys_enable_status：1启用 0禁用) */
    private String status;

    /** 备注 */
    private String remark;

    /** 是否删除(0正常 1已删除) */
    @TableLogic
    private String isDeleted;
}
