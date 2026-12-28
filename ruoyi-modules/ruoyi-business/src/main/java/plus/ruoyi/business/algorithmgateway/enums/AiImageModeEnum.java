package plus.ruoyi.business.algorithmgateway.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 图片编码形态枚举（字典 ai_image_mode，对应 b_ai_param.image_mode）
 * <p>
 * 不同的算法平台对图片的承载方式不一样：有的收裸 base64，有的要求 data URI，
 * 有的要先上传拿地址，有的走 multipart 文件字段。这条枚举决定执行端怎么把图片放进去。
 */
@Getter
@RequiredArgsConstructor
public enum AiImageModeEnum {

    /** 直接放图片 base64 */
    BASE64("1", "裸 base64"),

    /** data:image/jpeg;base64,... */
    DATA_URI("2", "data URI"),

    /** 图片地址 URL（需先上传） */
    URL("3", "图片地址 URL"),

    /** 作为 multipart 文件字段上传 */
    MULTIPART("4", "multipart 文件");

    /** 形态编码（落库值） */
    private final String code;

    /** 形态中文名 */
    private final String label;

    /**
     * 按编码取枚举
     *
     * @param code 形态编码
     * @return 对应枚举，未匹配返回 null
     */
    public static AiImageModeEnum of(String code) {
        for (AiImageModeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 编码是否合法
     *
     * @param code 形态编码
     * @return true 合法
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取中文名
     *
     * @param code 形态编码
     * @return 中文名，未匹配返回编码本身
     */
    public static String labelOf(String code) {
        AiImageModeEnum item = of(code);
        return item == null ? code : item.getLabel();
    }
}
