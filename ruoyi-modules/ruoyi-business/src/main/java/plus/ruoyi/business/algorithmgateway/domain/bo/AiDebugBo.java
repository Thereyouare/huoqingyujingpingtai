package plus.ruoyi.business.algorithmgateway.domain.bo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 接口调试入参
 * <p>
 * v2 起调试只读库里已保存的配置，不再接受参数/鉴权/出参草稿：
 * 调试验证的是「保存后真正会发出去的那一份请求」，草稿态下验出来的结果没有意义。
 * configEditTime 与 b_ai_config.update_time 不一致时直接拒绝，避免拿着旧页面调试新配置。
 */
@Data
public class AiDebugBo implements Serializable {

    /** 算法主键 */
    @NotNull(message = "算法ID不能为空")
    private Long configId;

    /** 上传的图片文件名（仅用于提示与识别） */
    private String fileName;

    /** 图片 base64，可带 data URI 前缀 */
    private String fileBase64;

    /** 前端持有的配置更新时间戳（毫秒或 yyyy-MM-dd HH:mm:ss），与库不一致时拒绝调试 */
    private String configEditTime;
}
