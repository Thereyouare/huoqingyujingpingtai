package plus.ruoyi.business.algorithmgateway.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 调用失败原因分布视图对象
 * <p>
 * 供「算法调用记录」页面的失败原因分布图使用，ratio 为占失败总数的百分比。
 *
 */
@Data
public class AiFailReasonStatVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 失败原因编码（字典 ai_fail_reason）
     */
    private String failReason;

    /**
     * 失败原因中文名
     */
    private String failReasonName;

    /**
     * 该原因下的失败条数
     */
    private Long count;

    /**
     * 占失败总数的百分比（保留两位小数）
     */
    private Double ratio;
}
