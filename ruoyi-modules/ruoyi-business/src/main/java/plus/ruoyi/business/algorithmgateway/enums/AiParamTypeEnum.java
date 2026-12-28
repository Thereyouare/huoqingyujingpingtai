package plus.ruoyi.business.algorithmgateway.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 算法参数写入位置枚举（字典 ai_param_type，对应 b_ai_param.param_type）
 * <p>
 * 写入位置决定参数落在 HTTP 请求的哪一段：body / header / query / path / form / multipart / cookie。
 * 同一条配置里同一个位置 + 同一个键名不允许重复，否则后写的会覆盖先写的。
 */
@Getter
@RequiredArgsConstructor
public enum AiParamTypeEnum {

    /** 请求体 JSON */
    BODY("1", "body"),

    /** 请求头 */
    HEADER("2", "header"),

    /** URL 参数 */
    QUERY("3", "query"),

    /** URL 路径占位 */
    PATH("4", "path"),

    /** form-urlencoded */
    FORM("5", "form"),

    /** multipart 表单 */
    MULTIPART("6", "multipart"),

    /** Cookie */
    COOKIE("7", "cookie");

    /** 位置编码（落库值） */
    private final String code;

    /** 位置名称 */
    private final String label;

    /**
     * 按编码取枚举
     *
     * @param code 位置编码
     * @return 对应枚举，未匹配返回 null
     */
    public static AiParamTypeEnum of(String code) {
        for (AiParamTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 编码是否合法
     *
     * @param code 位置编码
     * @return true 合法
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取名称
     *
     * @param code 位置编码
     * @return 名称，未匹配返回编码本身
     */
    public static String labelOf(String code) {
        AiParamTypeEnum item = of(code);
        return item == null ? code : item.getLabel();
    }

    /**
     * 是否是「键值对」形态（query / form / header / cookie）
     * <p>
     * 这四类在前端用键值列表面板编辑，body 用 JSON 树面板编辑；
     * 数组下标（param_key 里的 [n]）只对 body 有意义。
     *
     * @param code 位置编码
     * @return true 键值对形态
     */
    public static boolean isKeyValueShape(String code) {
        return HEADER.getCode().equals(code)
            || QUERY.getCode().equals(code)
            || FORM.getCode().equals(code)
            || COOKIE.getCode().equals(code);
    }
}
