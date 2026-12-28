package plus.ruoyi.business.algorithmgateway.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 算法参数一级分类枚举（字典 ai_param_category，对应 b_ai_param.param_category）
 * <p>
 * 分类决定「这个参数的值从哪来」，也决定它在参数面板的哪个区块：
 * 设备参数由系统按设备带入，图片参数一条配置只能有一个，固定参数必须填值，
 * 自定义参数是表达式或中间值。分类与取值来源必须匹配，否则保存时拒绝。
 */
@Getter
@RequiredArgsConstructor
public enum AiParamCategoryEnum {

    /** 设备参数：值由系统按当前设备带入 */
    DEVICE("1", "设备参数"),

    /** 图片参数：一条配置只能有一个 */
    IMAGE("2", "图片参数"),

    /** 固定参数：值固定，必须填 */
    FIXED("3", "固定参数"),

    /** 自定义参数：表达式或中间值 */
    CUSTOM("4", "自定义参数");

    /** 分类编码（落库值） */
    private final String code;

    /** 分类中文名 */
    private final String label;

    /**
     * 按编码取枚举
     *
     * @param code 分类编码
     * @return 对应枚举，未匹配返回 null
     */
    public static AiParamCategoryEnum of(String code) {
        for (AiParamCategoryEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 编码是否合法
     *
     * @param code 分类编码
     * @return true 合法
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取中文名
     *
     * @param code 分类编码
     * @return 中文名，未匹配返回编码本身
     */
    public static String labelOf(String code) {
        AiParamCategoryEnum item = of(code);
        return item == null ? code : item.getLabel();
    }
}
