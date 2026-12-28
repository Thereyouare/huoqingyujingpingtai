package plus.ruoyi.business.algorithmgateway.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 图片识别结果视图对象（API-M03-01 响应，标准化后的统一格式）
 * <p>
 * BR-M03-16/17：不同 AI 平台返回格式统一转换为该结构；
 * 标准化失败时 hasAlarm=false 并通过 errorMsg 说明。
 *
 */
@Data
public class AiRecognizeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 通道ID */
    private Long channelId;

    /** 抽帧时间戳 */
    private String timestamp;

    /** 识别时间 */
    private String recognizeTime;

    /** 是否发现告警（BR-M03-13：缺失时默认 false） */
    private Boolean hasAlarm;

    /** 告警类型：fire/smoke/light */
    private String alarmType;

    /** 置信度（0-1，仅记录，阈值判断由 M04 负责） */
    private Double confidence;

    /** 目标框列表（标准化坐标） */
    private List<Bbox> bboxList;

    /** AI平台任务ID */
    private String taskId;

    /** 调用是否成功 */
    private Boolean success;

    /** 失败时的错误信息 */
    private String errorMsg;

    /** 本次调用对接的AI平台接口地址（供对接日志记录） */
    private String apiUrl;

    /**
     * 原始响应全文（BR-M03-15：便于审计）
     */
    private String rawResponse;

    /**
     * 标准化目标框
     */
    @Data
    public static class Bbox implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /** 目标框左上角X坐标 */
        private Integer x;

        /** 目标框左上角Y坐标 */
        private Integer y;

        /** 目标框宽度 */
        private Integer width;

        /** 目标框高度 */
        private Integer height;

        /** 目标类别标签（fire/smoke） */
        private String label;

        /** 目标框置信度 */
        private Double confidence;
    }
}
