package plus.ruoyi.business.workorder.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 告警规则对象 b_alarm_rule
 * <p>
 * 一条规则对应一个唯一的「识别算法 + 识别结果」组合，AI 调抽帧服务返回结果后，
 * 用这两个字段直接查出唯一规则，不需要再遍历规则比较等级。
 * 规则<b>不绑定设备分组</b>——分组与规则的组合在抽帧策略里做。
 * 唯一性由生成列 {@code algo_result_key} + 唯一索引 {@code uk_algo_result} 在库层兜底，
 * 应用层再做一次友好提示校验。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_alarm_rule")
public class AlarmRule extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 规则名称
     */
    private String ruleName;

    /**
     * 识别算法ID（b_ai_config.id）
     */
    private Long algoId;

    /**
     * 识别结果编码（该算法下的结果编码，如 fire / smoke），不是中文告警类型
     */
    private String alarmType;

    /**
     * 告警等级：1-一般 2-重要 3-紧急，见 AlarmLevelEnum
     */
    private String level;

    /**
     * 告警去重时间窗口(分钟)，NULL=使用系统默认
     */
    private Integer dedupWindowMinutes;

    /**
     * 最低AI置信度(0-1)，低于该值不适用本规则，NULL=不限制
     */
    private Double minConfidence;

    /**
     * 连续命中次数：同一规则在判定窗口内累计命中达到该次数才构成正式告警，
     * 未达标的中间命中落库但不构成告警（标记 suppressed=1）
     */
    private Integer consecutiveHits;

    /**
     * 判定窗口(分钟)：统计连续命中的时间范围
     */
    private Integer judgeWindowMinutes;

    /**
     * 命中后走哪些触达方式，存通知渠道ID列表（逗号分隔）
     */
    private String notifyChannelIds;

    /**
     * 状态(0停用 1启用)，见 EnableStatusEnum
     */
    private String status;

    /**
     * 备注
     */
    private String remark;

    /**
     * 是否删除(0正常 1已删除)
     */
    @TableLogic
    private String isDeleted;
}
