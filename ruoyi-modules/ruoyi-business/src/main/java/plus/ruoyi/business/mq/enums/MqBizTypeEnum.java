package plus.ruoyi.business.mq.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;

/**
 * 消息业务类型枚举（字典 mq_biz_type）。
 * <p>
 * 业务类型是「生产者」与「管道」之间的唯一约定：一个业务类型有且仅有一条启用管道，
 * 生产方只声明自己是什么业务，不需要知道 Topic、消费组等投递细节。
 *
 */
@Getter
@RequiredArgsConstructor
public enum MqBizTypeEnum {

    /** 抽帧任务：抓帧链路产生，由 node 侧消费 */
    FRAME_TASK("1", "抽帧任务"),

    /** 抽帧回写：数据采集面执行完任务后回报，信封只有 msgId/taskId/taskNo */
    FRAME_REPORT("5", "抽帧回写"),

    /**
     * 图片识别：曾经用于单独下发识别任务。
     * <p>
     * 抽帧与识别由采集面的同一个消费者在一次任务里完成，不单独下发识别任务；
     * 页面下拉不提供该选项，新增或修改管道时该值一律归一到 {@link #FRAME_TASK}。
     * 枚举值保留只为让库里 {@code b_mq_message.biz_type='2'} 的记录还能翻译成中文。
     */
    IMAGE_RECOGNIZE("2", "图片识别"),

    /**
     * 告警通知：告警产生后投递通知任务用的类型。
     * <p>
     * 通知现在由通知模块按渠道直达，不经消息中枢，因此该类型已不再产生新消息；
     * 保留枚举值只为让库里 {@code biz_type='3'} 的记录还能翻译成中文。
     */
    ALARM_NOTIFY("3", "告警通知"),

    /**
     * 外部推送：向第三方平台推送识别结果用的类型。
     * <p>
     * 当前不支持向外部平台推送，因此该类型已不再产生新消息；
     * 保留枚举值只为让库里 {@code biz_type='4'} 的记录还能翻译成中文。
     */
    EXTERNAL_PUSH("4", "外部推送");

    /**
     * 字典值（落库口径）
     */
    private final String code;

    /**
     * 字典标签（页面/日志展示口径）
     */
    private final String label;

    /**
     * 取整型字典值，供 Integer 字段使用。
     *
     * @return 整型字典值
     */
    public Integer intCode() {
        return Integer.valueOf(code);
    }

    /**
     * 按字典值解析枚举。
     *
     * @param code 字典值
     * @return 匹配的枚举，未匹配返回 null
     */
    public static MqBizTypeEnum of(String code) {
        for (MqBizTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 判断字典值是否合法。
     *
     * @param code 字典值
     * @return 合法返回 true
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 取字典标签，未匹配时原样返回字典值（避免日志里出现 null）。
     *
     * @param code 字典值
     * @return 中文标签
     */
    public static String labelOf(String code) {
        MqBizTypeEnum item = of(code);
        return item == null ? code : item.getLabel();
    }

    /**
     * 判断该业务类型是否仍然产生新消息。
     * <p>
     * 停用的取值只保留翻译能力：页面「新增/修改管道」不让用户选到它们，
     * 补投任务也不为它们重组报文。
     *
     * @return 仍在使用返回 true
     */
    public boolean isActive() {
        return this == FRAME_TASK || this == FRAME_REPORT;
    }

    /**
     * 取所有仍在使用的业务类型，供页面下拉与后端校验使用。
     *
     * @return 在用取值列表（顺序固定）
     */
    public static List<MqBizTypeEnum> actives() {
        return Arrays.stream(values()).filter(MqBizTypeEnum::isActive).toList();
    }
}
