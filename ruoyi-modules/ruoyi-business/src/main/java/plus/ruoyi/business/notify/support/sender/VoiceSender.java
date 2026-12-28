package plus.ruoyi.business.notify.support.sender;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import org.springframework.stereotype.Component;
import plus.ruoyi.business.notify.domain.NotifyChannel;
import plus.ruoyi.business.notify.enums.NotifyChannelTypeEnum;
import plus.ruoyi.business.notify.support.INotifySender;
import plus.ruoyi.business.notify.support.NotifyHttpPoster;
import plus.ruoyi.system.core.domain.SysUser;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 语音外呼发送器。
 * <p>
 * 火情场景里短信可能没人看，外呼能真正把人叫起来：把接收人的手机号列表交给外呼网关，
 * 由网关按语音模板播报并回传结果。
 * 参数：apiUrl（外呼网关地址）、templateId（语音模板）、fromNumber（主叫号码）；
 * 凭证：网关密钥。
 * <p>
 * 与短信一样，接收人没有可用手机号时报错而不是当作成功。
 */
@Component
public class VoiceSender implements INotifySender {

    @Override
    public NotifyChannelTypeEnum type() {
        return NotifyChannelTypeEnum.VOICE;
    }

    @Override
    public List<String> requiredConfigKeys() {
        return List.of("apiUrl", "templateId", "fromNumber");
    }

    @Override
    public boolean requiresCredential() {
        return true;
    }

    @Override
    public boolean send(NotifyChannel channel, String credential, List<SysUser> receivers,
                        String title, String content) throws Exception {
        String phones = NotifyReceiverPhones.joinPhones(receivers);
        if (StrUtil.isBlank(phones)) {
            throw new IllegalStateException("接收人没有可用的手机号，外呼未发起");
        }
        JSONObject config = JSONUtil.parseObj(StrUtil.blankToDefault(channel.getApiConfig(), "{}"));
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("phones", phones);
        body.put("templateId", config.getStr("templateId"));
        body.put("fromNumber", config.getStr("fromNumber"));
        body.put("content", title + "：" + content);
        body.put("appKey", StrUtil.nullToDefault(credential, ""));
        NotifyHttpPoster.post(config.getStr("apiUrl"), body);
        return true;
    }
}
