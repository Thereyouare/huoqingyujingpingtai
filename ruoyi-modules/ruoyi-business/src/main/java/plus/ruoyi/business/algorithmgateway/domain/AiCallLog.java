package plus.ruoyi.business.algorithmgateway.domain;

import plus.ruoyi.common.tenant.core.TenantEntity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * AI调用日志对象 b_ai_call_log
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_ai_call_log")
public class AiCallLog extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 调用编号（AI + yyyyMMdd + 4位序号，唯一）
     */
    private String callNo;

    /**
     * 通道ID（实际存设备主键 b_device_info.id）
     */
    private Long channelId;

    /**
     * 通道名称（历史命名，实际存设备名称）
     */
    private String channelName;

    /**
     * 设备编号：设备编码 b_device_info.device_id
     * <p>
     * 不是通道编号。入参 channelCode 承载的就是设备编码（历史命名遗留），
     * 设备列记的是设备编码：同一设备换过通道后，这里不应跟着变。
     */
    private String deviceCode;

    /**
     * 抽帧任务号（b_frame_task.task_no）
     * <p>
     * 控制面按任务号回查该任务下全部算法调用记录；接口服务层调用（无抽帧任务）时为空。
     */
    private String taskNo;

    /**
     * AI平台任务ID（traceId）
     */
    private String taskId;

    /**
     * 帧编号（来自抽帧任务，便于按帧回溯原图）
     */
    private String frameNo;

    /**
     * 抽帧记录ID（b_frame_grab_record.id）
     * <p>
     * 指向本次识别用的那张图；帧图片回溯直接按它关联，避免仅凭 frameNo 错跨任务。
     */
    private Long grabRecordId;

    /**
     * 算法名称（本次实际调用的算法）
     */
    private String algoName;

    /**
     * 算法版本
     */
    private String algoVersion;

    /**
     * 请求数据JSON（BASE64图片截断存储）
     */
    private String requestData;

    /**
     * 响应数据原文
     */
    private String responseData;

    /**
     * HTTP状态码
     */
    private Integer httpStatus;

    /**
     * 是否告警(0-否 1-是)
     */
    private String hasAlarm;

    /**
     * 告警类型(fire-火焰 smoke-烟雾 light-光)
     */
    private String alarmType;

    /**
     * 置信度(0-1，仅记录)
     */
    private Double confidence;

    /**
     * 目标框坐标列表JSON
     */
    private String bbox;

    /**
     * 是否成功(0-失败 1-成功)
     */
    private String success;

    /**
     * 耗时（毫秒）
     */
    private Integer costTime;

    /**
     * 重试次数
     */
    private Integer retryCount;

    /**
     * AI平台编码（按平台分布统计）
     */
    private String aiPlatform;

    /**
     * 错误信息（自由文本，保留平台原始报错，便于排查）
     */
    private String errorMsg;

    /**
     * 失败原因（字典 ai_fail_reason：1超时 2服务不可达 3返回格式异常 4其他异常）
     * <p>
     * 与 errorMsg 并存：failReason 是收敛后的统计口径，errorMsg 是原始报错。
     */
    private String failReason;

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
