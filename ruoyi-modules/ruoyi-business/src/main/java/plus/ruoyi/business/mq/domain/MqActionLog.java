package plus.ruoyi.business.mq.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 消息处置留痕实体 b_mq_action_log。
 * <p>
 * 只增不改的流水表：没有 update_time、没有 is_deleted，也不继承 BaseEntity。
 * 与 MqMessage 同理，多租户列由插件在 SQL 层补写；处置人直接用操作时的登录态快照，
 * 不写审计人列，避免框架元对象填充器去写表里不存在的列。
 *
 */
@Data
@TableName("b_mq_action_log")
public class MqActionLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 消息ID */
    private Long msgId;

    /** 管道ID */
    private Long pipelineId;

    /** 动作类型(字典 mq_message_action：1单条重投 2取消消息) */
    private String actionType;

    /** 状态流转描述（如「最终失败 → 待消费」） */
    private String transitionDesc;

    /** 处置原因（10~512 字，由操作人填写） */
    private String reason;

    /** 处置结果(字典 sys_success_flag：1成功 2失败) */
    private String resultStatus;

    /** 失败详情（并发冲突等，截断到 500 字符） */
    private String failDetail;

    /** 操作人用户ID */
    private Long applyUserId;

    /** 操作人姓名（登录态快照，用户改名后留痕不变） */
    private String applyUserName;

    /** 创建时间 */
    private Date createTime;
}
