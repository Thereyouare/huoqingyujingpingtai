package plus.ruoyi.business.algorithmgateway.domain;

import plus.ruoyi.common.tenant.core.TenantEntity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 算法结果对象 b_ai_result
 * <p>
 * 一行代表「某个算法可能返回的一个结果编码」，例如「烟火识别-v2 → fire → 有火」。
 * 本表只描述结果类型，不决定告警等级；等级与结果编码的对应关系在告警规则里配。
 * <p>
 * 关联字段存的是「算法ID」（b_ai_config.id）而不是算法名称：
 * 告警规则按「算法ID + 结果编码」唯一匹配（b_alarm_rule.algo_id + alarm_type），
 * 按ID关联才能与规则保持同一口径，算法改名不影响既有关联。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_ai_result")
public class AiResult extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 所属算法ID（对应 b_ai_config.id）
     */
    private Long algoId;

    /**
     * 结果编码（算法实际返回码，如 fire / smoke / none），同一算法下唯一
     */
    private String resultCode;

    /**
     * 结果名称（如 有火 / 有烟 / 无火）
     */
    private String resultName;

    /**
     * 含义说明
     */
    private String meaning;

    /**
     * 结果类型（字典 algo_result_type：1火情类 2烟雾类 3非火情类 4其他）
     */
    private String resultType;

    /**
     * 状态（0停用 1启用），停用后不再进入规则下拉，已关联的规则保留（不断链）
     */
    private String status;

    /**
     * 是否删除
     */
    @TableLogic
    private String isDeleted;
}
