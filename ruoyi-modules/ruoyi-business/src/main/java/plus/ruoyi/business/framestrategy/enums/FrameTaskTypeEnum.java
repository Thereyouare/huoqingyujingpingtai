package plus.ruoyi.business.framestrategy.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 抽帧任务类型（对应字典 frame_task_type）
 *
 */
@Getter
@AllArgsConstructor
public enum FrameTaskTypeEnum {

    /** 取流抽帧：真正拉流取图 */
    GRAB(1, "取流抽帧"),
    /** 复用取图：复用库内已抓过的图，不拉流（1222：由策略「是否复用」开关决定） */
    REUSE(2, "复用取图");

    private final Integer code;
    private final String label;

    public static FrameTaskTypeEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (FrameTaskTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    public static String labelOf(Integer code) {
        FrameTaskTypeEnum item = of(code);
        return item == null ? "未知" : item.getLabel();
    }
}
