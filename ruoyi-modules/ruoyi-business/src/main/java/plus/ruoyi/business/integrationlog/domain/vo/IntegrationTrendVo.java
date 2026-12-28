package plus.ruoyi.business.integrationlog.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 接口状态监控-近N天按天趋势视图
 *
 * @author fire
 */
@Data
public class IntegrationTrendVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 时间段（yyyy-MM-dd） */
    private String period;

    /** 日志类型 */
    private String logType;

    /** 调用次数 */
    private Long total;

    /** 成功次数 */
    private Long successCount;
}
