package plus.ruoyi.business.notify.support.sender;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import plus.ruoyi.business.notify.NotifyConstants;
import plus.ruoyi.business.notify.domain.NotifyChannel;
import plus.ruoyi.business.notify.enums.NotifyChannelTypeEnum;
import plus.ruoyi.business.notify.support.INotifySender;
import plus.ruoyi.common.sse.utils.SseMessageUtils;
import plus.ruoyi.system.core.domain.SysUser;

import java.util.List;

/**
 * 站内消息发送器（SSE 定向推送）。
 * <p>
 * 不依赖任何外部服务商：直接通过平台的 SSE 长连接把消息推给在线用户，前端收到后弹窗提示。
 * 无外部接口、无凭证；SSE 通道未开启时直接失败，避免「以为发了」。
 * 派发层会为站内消息传入结构化 JSON（含告警编号等，前端据此跳转），
 * 因此这里只做兼容处理：已是 JSON 就补 type/title，否则包装一层。
 * <p>
 * 站内消息只在用户「正开着页面」时收得到，所以它通常与短信、外呼等渠道一起配置，靠降级顺序兜底。
 */
@Slf4j
@Component
public class InSiteSender implements INotifySender {

    @Override
    public NotifyChannelTypeEnum type() {
        return NotifyChannelTypeEnum.IN_SITE;
    }

    @Override
    public List<String> requiredConfigKeys() {
        return List.of();
    }

    @Override
    public boolean requiresCredential() {
        return false;
    }

    @Override
    public boolean send(NotifyChannel channel, String credential, List<SysUser> receivers,
                        String title, String content) {
        if (!Boolean.TRUE.equals(SseMessageUtils.isEnable())) {
            throw new IllegalStateException("站内消息 SSE 通道未开启，无法推送");
        }
        String body = buildMessageBody(title, content);
        for (SysUser user : receivers) {
            SseMessageUtils.sendMessage(user.getUserId(), body);
        }
        log.info("站内消息已推送：channel={} 接收人={} 标题={}", channel.getChannelName(), receivers.size(), title);
        return true;
    }

    /**
     * 组装最终的 SSE 消息体。
     *
     * @param title   标题
     * @param content 正文，可能是派发层给的 JSON
     * @return SSE 消息 JSON 字符串
     */
    private String buildMessageBody(String title, String content) {
        String trimmed = StrUtil.nullToEmpty(content).trim();
        if (trimmed.startsWith("{")) {
            JSONObject json = JSONUtil.parseObj(trimmed);
            json.set("type", NotifyConstants.SSE_NOTIFY_TYPE);
            if (StrUtil.isBlank(json.getStr("title"))) {
                json.set("title", title);
            }
            return json.toString();
        }
        JSONObject json = JSONUtil.createObj()
            .set("type", NotifyConstants.SSE_NOTIFY_TYPE)
            .set("title", title)
            .set("content", content);
        return json.toString();
    }
}
