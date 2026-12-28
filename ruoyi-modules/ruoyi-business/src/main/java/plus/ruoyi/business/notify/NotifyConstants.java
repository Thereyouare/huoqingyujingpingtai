package plus.ruoyi.business.notify;

/**
 * 通知模块常量。
 * <p>
 * 只放「没有枚举归属、又被多处引用」的常量：
 * 渠道类型与发送状态一律走 {@code plus.ruoyi.business.notify.enums} 下的枚举，不要在这里再抄一遍编码。
 */
public final class NotifyConstants {

    /**
     * 凭证掩码：页面只回显这串字符，真实密文不出库房
     */
    public static final String APP_KEY_MASK = "******";

    /**
     * 站内通知定向推送的 SSE 消息类型（区别于实时告警广播 fire_alarm）
     */
    public static final String SSE_NOTIFY_TYPE = "fire_alarm_notify";

    /**
     * 一分钟的毫秒数：去重窗口按分钟配置，计算时间基准时用它换算
     */
    public static final long MINUTE_MILLIS = 60L * 1000L;

    /**
     * 渠道状态：启用（与 sys_enable_status 字典同口径，历史 Integer 字段沿用它比较）
     */
    public static final int CHANNEL_STATUS_ENABLED = 1;

    /**
     * 渠道状态：停用
     */
    public static final int CHANNEL_STATUS_DISABLED = 0;

    /**
     * 降级顺序未设置时的取值：没填顺序的渠道排在最前面先试，与「填写顺序 = 尝试顺序」的直觉一致
     */
    public static final int DEGRADE_ORDER_UNSET = 0;

    private NotifyConstants() {
    }
}
