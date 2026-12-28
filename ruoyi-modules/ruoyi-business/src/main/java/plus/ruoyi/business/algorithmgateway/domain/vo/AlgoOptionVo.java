package plus.ruoyi.business.algorithmgateway.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 下拉选项视图对象（label / value 两段式）
 * <p>
 * 供「通道抽帧策略」「告警规则配置」选择算法时使用：
 * value 存的是算法ID（b_ai_config.id 或算法资产ID，业务匹配键），label 是给人看的展示文案。
 *
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AlgoOptionVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 展示文案
     */
    private String label;

    /**
     * 取值（算法ID 或 算法资产ID）
     */
    private Long value;
}
