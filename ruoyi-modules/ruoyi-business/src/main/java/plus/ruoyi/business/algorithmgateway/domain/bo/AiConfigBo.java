package plus.ruoyi.business.algorithmgateway.domain.bo;

import io.github.linpeilie.annotations.AutoMappers;
import io.github.linpeilie.annotations.AutoMapper;
import plus.ruoyi.business.algorithmgateway.domain.AiConfig;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiConfigVo;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import lombok.Data;
import lombok.EqualsAndHashCode;
import jakarta.validation.constraints.*;

/**
 * AI接口配置业务对象 b_ai_config
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = AiConfig.class, reverseConvertGenerate = false),
    @AutoMapper(target = AiConfigVo.class)
})
public class AiConfigBo extends BaseEntity {

    /**
     * 主键id
     */
    @NotNull(message = "主键id不能为空", groups = { EditGroup.class })
    private Long id;

    /**
     * 配置名称（即算法名称）
     */
    @NotBlank(message = "算法名称不能为空", groups = { AddGroup.class, EditGroup.class })
    @Size(max = 100, message = "算法名称长度不能超过100")
    private String configName;

    /**
     * 算法版本（如 1.0.0）
     */
    @NotBlank(message = "算法版本不能为空", groups = { AddGroup.class, EditGroup.class })
    @Size(max = 32, message = "算法版本长度不能超过32")
    @Pattern(regexp = "^[0-9]+(\\.[0-9]+){0,3}$", message = "算法版本格式必须为 1 / 1.0 / 1.0.0 这类数字点分格式",
        groups = { AddGroup.class, EditGroup.class })
    private String version;

    /**
     * 适用场景（字典 algo_scene，多选逗号拼接，如 "1,3"）
     */
    @Size(max = 64, message = "适用场景长度不能超过64")
    private String sceneTags;

    /**
     * AI平台编码（字典 fire_ai_platform，如 tele 电信星河，用于策略路由）
     */
    @NotBlank(message = "AI平台不能为空", groups = { AddGroup.class, EditGroup.class })
    @Size(max = 20, message = "AI平台编码长度不能超过20")
    private String platform;

    /**
     * 接口地址
     */
    @NotBlank(message = "接口地址不能为空", groups = { AddGroup.class, EditGroup.class })
    @Size(max = 512, message = "接口地址长度不能超过512")
    @Pattern(regexp = "^https?://.+", message = "接口地址必须为合法的HTTP/HTTPS URL格式", groups = { AddGroup.class, EditGroup.class })
    private String apiUrl;

    /**
     * 电信星河 X-APP-ID（账号ID）
     */
    @NotBlank(message = "X-APP-ID不能为空", groups = { AddGroup.class, EditGroup.class })
    @Size(max = 128, message = "X-APP-ID长度不能超过128")
    private String appId;

    /**
     * 电信星河 X-APP-KEY（AES加密存储）
     */
    @Size(max = 256, message = "X-APP-KEY长度不能超过256")
    private String appKey;

    /**
     * 区域（省份拼音缩写，如 BJ/HE）
     */
    @NotBlank(message = "区域不能为空", groups = { AddGroup.class, EditGroup.class })
    @Pattern(regexp = "^[A-Z]{2}$", message = "区域必须为两位大写省份拼音缩写（如 BJ/HE）", groups = { AddGroup.class, EditGroup.class })
    private String region;

    /**
     * 设备uuid（Device-Uuid 请求头）
     */
    @Size(max = 128, message = "设备uuid长度不能超过128")
    private String deviceUuid;

    /**
     * 超时时间（秒，5-120）
     * <p>
     * 上限放宽到 120：夜间低照度场景大图识别更慢，60 秒会误判为超时失败。
     */
    @NotNull(message = "超时时间不能为空", groups = { AddGroup.class, EditGroup.class })
    @Min(value = 5, message = "超时时间不能小于5秒", groups = { AddGroup.class, EditGroup.class })
    @Max(value = 120, message = "超时时间不能大于120秒", groups = { AddGroup.class, EditGroup.class })
    private Integer timeout;

    /**
     * 重试次数（0-5）
     */
    @NotNull(message = "重试次数不能为空", groups = { AddGroup.class, EditGroup.class })
    @Min(value = 0, message = "重试次数不能小于0", groups = { AddGroup.class, EditGroup.class })
    @Max(value = 5, message = "重试次数不能大于5", groups = { AddGroup.class, EditGroup.class })
    private Integer retryTimes;

    /**
     * 调用方式（字典 algo_call_mode：0同步 1异步）
     * <p>
     * 异步目前只落库留痕，由「消息中枢」消费者驱动，不配回调地址。
     */
    @Pattern(regexp = "^[01]$", message = "调用方式取值只能是 0同步 1异步")
    private String callMode;

    /**
     * 状态（字典 algo_status：0草稿 1启用 2停用）
     */
    @Pattern(regexp = "^[0-2]$", message = "状态取值只能是 0草稿 1启用 2停用")
    private String status;

    /**
     * 备注
     */
    private String remark;
}
