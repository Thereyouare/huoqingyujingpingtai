package plus.ruoyi.business.framestrategy.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 抽帧策略状态（对应字典 frame_strategy_status）
 * <p>
 * 为什么不能复用 {@code DictEnableStatus}：策略是三态（草稿/生效/停用），
 * 「生效」与「启用」在调度里是两种含义，复用两态枚举会把「草稿」当成「停用」处理，
 * 导致刚建好还没核对的策略被当成故障排除对象。
 *
 */
@Getter
@AllArgsConstructor
public enum FrameStrategyStatusEnum {

    /** 草稿：参数还没核对完，调度不采用该策略 */
    DRAFT(0, "草稿"),
    /** 生效：调度采用该策略 */
    EFFECTIVE(1, "生效"),
    /** 停用：调度不采用，其覆盖分组回落全局默认策略 */
    DISABLED(2, "停用");

    private final Integer code;
    private final String label;

    /**
     * 按编码取枚举，空值或非法值返回 null（查询条件用，不能抛异常）
     */
    public static FrameStrategyStatusEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (FrameStrategyStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 是否可用于调度：只有「生效」才参与本轮调度
     */
    public static boolean isEffective(Integer code) {
        return EFFECTIVE.code.equals(code);
    }

    /**
     * 中文名，未知编码返回「未知」
     */
    public static String labelOf(Integer code) {
        FrameStrategyStatusEnum item = of(code);
        return item == null ? "未知" : item.getLabel();
    }
}
