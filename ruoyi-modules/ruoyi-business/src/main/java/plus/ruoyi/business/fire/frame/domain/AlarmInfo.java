package plus.ruoyi.business.fire.frame.domain;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 告警信息
 *
 * @author fire
 */
@Data
public class AlarmInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 设备编号
     */
    private String deviceCode;

    /**
     * 告警类型（fire / smoke）
     */
    private String alarmType;

    /**
     * 置信度
     */
    private double confidence;

    /**
     * 告警图片 BASE64 编码
     */
    private String imageBase64;

    /**
     * 告警时间
     */
    private LocalDateTime alarmTime;

    /**
     * RTSP 流地址
     */
    private String rtspUrl;
}
