package plus.ruoyi.business.algorithmgateway.domain.bo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 算法输入参数树保存业务对象
 * <p>
 * 前端提交的是「整棵树」：本次提交的节点之外，该 configId+paramType 下的旧行会被物理清空。
 * 新增节点还没有数据库主键，前端会发一个自己生成的临时 id（负数或任意 BIGINT），
 * parentId 可以指向临时 id 或已存在 id；后端按提交顺序重新分配雪花 id 并重写 parent_id。
 */
@Data
public class AiParamTreeBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 所属算法配置ID
     */
    @NotNull(message = "所属算法配置不能为空")
    private Long configId;

    /**
     * 写入位置（1 body / 2 header / 3 query / 4 path / 5 form / 6 multipart / 7 cookie）
     * <p>
     * 一棵树只属于一个位置；节点上的 paramType 会被这个值统一覆盖，避免前端漏传导致半棵树落错位置。
     */
    private String paramType;

    /**
     * 平铺节点列表（顺序即同层 sort_no 的写入次序）
     */
    @Valid
    private List<AiParamBo> nodes = new ArrayList<>();
}
