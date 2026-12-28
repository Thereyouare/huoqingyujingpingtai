package plus.ruoyi.business.mq.support;

/**
 * 消息中枢中「与 DDL 绑定」的少量取值。
 * <p>
 * 这里只允许出现数据库列长度/表结构决定的硬约束：列宽改了这个常量要跟着改。
 * 重试次数、保留天数、积压阈值等可调参数一律读管道配置（b_mq_pipeline），
 * 绝不在这里写 Java 默认值，否则页面改了配置反而不生效。
 */
public final class MqDefinition {

    private MqDefinition() {
    }

    /**
     * payload_preview 列长度（varchar 2048）。
     * 列表页只展示预览，完整报文留在 payload 列，避免列表查询把 longtext 拖出来。
     */
    public static final int PAYLOAD_PREVIEW_LENGTH = 2048;

    /**
     * fail_detail 列长度（varchar 500）。
     * 异常堆栈可能很长，入库前必须截断，否则会因超长导致整条消息的状态更新失败。
     */
    public static final int FAIL_DETAIL_LENGTH = 500;

    /**
     * 消息状态字典类型（对应 b_mq_message.msg_status）。
     */
    public static final String DICT_MQ_MESSAGE_STATUS = "mq_message_status";
}
