package plus.ruoyi.business.algorithmgateway.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 出参样例解析节点视图对象
 * <p>
 * 与参数树的节点不是一回事：这里只描述「样例 JSON 长什么结构」，
 * 不涉及取值来源、写入位置等配置项。
 */
@Data
public class SampleTreeNodeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 完整路径（数组下标用方括号，如 data.items[0].score）
     */
    private String path;

    /**
     * 本段键名（数组元素为 0 起下标）
     */
    private String keySegment;

    /**
     * 父路径，顶层为 null
     */
    private String parentPath;

    /**
     * 节点类型（1字符 2数字 3布尔 4对象 5数组）
     */
    private String nodeType;

    /**
     * 层级，顶层为 1
     */
    private Integer depth;
}
