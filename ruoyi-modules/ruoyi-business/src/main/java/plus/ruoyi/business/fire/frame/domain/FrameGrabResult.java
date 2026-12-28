package plus.ruoyi.business.fire.frame.domain;

import lombok.Data;

import plus.ruoyi.business.algorithmgateway.domain.vo.AiRecognizeVo;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 拉流抽帧结果
 * <p>
 * 阶段耗时按「谁做的谁填」原则：取流环节拿不到解码/编码耗时就填 null，
 * <b>不要填 0</b>——0 会把平均值拉低，统计页看不出真问题。
 *
 * @author fire
 */
@Data
public class FrameGrabResult implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 设备编号
     */
    private String deviceCode;

    /**
     * 抽帧时间
     */
    private LocalDateTime grabTime;

    /**
     * 图片 BASE64 编码
     */
    private String imageBase64;

    /**
     * 图片对象存储 key（配置了对象存储时才有值）
     */
    private String imageUrl;

    /**
     * 图片宽度(像素)
     */
    private Integer imageWidth;

    /**
     * 图片高度(像素)
     */
    private Integer imageHeight;

    /**
     * 抽帧是否成功
     */
    private boolean success;

    /**
     * 失败原因
     */
    private String errorMessage;

    /**
     * 当前抽帧的视频流地址
     */
    private String streamUrl;

    /**
     * HTTP-FLV 视频流地址（用于前端实时播放）
     */
    private String flvUrl;

    /**
     * 抽帧任务号（执行器回填）
     */
    private String taskNo;

    /**
     * 抽帧序号
     */
    private Integer frameNo;

    /**
     * 取流阶段耗时(毫秒)
     */
    private Integer stageGrabMs;

    /**
     * 解码阶段耗时(毫秒)
     */
    private Integer stageDecodeMs;

    /**
     * 编码阶段耗时(毫秒)
     */
    private Integer stageEncodeMs;

    /**
     * 推送阶段耗时(毫秒)
     */
    private Integer stagePushMs;

    /**
     * 是否复用图：1复用 0本次取流
     */
    private Integer reuseHit;

    /**
     * 复用的源记录ID
     */
    private Long reuseOfRecordId;

    /**
     * AI 识别结果（抽帧成功并调用 AI 识别后填充）
     */
    private AiRecognizeVo recognizeResult;

    /**
     * 抽帧记录ID（保存数据库后回填，用于前端自动触发AI识别）
     */
    private Long recordId;

    /**
     * 多帧抽帧时所有记录ID列表（用于前端逐帧触发AI识别）
     */
    private List<Long> recordIds;
}
