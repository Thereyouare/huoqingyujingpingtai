package plus.ruoyi.business.fire.frame.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 拉流抽帧配置
 *
 * @author fire
 */
@Data
@Component
@ConfigurationProperties(prefix = "frame")
public class FrameProperties {

    /**
     * AI 识别接口配置
     */
    private Ai ai = new Ai();

    /**
     * 抽帧配置
     */
    private Grab grab = new Grab();

    /**
     * 告警配置
     */
    private Alarm alarm = new Alarm();

    /**
     * 拉流配置
     */
    private Stream stream = new Stream();

    @Data
    public static class Ai {
        /**
         * AI 识别接口地址（完整 URL）
         */
        private String url = "http://127.0.0.1:8080/ai/detect";

        /**
         * 请求超时时间（毫秒）
         */
        private int timeout = 30000;
    }

    @Data
    public static class Grab {
        /**
         * 抽帧间隔（秒）
         */
        private int intervalSeconds = 5;

        /**
         * 抽帧图片宽度（像素），0 表示保持原始宽度
         */
        private int imageWidth = 0;

        /**
         * 抽帧图片高度（像素），0 表示保持原始高度
         */
        private int imageHeight = 0;

        /**
         * 图片质量（1-100）
         */
        private int imageQuality = 80;
    }

    @Data
    public static class Alarm {
        /**
         * 烟火置信度阈值（0-1），AI 返回的置信度超过此值才触发告警
         */
        private double confidenceThreshold = 0.7;

        /**
         * 告警冷却时间（秒），同一设备在冷却时间内不重复告警
         */
        private int cooldownSeconds = 60;
    }

    @Data
    public static class Stream {
        /**
         * RTSP 连接超时时间（毫秒）
         */
        private int connectTimeout = 10000;

        /**
         * RTSP 读取超时时间（毫秒）
         */
        private int readTimeout = 10000;
    }
}
