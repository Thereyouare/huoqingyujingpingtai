package plus.ruoyi.business.mq.enums;

import cn.hutool.core.util.StrUtil;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 消息失败原因枚举（字典 mq_fail_reason）。
 * <p>
 * 失败原因用于「按原因排查」，所以必须落到固定的几类，不能让异常类名直接进库：
 * 消费方抛出什么异常我们无法控制，但可以按异常类型与关键词做归因。
 *
 */
@Getter
@RequiredArgsConstructor
public enum MqFailReasonEnum {

    /** 拉流超时：抓帧/识别读取设备流超时 */
    STREAM_TIMEOUT("1", "拉流超时"),

    /** 地址失效：播放地址/设备地址不可达 */
    ADDRESS_INVALID("2", "地址失效"),

    /** 设备离线：设备状态不满足消费前置条件 */
    DEVICE_OFFLINE("3", "设备离线"),

    /** 消息体积超限：payload 超出允许长度 */
    PAYLOAD_OVER_LIMIT("4", "消息体积超限"),

    /** 反序列化失败：报文无法解析 */
    DESERIALIZE_FAILED("5", "反序列化失败"),

    /** 处理异常：其余未归因异常 */
    PROCESS_ERROR("6", "处理异常"),

    /** 报文已过期：补投时按 msg_key 回表也重组不出来（任务已终态或被清理） */
    PAYLOAD_EXPIRED("7", "报文已过期");

    /**
     * 字典值（落库口径）
     */
    private final String code;

    /**
     * 字典标签（页面/日志展示口径）
     */
    private final String label;

    /**
     * 取整型字典值。
     *
     * @return 整型字典值
     */
    public Integer intCode() {
        return Integer.valueOf(code);
    }

    /**
     * 按字典值解析枚举。
     *
     * @param code 字典值
     * @return 匹配的枚举，未匹配返回 null
     */
    public static MqFailReasonEnum of(String code) {
        for (MqFailReasonEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 判断字典值是否合法。
     *
     * @param code 字典值
     * @return 合法返回 true
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取字典标签，未匹配时原样返回字典值。
     *
     * @param code 字典值
     * @return 中文标签
     */
    public static String labelOf(String code) {
        MqFailReasonEnum item = of(code);
        return item == null ? code : item.getLabel();
    }

    /**
     * 按异常归因失败原因。
     * <p>
     * 归因顺序：先看异常类名（超时/解析类异常最可靠），再看异常消息关键词，
     * 都命中不了就归到「处理异常」，保证任何异常都能落一个合法原因。
     *
     * @param throwable 消费方抛出的异常，可为 null
     * @return 失败原因枚举，永不为 null
     */
    public static MqFailReasonEnum fromException(Throwable throwable) {
        if (throwable == null) {
            return PROCESS_ERROR;
        }
        String className = throwable.getClass().getSimpleName();
        String message = StrUtil.nullToEmpty(throwable.getMessage());
        String lowerClass = StrUtil.nullToEmpty(className).toLowerCase();
        String lowerMessage = message.toLowerCase();

        // 超时类异常：java.util.concurrent.TimeoutException / SocketTimeoutException 等
        if (lowerClass.contains("timeout") || lowerMessage.contains("timeout")
                || lowerMessage.contains("timed out")) {
            return STREAM_TIMEOUT;
        }
        // 地址类异常：UnknownHostException / ConnectException 等，说明播放地址或设备地址不可达
        if (lowerClass.contains("unknownhost") || lowerClass.contains("connect")
                || lowerMessage.contains("unknown host") || lowerMessage.contains("connection refused")
                || lowerMessage.contains("no route")) {
            return ADDRESS_INVALID;
        }
        // 解析类异常：JSON 解析失败说明报文格式与约定不一致
        if (lowerClass.contains("json") || lowerClass.contains("parse")
                || lowerMessage.contains("json") || lowerMessage.contains("deserialize")
                || lowerMessage.contains("cannot construct")) {
            return DESERIALIZE_FAILED;
        }
        // 体积类异常：报文过长
        if (lowerMessage.contains("too large") || lowerMessage.contains("length exceeds")) {
            return PAYLOAD_OVER_LIMIT;
        }
        return PROCESS_ERROR;
    }
}
