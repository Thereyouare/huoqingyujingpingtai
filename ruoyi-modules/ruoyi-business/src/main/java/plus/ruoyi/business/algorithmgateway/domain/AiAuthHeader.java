package plus.ruoyi.business.algorithmgateway.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 算法鉴权请求头清单子表对象 b_ai_auth_header
 * <p>
 * 每行一条「变量行」（send = 0，只参与计算、不进 HTTP 请求）或「请求头行」（send = 1）。
 * 变量行恒排在请求头行之前求值，后面的行可以引用它；name 与请求头共用命名空间，同一配置内唯一。
 * 行的值是扁平段列表（无嵌套容器）：段按行内 sep 拼成一个字符串，段类型 2 的引用项按段内 refSep 拼接，
 * 任意段可勾选加密（先求摘要、按输出编码输出再参与拼接，HMAC 系密钥来源可选密钥字段或引用前面的行）。
 * 段列表以 JSON 存 segments 列，结构与前端 AiHeaderSegment 逐字段一致（见 1207 需求开发 36.1 / 8.3）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_ai_auth_header")
public class AiAuthHeader extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 所属算法配置ID
     */
    private Long configId;

    /**
     * 行序号：按配置顺序，变量行在前（保存时由后端按提交次序写入）
     */
    private Integer orderNo;

    /**
     * 名称：请求头名或变量名（与请求头共用命名空间，同一配置内唯一）
     */
    private String name;

    /**
     * 是否启用（1是 0否）：停用行不可被其它行引用
     */
    private String enabled;

    /**
     * 是否作为请求头发送（1是 0否）：0 为变量行，仅参与计算、不进 HTTP 请求
     */
    private String send;

    /**
     * 段间分隔符（≤16字符）：各段按它拼成该行的最终值，默认 &
     */
    private String sep;

    /**
     * 段列表 JSON 数组（扁平段模型，无嵌套容器）
     */
    private String segments;

    /**
     * 备注：仅展示与排障，不参与求值
     */
    private String remark;

    /**
     * 是否删除
     */
    @TableLogic
    private String isDeleted;
}
