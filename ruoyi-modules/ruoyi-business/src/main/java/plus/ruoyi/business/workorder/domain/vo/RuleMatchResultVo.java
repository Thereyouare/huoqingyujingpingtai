package plus.ruoyi.business.workorder.domain.vo;

import lombok.Data;
import plus.ruoyi.business.workorder.domain.AlarmRule;

import java.io.Serial;
import java.io.Serializable;

/**
 * 规则匹配结果
 * <p>
 * 匹配结果有三种：命中且构成正式告警、命中但连续命中次数不足（抑制）、未命中任何规则。
 * 调用方据此决定是落正式告警、落抑制记录，还是直接丢弃。
 *
 */
@Data
public class RuleMatchResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 命中的规则，未命中时为空
     */
    private AlarmRule rule;

    /**
     * 规则等级（命中规则的等级）
     */
    private String level;

    /**
     * 已经累计的连续命中次数（含本次）
     */
    private Integer hitCount;

    /**
     * 规则要求的连续命中次数
     */
    private Integer requiredHits;

    /**
     * 是否构成正式告警：命中规则 + 置信度达标 + 连续命中次数达标
     */
    private boolean alarm;

    /**
     * 未构成正式告警但需要落库（仅计入连续命中）
     */
    private boolean suppressed;

    /**
     * 未命中原因，用于日志与排查；仅为后端日志用，不返回前端
     */
    private String reason;

    /**
     * 构造「未命中任何规则」的结果。
     *
     * @param reason 原因
     * @return 匹配结果
     */
    public static RuleMatchResultVo noRule(String reason) {
        RuleMatchResultVo result = new RuleMatchResultVo();
        result.setAlarm(false);
        result.setSuppressed(false);
        result.setReason(reason);
        return result;
    }
}
