package plus.ruoyi.business.workorder.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 工单处置结论枚举
 * <p>
 * 原有的「误报」结论已删除：误报应在告警复核阶段拦截，
 * 进入工单说明现场已确认为真火情，工单处置不应再出现误报结论。
 *
 */
@Getter
@RequiredArgsConstructor
public enum DisposeResultEnum {

    /**
     * 已扑灭
     */
    EXTINGUISHED("1", "已扑灭"),

    /**
     * 已控制
     */
    CONTROLLED("2", "已控制"),

    /**
     * 需支援
     */
    NEED_SUPPORT("3", "需支援"),

    /**
     * 其他
     */
    OTHER("4", "其他");

    private final String code;

    private final String label;

    /**
     * 根据编码取枚举。
     *
     * @param code 处置结论编码
     * @return 对应枚举，编码非法时返回 null
     */
    public static DisposeResultEnum of(String code) {
        for (DisposeResultEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 判断编码是否合法。
     *
     * @param code 处置结论编码
     * @return 合法返回 true
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取处置结论中文名，编码非法时返回空串。
     *
     * @param code 处置结论编码
     * @return 处置结论中文名
     */
    public static String labelOf(String code) {
        DisposeResultEnum item = of(code);
        return item == null ? "" : item.label;
    }
}
