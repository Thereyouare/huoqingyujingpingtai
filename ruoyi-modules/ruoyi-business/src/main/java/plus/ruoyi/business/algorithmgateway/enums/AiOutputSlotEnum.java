package plus.ruoyi.business.algorithmgateway.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 输出字段槽位枚举（字典 ai_output_slot，对应 b_ai_output.slot）
 * <p>
 * 六个固定槽位（告警类型 / 置信度 / 是否告警 / 检测框 / 经度 / 纬度）决定识别结果怎么判或随结果记录，
 * 其余字段一律走「附加字段」只记录不参与判定。
 * 固定槽位都不强制配：算法返回什么由算法自己定，本项目不限制算法的输出必须包含某一项；
 * 1~6 每个槽位同一配置至多一条。
 */
@Getter
@RequiredArgsConstructor
public enum AiOutputSlotEnum {

    /** 告警类型：算法返回的结果本身，如 fire / smoke / person */
    ALARM_TYPE("1", "告警类型"),

    /** 置信度：归一化到 0~1 */
    CONFIDENCE("2", "置信度"),

    /** 是否告警：布尔或 0/1（v3 由「是否命中」更名，统一业务措辞） */
    HAS_ALARM("3", "是否告警"),

    /** 检测框：原样保留 */
    BOX("4", "检测框"),

    /** 经度：坐标类返回在一个槽位里放不下经纬度，拆成两个槽位（v3 追加） */
    LONGITUDE("5", "经度"),

    /** 纬度：坐标类返回在一个槽位里放不下经纬度，拆成两个槽位（v3 追加） */
    LATITUDE("6", "纬度"),

    /** 附加字段：只记录，不参与判定 */
    EXTRA("9", "附加字段");

    /** 槽位编码（落库值） */
    private final String code;

    /** 槽位中文名 */
    private final String label;

    /**
     * 按编码取枚举
     *
     * @param code 槽位编码
     * @return 对应枚举，未匹配返回 null
     */
    public static AiOutputSlotEnum of(String code) {
        for (AiOutputSlotEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 编码是否合法
     *
     * @param code 槽位编码
     * @return true 合法
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取中文名
     *
     * @param code 槽位编码
     * @return 中文名，未匹配返回编码本身
     */
    public static String labelOf(String code) {
        AiOutputSlotEnum item = of(code);
        return item == null ? code : item.getLabel();
    }

    /**
     * 是否是固定槽位（1~6 判据 / 记录槽位之一，同一配置至多一条）
     *
     * @param code 槽位编码
     * @return true 固定槽位
     */
    public static boolean isFixedSlot(String code) {
        return ALARM_TYPE.code.equals(code)
            || CONFIDENCE.code.equals(code)
            || HAS_ALARM.code.equals(code)
            || BOX.code.equals(code)
            || LONGITUDE.code.equals(code)
            || LATITUDE.code.equals(code);
    }
}
