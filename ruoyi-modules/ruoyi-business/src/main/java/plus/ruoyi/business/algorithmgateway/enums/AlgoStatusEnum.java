package plus.ruoyi.business.algorithmgateway.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 算法状态枚举（字典 algo_status，对应 b_ai_config.status）
 * <p>
 * 「草稿」是新建但还没准备好的算法，不参与识别；「启用」是识别链路唯一可取到的状态；
 * 「停用」是人工下线，历史调用记录仍可查看。同一算法名称下同一时刻只允许一个版本启用。
 * <p>
 * 没有「熔断中」状态：算法可用性由执行端在调用现场判断（超时、失败退避），
 * 控制面不维护第二份运行态，避免两边判断不一致。
 */
@Getter
@RequiredArgsConstructor
public enum AlgoStatusEnum {

    /** 草稿：可编辑、不可被识别链路取到 */
    DRAFT("0", "草稿"),

    /** 启用：识别链路可以取到 */
    ENABLED("1", "启用"),

    /** 停用：人工下线，不再参与识别 */
    DISABLED("2", "停用");

    /** 状态编码（落库值） */
    private final String code;

    /** 状态中文名（提示文案用） */
    private final String label;

    /**
     * 按编码取枚举
     *
     * @param code 状态编码
     * @return 对应枚举，未匹配返回 null
     */
    public static AlgoStatusEnum of(String code) {
        for (AlgoStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 编码是否合法
     *
     * @param code 状态编码
     * @return true 合法
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取中文名
     *
     * @param code 状态编码
     * @return 中文名，未匹配返回编码本身
     */
    public static String labelOf(String code) {
        AlgoStatusEnum item = of(code);
        return item == null ? code : item.getLabel();
    }

    /**
     * 该状态是否可被识别链路取到（当前只有「启用」）
     * <p>
     * 所有判断算法可用性的地方都调这里，将来增加状态只改枚举一处。
     *
     * @param code 状态编码
     * @return true 可用
     */
    public static boolean isAvailable(String code) {
        return ENABLED.getCode().equals(code);
    }
}
