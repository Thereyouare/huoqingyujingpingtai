package plus.ruoyi.business.workorder.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import lombok.Data;
import plus.ruoyi.business.workorder.domain.AlarmRule;
import plus.ruoyi.business.workorder.domain.bo.AlarmRuleBo;
import plus.ruoyi.common.excel.annotation.ExcelDictFormat;
import plus.ruoyi.common.excel.convert.ExcelDictConvert;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 告警规则视图对象 b_alarm_rule
 *
 */
@Data
@ExcelIgnoreUnannotated
@AutoMappers({
    @AutoMapper(target = AlarmRule.class),
    @AutoMapper(target = AlarmRuleBo.class)
})
public class AlarmRuleVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ExcelProperty(value = "主键id")
    private Long id;

    /**
     * 规则名称
     */
    @ExcelProperty(value = "规则名称")
    private String ruleName;

    /**
     * 识别算法ID（b_ai_config.id）
     */
    @ExcelProperty(value = "识别算法ID")
    private Long algoId;

    /**
     * 识别算法名称（后端按 ID 回填，列表展示用）
     */
    @ExcelProperty(value = "识别算法")
    private String algoName;

    /**
     * 识别结果编码
     */
    @ExcelProperty(value = "识别结果编码")
    private String alarmType;

    /**
     * 识别结果中文名，列表页与导出都展示该字段，避免让用户看到 fire/smoke 这类编码
     */
    @ExcelProperty(value = "识别结果")
    private String alarmTypeName;

    /**
     * 告警等级：1-一般 2-重要 3-紧急
     */
    @ExcelProperty(value = "告警等级", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "workorder_alarm_level")
    private String level;

    /**
     * 告警去重时间窗口(分钟)，NULL=使用系统默认
     */
    @ExcelProperty(value = "去重时间窗口(分钟)")
    private Integer dedupWindowMinutes;

    /**
     * 最低AI置信度(0-1)，低于该值不适用本规则，NULL=不限制
     */
    @ExcelProperty(value = "最低AI置信度")
    private Double minConfidence;

    /**
     * 连续命中次数
     */
    @ExcelProperty(value = "连续命中次数")
    private Integer consecutiveHits;

    /**
     * 判定窗口(分钟)
     */
    @ExcelProperty(value = "判定窗口(分钟)")
    private Integer judgeWindowMinutes;

    /**
     * 触达方式：通知渠道ID列表（逗号分隔）
     */
    @ExcelProperty(value = "触达方式")
    private String notifyChannelIds;

    /**
     * 触达方式中文名（渠道名称逗号拼接），列表页展示用
     */
    @ExcelProperty(value = "触达方式名称")
    private String notifyChannelNames;

    /**
     * 状态(0停用 1启用)
     */
    @ExcelProperty(value = "状态", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "sys_enable_status")
    private String status;

    /**
     * 备注
     */
    @ExcelProperty(value = "备注")
    private String remark;

    /**
     * 创建时间
     */
    @ExcelProperty(value = "创建时间")
    private Date createTime;

    /**
     * 更新时间
     */
    @ExcelProperty(value = "更新时间")
    private Date updateTime;
}
