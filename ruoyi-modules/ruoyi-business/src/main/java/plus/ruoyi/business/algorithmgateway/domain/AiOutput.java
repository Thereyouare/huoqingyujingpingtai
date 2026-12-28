package plus.ruoyi.business.algorithmgateway.domain;

import plus.ruoyi.common.tenant.core.TenantEntity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 算法输出字段读取规则对象 b_ai_output
 * <p>
 * 一行代表「从算法返回报文里的某个位置读一个值」：去哪读（field_path + alt_paths）、
 * 读出来怎么理解（value_type + value_map + text_extract）、落到哪个槽位（slot）。
 * <p>
 * 同一个返回报文可以由多个算法共用，但每个算法各自配自己的读取规则，
 * 所以这里不按「报文格式」建模板，直接挂在算法配置上。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_ai_output")
public class AiOutput extends TenantEntity {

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
     * 槽位（字典 ai_output_slot：1告警类型 2置信度 3是否告警 4检测框 5经度 6纬度 9附加字段；1~6 单例）
     */
    private String slot;

    /**
     * 中文名（附加字段必填，固定槽位可空）
     */
    private String fieldName;

    /**
     * 首选路径，如 data.result[0].score
     */
    private String fieldPath;

    /**
     * 候选路径，换行分隔
     * <p>
     * 不同版本的算法可能改字段名，按顺序依次尝试，命中第一个有值的即可。
     */
    private String altPaths;

    /**
     * 值类型（1字符 2布尔 3数字 4置信度 5数组或对象）
     */
    private String valueType;

    /**
     * 值映射JSON，如 {"1":"有火","0":"无火"}
     */
    private String valueMap;

    /**
     * 比较运算（1大于 2大于等于 3小于 4小于等于 5等于 6不等于 7正则）
     */
    private String compareOp;

    /**
     * 比较目标值
     */
    private String compareValue;

    /**
     * 文本提取（1直接取值 2从文本里抠JSON 3正则）
     * <p>
     * 大模型类算法会把结果包在一段自然语言里，需要先把 JSON 抠出来再取路径。
     */
    private String textExtract;

    /**
     * 正则表达式，第一个分组为结果
     */
    private String regexExpr;

    /**
     * 多值聚合（1第一个(默认) 2最大 3最小 4全部拼接 5逐条输出）
     */
    private String aggregate;

    /**
     * 取值内容（1字段值(默认) 2对象键名）：配合通配键 * 做「键即告警类型」的返回形态
     */
    private String valueFrom;

    /**
     * 全部取不到时的默认值
     */
    private String defaultValue;

    /**
     * 是否必填（0否 1是）
     */
    private String required;

    /**
     * 排序号
     */
    private Integer sortNo;

    /**
     * 是否删除
     */
    @TableLogic
    private String isDeleted;
}
