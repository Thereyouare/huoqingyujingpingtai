package plus.ruoyi.business.workorder.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 规则匹配上下文
 * <p>
 * 把「一次识别结果 + 它落在哪台设备/哪个分组 + 时间」打包传给匹配器，
 * 避免匹配方法参数列表过长，也方便后续扩展而不改动方法签名。
 *
 */
@Data
public class RuleMatchContext implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 识别算法ID（b_ai_config.id）：规则按它精确匹配
     */
    private Long algoId;

    /**
     * 识别算法名称（展示用，只进日志与提示，不参与匹配）
     */
    private String algoName;

    /**
     * 识别结果编码
     */
    private String alarmType;

    /**
     * 识别结果中文名（算法侧可能为空，为空时由规则匹配结果补齐）
     */
    private String algoResultName;

    /**
     * 本次置信度（0-1）
     */
    private Double confidence;

    /**
     * 通道ID（即设备ID）
     */
    private Long channelId;

    /**
     * 设备ID
     */
    private Long deviceId;

    /**
     * 设备所属分组ID，为空表示设备未归属任何分组
     */
    private Long groupId;

    /**
     * 告警时间
     */
    private Long alarmTimeMillis;

    /**
     * 允许命中的规则ID白名单（为空表示不限制）
     * <p>
     * 来源是抽帧策略的「绑定告警规则」：策略没绑规则时这里为空列表，
     * 表示这条链路只做识别、不产生告警；为 null 时按老口径不限制（手工调试、接口直调）。
     */
    private List<Long> allowedRuleIds;

    /**
     * 便捷构造：只关心算法与结果时用。
     *
     * @param algoId    识别算法ID
     * @param alarmType 识别结果编码
     * @param confidence 置信度
     * @return 上下文对象
     */
    public static RuleMatchContext of(Long algoId, String alarmType, Double confidence) {
        RuleMatchContext context = new RuleMatchContext();
        context.setAlgoId(algoId);
        context.setAlarmType(alarmType);
        context.setConfidence(confidence);
        return context;
    }
}
