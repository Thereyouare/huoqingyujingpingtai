package plus.ruoyi.business.fire.frame.domain;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 拉流抽帧请求
 *
 * @author fire
 */
@Data
public class FrameGrabRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 设备编号
     */
    private String deviceCode;

    /**
    * 流地址（支持 RTSP / RTMP / MP4 文件）
     */
    private String rtspUrl;

    /**
     * 抽帧次数（0 表示持续抽帧直到流结束）
     */
    private int grabCount = 1;

    /**
     * 抽帧间隔（秒），为空则使用默认配置
     */
    private Integer intervalSeconds;

    /**
    * 流类型：rtsp / rtmp / mp4 / flv（为空时按 rtsp 处理）
     */
    private String streamType;
}
