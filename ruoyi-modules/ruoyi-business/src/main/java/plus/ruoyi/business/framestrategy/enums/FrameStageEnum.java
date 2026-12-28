package plus.ruoyi.business.framestrategy.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 抽帧阶段（对应字典 frame_stage）
 * <p>
 * 四个阶段各有一列耗时（毫秒）。{@code columnOf} 把阶段映射到列名，
 * 避免在统计 SQL 里手写三处列名——列名写错会静默返回 0，比编译错误更难查。
 *
 */
@Getter
@AllArgsConstructor
public enum FrameStageEnum {

    /** 取流：建立连接并读出一帧 */
    GRAB(1, "取流", "stage_grab_ms"),
    /** 解码 */
    DECODE(2, "解码", "stage_decode_ms"),
    /** 编码（缩放/压缩） */
    ENCODE(3, "编码", "stage_encode_ms"),
    /** 推送（写存储/发队列） */
    PUSH(4, "推送", "stage_push_ms");

    private final Integer code;
    private final String label;
    /** b_frame_grab_record 里对应的耗时列名 */
    private final String column;

    public static FrameStageEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (FrameStageEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    public static String labelOf(Integer code) {
        FrameStageEnum item = of(code);
        return item == null ? "未知" : item.getLabel();
    }
}
