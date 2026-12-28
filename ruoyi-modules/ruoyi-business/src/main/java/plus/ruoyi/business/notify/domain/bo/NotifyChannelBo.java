package plus.ruoyi.business.notify.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.business.notify.domain.NotifyChannel;
import plus.ruoyi.business.notify.domain.vo.NotifyChannelVo;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

/**
 * 通知渠道配置业务对象 b_notify_channel
 * <p>
 * 一种渠道类型只允许一行；对接参数（地址/签名/模板/主叫号等）放 {@code apiConfig} 的 JSON，
 * 密钥/证书这类敏感值单独走 {@code appKey}，由服务层加密进 {@code app_key_cipher}。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = NotifyChannel.class, reverseConvertGenerate = false),
    @AutoMapper(target = NotifyChannelVo.class)
})
public class NotifyChannelBo extends BaseEntity {

    /** 主键id */
    @NotNull(message = "主键id不能为空", groups = EditGroup.class)
    private Long id;

    /** 渠道名称 */
    @NotBlank(message = "渠道名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 64, message = "渠道名称长度不能超过64")
    private String channelName;

    /** 渠道类型(字典 notify_channel_type) */
    @NotBlank(message = "渠道类型不能为空", groups = {AddGroup.class, EditGroup.class})
    @Pattern(regexp = "^[a-z_]{2,32}$", message = "渠道类型编码不合法")
    private String channelType;

    /** 渠道状态(0禁用 1启用) */
    @Min(value = 0, message = "渠道状态取值只能是 0 或 1")
    @Max(value = 1, message = "渠道状态取值只能是 0 或 1")
    private Integer channelStatus;

    /** 渠道对接参数(JSON：apiUrl/sign/templateId/fromNumber/channelCode/appId) */
    private String apiConfig;

    /** 渠道降级顺序(升序尝试，成功即停) */
    @Min(value = 0, message = "降级顺序不能小于0")
    @Max(value = 99, message = "降级顺序不能大于99")
    private Integer degradeOrder;

    /** 凭证明文(密钥/证书/密码)，新增或修改时传；为空表示沿用原密文 */
    @Size(max = 512, message = "凭证长度不能超过512")
    private String appKey;

    /** 备注 */
    @Size(max = 255, message = "备注长度不能超过255")
    private String remark;
}
