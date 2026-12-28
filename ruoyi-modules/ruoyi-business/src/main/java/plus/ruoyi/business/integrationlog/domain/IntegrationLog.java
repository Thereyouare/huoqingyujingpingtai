package plus.ruoyi.business.integrationlog.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.util.Date;

/**
 * 对接日志对象 b_integration_log
 * <p>
 * 统一记录平台与外部接口的调用（视频拉流/AI识别/告警推送/通知发送等），
 * 由 {@link plus.ruoyi.business.integrationlog.util.IntegrationLogHelper} 在各调用点埋点写入。
 *
 * @author fire
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_integration_log")
public class IntegrationLog extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @TableId(value = "id")
    private Long id;

    /** 日志类型(video_sync视频平台同步 video_stream视频拉流 ai_recognize AI识别 alarm_push告警推送 notify_send通知发送) */
    private String logType;

    /** 接口名称 */
    private String apiName;

    /** 接口地址(完整请求URL) */
    private String apiUrl;

    /** 请求方向(outbound调用方出站 inbound被调用方入站) */
    private String direction;

    /** 请求参数摘要(脱敏截断) */
    private String reqSummary;

    /** 响应状态码(HTTP状态码或业务码) */
    private String respCode;

    /** 返回参数摘要(响应体截断) */
    private String respSummary;

    /** 响应耗时(毫秒) */
    private Integer costMs;

    /** 成功失败标识(0失败 1成功) */
    private String success;

    /** 失败原因 */
    private String failReason;

    /** 业务关联键(设备编号/告警编号/通道编码等) */
    private String bizKey;

    /** 调用时间 */
    private Date callTime;

    /** 是否删除(0正常 1已删除) */
    @TableLogic
    private String isDeleted;
}
