package plus.ruoyi.business.algorithmgateway.domain.bo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 出参样例解析业务对象
 * <p>
 * 只做「粘贴一段 JSON，看它长什么树、每个节点是什么类型」，不发真实请求。
 */
@Data
public class AiSampleBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 所属算法配置ID（解析本身不需要，但保留给前端按配置校验）
     */
    private Long configId;

    /**
     * 出参样例 JSON
     */
    @NotNull(message = "出参样例不能为空")
    private String sampleJson;
}
