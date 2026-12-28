package plus.ruoyi.business.notify.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import plus.ruoyi.business.notify.domain.NotifyChannel;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 通知渠道配置视图对象 b_notify_channel
 * <p>
 * 凭证不回明文：{@code appKeyMasked} 只有「******」或空串两种取值。
 *
 */
@Data
@AutoMapper(target = NotifyChannel.class)
public class NotifyChannelVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    private Long id;

    /** 渠道名称 */
    private String channelName;

    /** 渠道类型(字典 notify_channel_type) */
    private String channelType;

    /** 渠道类型中文名 */
    private String channelTypeName;

    /** 渠道状态(0禁用 1启用) */
    private Integer channelStatus;

    /** 渠道对接参数(JSON) */
    private String apiConfig;

    /** 渠道降级顺序(升序尝试，成功即停) */
    private Integer degradeOrder;

    /** 凭证掩码（有凭证时为 ******，否则为空串） */
    private String appKeyMasked;

    /** 参数是否齐全（决定能否出现在告警规则的触达方式下拉里） */
    private Boolean configComplete;

    /** 缺少的参数项（configComplete=false 时给出，页面直接高亮） */
    private String missingConfig;

    /** 最近连通性测试状态(NULL未测试 0失败 1成功) */
    private Integer testStatus;

    /** 最近测试时间 */
    private Date testTime;

    /** 最近测试结果说明 */
    private String testMessage;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private Date createTime;
}
