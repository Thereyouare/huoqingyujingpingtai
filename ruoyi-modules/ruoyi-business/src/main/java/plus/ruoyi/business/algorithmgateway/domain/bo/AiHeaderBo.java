package plus.ruoyi.business.algorithmgateway.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 一行配置（入参）：作为请求头发送，或只参与计算（变量行）
 * <p>
 * 与前端 AiHeaderBo 逐字段对齐；行的值由段列表按行内 sep 拼成一个字符串（扁平段模型，无嵌套容器）。
 * segments 允许为空：新增行可以先只填名称，值留待稍后配置（表格显示「未配置」，不阻断保存）。
 */
@Data
public class AiHeaderBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 行主键（前端草稿态的临时 id，落库时由后端重分配）
     */
    private Long id;

    /**
     * 头名称 / 变量名（与请求头共用命名空间，同一配置内唯一）
     */
    private String name;

    /**
     * 是否启用：默认 true；停用行不可被其它行引用
     */
    private Boolean enabled;

    /**
     * 用途：true（默认）作为请求头发送；false 只参与计算、不进 HTTP 请求（变量行）；
     * 变量行恒排在请求头行之前求值，后面的行可以引用它
     */
    private Boolean send;

    /**
     * 段间分隔符：各段的值按它拼成一行的最终值，空 = 直接相连（长度 ≤ 16）
     */
    private String sep;

    /**
     * 段列表：一行的值由这些段按顺序拼出；允许为空（值未配置放行）
     */
    private List<AiHeaderSegment> segments;

    /**
     * 备注
     */
    private String remark;
}
