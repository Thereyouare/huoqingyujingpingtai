package plus.ruoyi.business.framestrategy.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 抽帧任务投递失败原因
 * <p>
 * 投递失败与执行失败必须分开统计：投递失败说明队列/配置有问题，
 * 执行失败说明取流/设备有问题，混在一起排障时会往错误方向查。
 *
 */
@Getter
@AllArgsConstructor
public enum FrameDeliverFailReasonEnum {

    /** 队列不可用（Kafka 未连通、发送异常） */
    QUEUE_UNAVAILABLE(1, "队列不可用", "QUEUE"),
    /** 消息体积超限（序列化后超过 max.request.size） */
    MESSAGE_TOO_LARGE(2, "消息体积超限", "TOO_LARGE");

    private final Integer code;
    private final String label;
    /** 汇总串短码，写进 fail_summary */
    private final String summaryKey;

    public static FrameDeliverFailReasonEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (FrameDeliverFailReasonEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    public static String labelOf(Integer code) {
        FrameDeliverFailReasonEnum item = of(code);
        return item == null ? "未知" : item.getLabel();
    }
}
