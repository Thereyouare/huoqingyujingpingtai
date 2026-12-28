package plus.ruoyi.business.algorithmgateway.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 算法结果类型枚举（字典 algo_result_type）
 * <p>
 * 本枚举只描述结果「是什么」，不决定告警等级：
 * 等级与结果编码的对应关系配在「火情告警 &gt; 告警规则配置」里。
 *
 */
@Getter
@RequiredArgsConstructor
public enum AlgoResultTypeEnum {

    /** 火情类：通常对应火情告警 */
    FIRE("1", "火情类"),

    /** 烟雾类：通常对应烟雾告警 */
    SMOKE("2", "烟雾类"),

    /** 非火情类：如车辆、人员，通常用于人工复核 */
    NON_FIRE("3", "非火情类"),

    /** 其他：无法归类的返回结果 */
    OTHER("4", "其他");

    /** 结果类型编码（落库值） */
    private final String code;

    /** 结果类型中文名 */
    private final String label;

    /**
     * 按编码取枚举
     *
     * @param code 结果类型编码
     * @return 对应枚举，未匹配返回 null
     */
    public static AlgoResultTypeEnum of(String code) {
        for (AlgoResultTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 编码是否合法
     *
     * @param code 结果类型编码
     * @return true 合法
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取中文名
     *
     * @param code 结果类型编码
     * @return 中文名，未匹配返回编码本身
     */
    public static String labelOf(String code) {
        AlgoResultTypeEnum item = of(code);
        return item == null ? code : item.getLabel();
    }
}
