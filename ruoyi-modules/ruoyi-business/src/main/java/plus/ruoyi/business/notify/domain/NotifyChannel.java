package plus.ruoyi.business.notify.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.util.Date;

/**
 * 通知渠道配置对象 b_notify_channel
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_notify_channel")
public class NotifyChannel extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @TableId(value = "id")
    private Long id;

    /** 渠道名称 */
    private String channelName;

    /** 渠道类型(字典 notify_channel_type：in_site站内消息 sms短信 voice语音外呼 intercom对讲 pushAPP推送) */
    private String channelType;

    /** 渠道状态(0禁用 1启用)，禁用后不参与通知分发 */
    private Integer channelStatus;

    /** 渠道对接参数(JSON：apiUrl/sign/templateId/fromNumber/channelCode/appId 等非密字段) */
    private String apiConfig;

    /** 渠道降级顺序(升序逐个尝试，成功即停；0 表示未设置) */
    private Integer degradeOrder;

    /** 凭证密文(AES，ENC: 前缀；密钥/证书/密码等敏感字段，页面只回显掩码) */
    private String appKeyCipher;

    /** 最近连通性测试状态(NULL未测试 0失败 1成功) */
    private Integer testStatus;

    /** 最近测试时间 */
    private Date testTime;

    /** 最近测试结果说明 */
    private String testMessage;

    /** 备注 */
    private String remark;

    /** 是否删除(0正常 1已删除) */
    @TableLogic
    private String isDeleted;
}
