package plus.ruoyi.business.notify.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 通知渠道类型（字典 notify_channel_type）
 * <p>
 * 一种渠道类型在库里只允许一行（uk_channel_type），页面按「勾选启用 + 展开该渠道参数」展示。
 *
 */
@Getter
@RequiredArgsConstructor
public enum NotifyChannelTypeEnum {

    /**
     * 站内消息：SSE 定向推送，无外部接口
     */
    IN_SITE("in_site", "站内消息"),

    /**
     * 短信
     */
    SMS("sms", "短信"),

    /**
     * 语音外呼
     */
    VOICE("voice", "语音外呼"),

    /**
     * 对讲
     */
    INTERCOM("intercom", "对讲"),

    /**
     * APP 推送（原 one_click 一键告警并入此类）
     */
    PUSH("push", "APP推送");

    private final String code;

    private final String label;

    /**
     * 按编码取枚举。
     *
     * @param code 编码
     * @return 匹配的枚举，无匹配返回 null
     */
    public static NotifyChannelTypeEnum of(String code) {
        for (NotifyChannelTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 编码是否合法。
     *
     * @param code 编码
     * @return 合法返回 true
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 按编码取中文名。
     *
     * @param code 编码
     * @return 中文名，无匹配返回原编码
     */
    public static String labelOf(String code) {
        NotifyChannelTypeEnum item = of(code);
        return item == null ? code : item.label;
    }
}
