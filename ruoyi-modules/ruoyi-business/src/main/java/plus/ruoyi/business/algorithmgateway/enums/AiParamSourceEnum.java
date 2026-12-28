package plus.ruoyi.business.algorithmgateway.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 算法参数取值来源枚举（字典 ai_param_source，对应 b_ai_param.value_source）
 * <p>
 * 两位编码：十位表示它属于哪个一级分类，个位是同一个分类里的序号，
 * 这样页面可以按「分类」直接过滤候选来源，不需要额外维护一张对应表。
 */
@Getter
@RequiredArgsConstructor
public enum AiParamSourceEnum {

    /** 图片：图片参数专用（十位 2） */
    IMAGE("21", "图片", AiParamCategoryEnum.IMAGE),

    /** 固定值：固定参数专用（十位 3） */
    FIXED_VALUE("31", "固定值", AiParamCategoryEnum.FIXED),

    /** 密钥容器：取 appId / appKey / appSecret，不落明文 */
    SECRET("32", "密钥容器", AiParamCategoryEnum.FIXED),

    /** 算法名 */
    ALGO_NAME("33", "算法名", AiParamCategoryEnum.FIXED),

    /** 算法版本 */
    ALGO_VERSION("34", "算法版本", AiParamCategoryEnum.FIXED),

    /** 设备编码（十位 4：设备参数） */
    DEVICE_CODE("41", "设备编码", AiParamCategoryEnum.DEVICE),

    /** 设备名称 */
    DEVICE_NAME("42", "设备名称", AiParamCategoryEnum.DEVICE),

    /** 节点编码 */
    NODE_CODE("43", "节点编码", AiParamCategoryEnum.DEVICE),

    /** 帧序号 */
    FRAME_NO("44", "帧序号", AiParamCategoryEnum.DEVICE),

    /** 采集时间 */
    GRAB_TIME("45", "采集时间", AiParamCategoryEnum.DEVICE),

    /** 任务号 */
    TASK_NO("46", "任务号", AiParamCategoryEnum.DEVICE),

    /** 时间戳（十位 5：自定义参数） */
    TIMESTAMP("51", "时间戳", AiParamCategoryEnum.CUSTOM),

    /** 随机串 */
    NONCE("52", "随机串", AiParamCategoryEnum.CUSTOM),

    /** 图片摘要 */
    IMAGE_DIGEST("53", "图片摘要", AiParamCategoryEnum.CUSTOM),

    /** 表达式：可引用基础参数 */
    EXPRESSION("54", "表达式", AiParamCategoryEnum.CUSTOM),

    /** 加密值 */
    ENCRYPTED("55", "加密值", AiParamCategoryEnum.CUSTOM),

    /** 签名中间值：供签名模板引用 */
    SIGN_INTERMEDIATE("56", "签名中间值", AiParamCategoryEnum.CUSTOM);

    /** 来源编码（落库值） */
    private final String code;

    /** 来源中文名 */
    private final String label;

    /** 该来源所属的一级分类 */
    private final AiParamCategoryEnum category;

    /**
     * 按编码取枚举
     *
     * @param code 来源编码
     * @return 对应枚举，未匹配返回 null
     */
    public static AiParamSourceEnum of(String code) {
        for (AiParamSourceEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 编码是否合法
     *
     * @param code 来源编码
     * @return true 合法
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取中文名
     *
     * @param code 来源编码
     * @return 中文名，未匹配返回编码本身
     */
    public static String labelOf(String code) {
        AiParamSourceEnum item = of(code);
        return item == null ? code : item.getLabel();
    }

    /**
     * 该来源是否属于指定的一级分类
     * <p>
     * 用于保存时校验「分类与来源必须匹配」：图片参数只能选图片，设备参数只能选设备类来源。
     *
     * @param sourceCode   来源编码
     * @param categoryCode 分类编码
     * @return true 匹配
     */
    public static boolean belongsTo(String sourceCode, String categoryCode) {
        AiParamSourceEnum source = of(sourceCode);
        return source != null && source.getCategory().getCode().equals(categoryCode);
    }
}
