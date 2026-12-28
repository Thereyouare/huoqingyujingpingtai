package plus.ruoyi.business.integrationlog.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import plus.ruoyi.business.integrationlog.domain.IntegrationLog;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 对接日志视图对象 b_integration_log
 *
 * @author fire
 */
@Data
@AutoMapper(target = IntegrationLog.class)
public class IntegrationLogVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    private Long id;

    /** 日志类型 */
    private String logType;

    /** 接口名称 */
    private String apiName;

    /** 接口地址(完整请求URL) */
    private String apiUrl;

    /** 请求方向(outbound调用方出站 inbound被调用方入站) */
    private String direction;

    /** 请求参数摘要 */
    private String reqSummary;

    /** 响应状态码 */
    private String respCode;

    /** 返回参数摘要(响应体截断) */
    private String respSummary;

    /** 响应耗时(毫秒) */
    private Integer costMs;

    /** 成功失败标识(0失败 1成功) */
    private String success;

    /** 失败原因 */
    private String failReason;

    /** 业务关联键 */
    private String bizKey;

    /** 调用时间 */
    private Date callTime;

    /** 创建时间 */
    private Date createTime;
}
