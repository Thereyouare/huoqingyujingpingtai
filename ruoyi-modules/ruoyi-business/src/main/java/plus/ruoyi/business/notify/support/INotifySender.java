package plus.ruoyi.business.notify.support;

import plus.ruoyi.business.notify.domain.NotifyChannel;
import plus.ruoyi.business.notify.enums.NotifyChannelTypeEnum;
import plus.ruoyi.system.core.domain.SysUser;

import java.util.List;

/**
 * 通知渠道发送器（SPI）
 * <p>
 * 一种渠道类型一个实现，由 Spring 注入成 {@code List<INotifySender>}，
 * 派发时按 {@link #type()} 匹配。新增服务商只加实现，不改派发流程。
 *
 */
public interface INotifySender {

    /**
     * 本实现负责的渠道类型。
     *
     * @return 渠道类型枚举
     */
    NotifyChannelTypeEnum type();

    /**
     * 该渠道必须配置的参数键（对应 {@code api_config} 的 JSON 字段）。
     * <p>
     * 缺任何一项即视为「参数不齐」，不出现在告警规则的触达方式下拉里。
     *
     * @return 必填参数键列表，空集合表示不需要参数
     */
    List<String> requiredConfigKeys();

    /**
     * 是否需要凭证（密钥/证书/密码，落在 {@code app_key_cipher}）。
     *
     * @return 需要返回 true
     */
    boolean requiresCredential();

    /**
     * 发送一条通知。
     * <p>
     * 实现内部一律抛出异常表示失败（由调用方写失败原因），返回 true 表示已成功提交/送达。
     *
     * @param channel    渠道配置
     * @param credential 解密后的凭证，无凭证时为 null
     * @param receivers  接收人（已校验启用状态）
     * @param title      通知标题
     * @param content    通知正文
     * @return 是否成功
     * @throws Exception 发送失败
     */
    boolean send(NotifyChannel channel, String credential, List<SysUser> receivers,
                 String title, String content) throws Exception;
}
