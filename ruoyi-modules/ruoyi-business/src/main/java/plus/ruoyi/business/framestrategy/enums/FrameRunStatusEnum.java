package plus.ruoyi.business.framestrategy.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 设备抽帧运行状态（对应字典 frame_run_status）
 * <p>
 * 运行状态原来挂在通道策略行上，策略改成「一策略覆盖多分组」后，
 * 运行状态与策略不再一一对应，因此单独落到 {@code b_frame_channel_state} 表按设备一行。
 *
 */
@Getter
@AllArgsConstructor
public enum FrameRunStatusEnum {

    /** 正常：参与调度 */
    NORMAL(1, "正常"),
    /** 手动停用：运维主动停，调度跳过 */
    MANUAL_STOP(2, "手动停用"),
    /** 异常暂停：连续失败达到阈值由系统置位，需要人工恢复 */
    ABNORMAL_PAUSE(3, "异常暂停");

    private final Integer code;
    private final String label;

    public static FrameRunStatusEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (FrameRunStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 是否可参与调度：手动停用与异常暂停都不参与，且优先于策略判定
     */
    public static boolean isRunnable(Integer code) {
        return NORMAL.code.equals(code);
    }

    public static String labelOf(Integer code) {
        FrameRunStatusEnum item = of(code);
        return item == null ? "未知" : item.getLabel();
    }
}
