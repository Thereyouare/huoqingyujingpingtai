package plus.ruoyi.business.framestrategy.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 算法被引用情况（供算法网关判断「能不能停用/删除」）
 *
 */
@Data
public class AlgoReferenceVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 算法ID（b_ai_config.id）
     */
    private Long algoId;

    /**
     * 算法名称（后端按 ID 回填）
     */
    private String algoName;

    /**
     * 引用它的策略数
     */
    private Integer strategyCount;

    /**
     * 引用它的策略名称（最多返回 5 条，用于提示文案）
     */
    private List<String> strategyNames;
}
