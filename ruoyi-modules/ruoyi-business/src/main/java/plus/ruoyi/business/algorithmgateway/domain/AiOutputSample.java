package plus.ruoyi.business.algorithmgateway.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.util.Date;

/**
 * 算法出参样例对象 b_ai_output_sample
 * <p>
 * 一个算法配置只保留一行样例：出参页签下次打开时直接还原树，不必重新粘贴。
 * config_id 有唯一约束，保存时按 config_id upsert。
 * sample_json 是派生树的原材料，不参与算法执行。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_ai_output_sample")
public class AiOutputSample extends TenantEntity {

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
     * 响应 JSON 原文
     */
    private String sampleJson;

    /**
     * 样例来源（1手工粘贴 2调试响应自动回填）
     */
    private String sampleSource;

    /**
     * 样例更新时间
     */
    private Date sampleTime;

    /**
     * 备注
     */
    private String remark;

    /**
     * 是否删除
     */
    @TableLogic
    private String isDeleted;
}
