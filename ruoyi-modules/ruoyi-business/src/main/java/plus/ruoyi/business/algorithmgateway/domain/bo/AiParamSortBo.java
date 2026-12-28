package plus.ruoyi.business.algorithmgateway.domain.bo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 参数排序请求
 * <p>
 * 只传顺序不传其它字段：排序动作不该顺带改参数内容，否则一次误拖会改掉配置。
 */
@Data
public class AiParamSortBo {

    /** 算法主键 */
    @NotNull(message = "算法ID不能为空")
    private Long configId;

    /** 按新顺序排列的参数主键 */
    @NotNull(message = "请提供参数顺序")
    private List<Long> ids;
}
