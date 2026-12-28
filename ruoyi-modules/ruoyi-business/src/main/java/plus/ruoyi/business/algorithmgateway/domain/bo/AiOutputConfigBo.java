package plus.ruoyi.business.algorithmgateway.domain.bo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 算法出参配置保存业务对象
 * <p>
 * 出参规则整批替换，同时保存一份出参样例（用于解析页回显）。
 */
@Data
public class AiOutputConfigBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 所属算法配置ID
     */
    @NotNull(message = "所属算法配置不能为空")
    private Long configId;

    /**
     * 出参样例 JSON（必须合法 JSON 才保存）
     */
    private String sampleJson;

    /**
     * 样例来源（1手工粘贴 2调试回填）
     */
    private String sampleSource;

    /**
     * 输出规则列表（整批替换）
     */
    @Valid
    private List<AiOutputBo> rules = new ArrayList<>();
}
