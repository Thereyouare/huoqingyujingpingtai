package plus.ruoyi.business.algorithmgateway.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 图片识别请求业务对象（API-M03-01，供 M02 抽帧服务调用）
 *
 */
@Data
public class AiRecognizeBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 通道ID */
    @NotNull(message = "通道ID不能为空")
    private Long channelId;

    /** 通道编码 */
    private String channelCode;

    /** 通道名称 */
    private String channelName;

    /** 算法名称（选填，为空时回落到当前唯一启用的算法） */
    private String algoName;

    /** 帧编号（选填，抽帧服务上送的帧标识，用于回溯到具体画面） */
    private String frameNo;

    /** 抽帧时间戳（yyyy-MM-dd HH:mm:ss） */
    private String timestamp;

    /** BASE64图片数据（BR-M03-10：已由 M02 完成 BASE64 编码） */
    @NotBlank(message = "图片数据不能为空")
    private String imageData;

    /** 图片宽度（像素） */
    private Integer imageWidth;

    /** 图片高度（像素） */
    private Integer imageHeight;

    /** 图片格式（JPG/PNG） */
    private String imageFormat;
}
