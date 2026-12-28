package plus.ruoyi.business.nodemanage.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 过载保护策略生效范围（b_node_guard_policy.scope_type）
 * <p>
 * 生效顺序：节点级策略 &gt; 分组级策略 &gt; 内置常量。
 *
 */
@Getter
@RequiredArgsConstructor
public enum NodeScopeTypeEnum {

    GROUP("1", "节点分组"),
    NODE("2", "单节点");

    private final String code;
    private final String label;

    public static NodeScopeTypeEnum of(String code) {
        for (NodeScopeTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }

    public static String labelOf(String code) {
        NodeScopeTypeEnum item = of(code);
        return item == null ? null : item.getLabel();
    }
}
