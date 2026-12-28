package plus.ruoyi.business.framestrategy.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 通道健康度（对应字典 frame_health_status）
 * <p>
 * 判定阈值是常量而不是策略字段：健康度是「看」的结果，不是「配」的参数，
 * 配成策略字段会让同一条策略下不同设备的口径不一致。
 *
 */
@Getter
@AllArgsConstructor
public enum FrameChannelHealthEnum {

    /** 正常 */
    NORMAL(1, "正常"),
    /** 亚健康：成功率低于 90%，或平均取流耗时超过全平台均值 3 倍 */
    SUB_HEALTHY(2, "亚健康"),
    /** 异常：异常暂停，或窗口内成功率为 0 */
    ABNORMAL(3, "异常");

    private final Integer code;
    private final String label;

    public static FrameChannelHealthEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (FrameChannelHealthEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    public static String labelOf(Integer code) {
        FrameChannelHealthEnum item = of(code);
        return item == null ? "未知" : item.getLabel();
    }
}
