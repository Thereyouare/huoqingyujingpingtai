package plus.ruoyi.business.algorithmgateway.domain.vo;

import plus.ruoyi.business.algorithmgateway.domain.AiCallLog;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiCallLogBo;
import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import plus.ruoyi.common.excel.annotation.ExcelDictFormat;
import plus.ruoyi.common.excel.convert.ExcelDictConvert;
import io.github.linpeilie.annotations.AutoMappers;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * AI调用日志视图对象 b_ai_call_log
 * <p>
 * 「设备编号」= 设备编码（b_device_info.device_id），不是通道编号。
 *
 */
@Data
@ExcelIgnoreUnannotated
@AutoMappers({
    @AutoMapper(target = AiCallLog.class),
    @AutoMapper(target = AiCallLogBo.class)
})
public class AiCallLogVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ExcelProperty(value = "主键id")
    private Long id;

    /**
     * 调用编号
     */
    @ExcelProperty(value = "调用编号")
    private String callNo;

    /**
     * 设备编号（设备编码）
     */
    @ExcelProperty(value = "设备编号")
    private String deviceCode;

    /**
     * 抽帧任务号（b_frame_task.task_no）
     */
    @ExcelProperty(value = "抽帧任务号")
    private String taskNo;

    /**
     * 抽帧记录ID（b_frame_grab_record.id）
     */
    private Long grabRecordId;

    /**
     * 设备名称（页面冗余展示用，取自 channel_name）
     */
    private String deviceName;

    /**
     * 帧编号
     */
    @ExcelProperty(value = "帧编号")
    private String frameNo;

    /**
     * 通道ID（=设备主键）
     */
    @ExcelProperty(value = "设备主键id")
    private Long channelId;

    /**
     * 通道名称（历史命名，实际为设备名称）
     */
    private String channelName;

    /**
     * 算法名称
     */
    @ExcelProperty(value = "算法名称")
    private String algoName;

    /**
     * 算法版本
     */
    @ExcelProperty(value = "算法版本")
    private String algoVersion;

    /**
     * AI平台编码（字典 fire_ai_platform）
     */
    @ExcelProperty(value = "AI平台", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "fire_ai_platform")
    private String aiPlatform;

    /**
     * AI平台任务ID（traceId）
     */
    @ExcelProperty(value = "任务ID")
    private String taskId;

    /**
     * 请求数据JSON（整图 BASE64 或摘要，由配置 algorithmgateway.ai.calllog.save-image 决定）
     */
    private String requestData;

    /**
     * 响应数据原文
     */
    private String responseData;

    /**
     * HTTP状态码
     */
    @ExcelProperty(value = "HTTP状态码")
    private Integer httpStatus;

    /**
     * 是否告警(0-否 1-是)
     */
    @ExcelProperty(value = "是否告警(0-否 1-是)")
    private String hasAlarm;

    /**
     * 告警类型（识别结果编码）
     */
    @ExcelProperty(value = "识别结果")
    private String alarmType;

    /**
     * 置信度
     */
    @ExcelProperty(value = "置信度")
    private Double confidence;

    /**
     * 目标框坐标列表JSON
     */
    private String bbox;

    /**
     * 是否成功(0-失败 1-成功)
     */
    @ExcelProperty(value = "是否成功(0-失败 1-成功)")
    private String success;

    /**
     * 失败原因编码（字典 ai_fail_reason）
     */
    @ExcelProperty(value = "失败原因", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "ai_fail_reason")
    private String failReason;

    /**
     * 失败原因中文名（列表直接展示，不依赖前端字典加载顺序）
     */
    private String failReasonName;

    /**
     * 错误信息（平台原始报错）
     */
    @ExcelProperty(value = "错误信息")
    private String errorMsg;

    /**
     * 耗时(毫秒)
     */
    @ExcelProperty(value = "耗时(毫秒)")
    private Integer costTime;

    /**
     * 重试次数
     */
    @ExcelProperty(value = "重试次数")
    private Integer retryCount;

    /**
     * 调用时间
     */
    @ExcelProperty(value = "调用时间")
    private Date createTime;

    /**
     * 识别图片BASE64（按 grab_record_id 回溯帧记录；未关联或未保存原图时为空）
     */
    private String imageBase64;
}
