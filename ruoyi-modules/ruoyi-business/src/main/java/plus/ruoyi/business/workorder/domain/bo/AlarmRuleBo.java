package plus.ruoyi.business.workorder.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;
import plus.ruoyi.business.workorder.domain.AlarmRule;
import plus.ruoyi.business.workorder.domain.vo.AlarmRuleVo;

/**
 * 告警规则业务对象 b_alarm_rule
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = AlarmRule.class, reverseConvertGenerate = false),
    @AutoMapper(target = AlarmRuleVo.class)
})
public class AlarmRuleBo extends BaseEntity {

    /**
     * 主键id
     */
    private Long id;

    /**
     * 规则名称
     */
    @NotBlank(message = "规则名称不能为空", groups = { AddGroup.class, EditGroup.class })
    @Size(max = 64, message = "规则名称长度不能超过64")
    private String ruleName;

    /**
     * 识别算法ID（b_ai_config.id）
     */
    @NotNull(message = "识别算法不能为空", groups = { AddGroup.class, EditGroup.class })
    private Long algoId;

    /**
     * 识别结果编码（该算法下的结果编码）
     */
    @NotBlank(message = "识别结果不能为空", groups = { AddGroup.class, EditGroup.class })
    @Size(max = 50, message = "识别结果编码长度不能超过50")
    private String alarmType;

    /**
     * 告警等级：1-一般 2-重要 3-紧急
     */
    @NotBlank(message = "告警等级不能为空", groups = { AddGroup.class, EditGroup.class })
    @Pattern(regexp = "^[123]$", message = "告警等级取值：1-一般 2-重要 3-紧急")
    private String level;

    /**
     * 告警去重时间窗口(分钟)，空=使用系统默认
     */
    @Min(value = 0, message = "去重时间窗口不能为负数", groups = { AddGroup.class, EditGroup.class })
    @Max(value = 1440, message = "去重时间窗口不能超过1440分钟", groups = { AddGroup.class, EditGroup.class })
    private Integer dedupWindowMinutes;

    /**
     * 最低AI置信度(0-1)，低于该值不适用本规则，空=不限制
     */
    @DecimalMin(value = "0", message = "最低置信度不能小于0", groups = { AddGroup.class, EditGroup.class })
    @DecimalMax(value = "1", message = "最低置信度不能大于1", groups = { AddGroup.class, EditGroup.class })
    private Double minConfidence;

    /**
     * 连续命中次数，达到该次数才构成正式告警
     */
    @NotNull(message = "连续命中次数不能为空", groups = { AddGroup.class, EditGroup.class })
    @Min(value = 1, message = "连续命中次数至少为1", groups = { AddGroup.class, EditGroup.class })
    @Max(value = 100, message = "连续命中次数不能超过100", groups = { AddGroup.class, EditGroup.class })
    private Integer consecutiveHits;

    /**
     * 判定窗口(分钟)，统计连续命中的时间范围
     */
    @NotNull(message = "判定窗口不能为空", groups = { AddGroup.class, EditGroup.class })
    @Min(value = 1, message = "判定窗口至少为1分钟", groups = { AddGroup.class, EditGroup.class })
    @Max(value = 1440, message = "判定窗口不能超过1440分钟", groups = { AddGroup.class, EditGroup.class })
    private Integer judgeWindowMinutes;

    /**
     * 触达方式：通知渠道ID列表（逗号分隔），空=只发站内消息
     */
    @Size(max = 512, message = "触达方式长度不能超过512")
    private String notifyChannelIds;

    /**
     * 状态(0停用 1启用)
     */
    private String status;

    /**
     * 备注
     */
    @Size(max = 255, message = "备注长度不能超过255")
    private String remark;
}
