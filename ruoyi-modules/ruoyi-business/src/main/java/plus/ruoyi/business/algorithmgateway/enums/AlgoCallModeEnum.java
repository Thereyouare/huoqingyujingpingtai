package plus.ruoyi.business.algorithmgateway.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 算法调用方式枚举（字典 algo_call_mode）
 * <p>
 * 现网两家平台都是同步 HTTP，因此「异步」目前只是落库留痕：
 * 真正异步识别由「消息中枢」的消费者驱动，不配置回调地址。
 *
 */
@Getter
@RequiredArgsConstructor
public enum AlgoCallModeEnum {

    /** 同步：调用方等待接口返回 */
    SYNC("0", "同步"),

    /** 异步：调用方投递消息，由消费者驱动 */
    ASYNC("1", "异步");

    /** 调用方式编码（落库值） */
    private final String code;

    /** 调用方式中文名 */
    private final String label;

    /**
     * 按编码取枚举
     *
     * @param code 调用方式编码
     * @return 对应枚举，未匹配返回 null
     */
    public static AlgoCallModeEnum of(String code) {
        for (AlgoCallModeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 编码是否合法
     *
     * @param code 调用方式编码
     * @return true 合法
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取中文名
     *
     * @param code 调用方式编码
     * @return 中文名，未匹配返回编码本身
     */
    public static String labelOf(String code) {
        AlgoCallModeEnum item = of(code);
        return item == null ? code : item.getLabel();
    }
}
