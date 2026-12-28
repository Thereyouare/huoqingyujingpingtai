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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 短信发送器。
 * <p>
 * 把告警正文拼成一条 HTTP 请求推给短信服务商，由服务商下发到接收人的手机号。
 * 参数：apiUrl（服务商发送地址）、sign（短信签名）、templateId（模板号）；
 * 凭证：账号密钥，放在 app_key_cipher。
 * <p>
 * 接收人里一个手机号都没有时直接抛错——静默返回成功会让派发层误以为已经通知到人。
 * 请求体统一用 JSON 提交，服务商按约定的字段名解析，字段改名要同步改对接文档。
 */
@Component
public class SmsSender implements INotifySender {

    @Override
    public NotifyChannelTypeEnum type() {
        return NotifyChannelTypeEnum.SMS;
    }

    @Override
    public List<String> requiredConfigKeys() {
        return List.of("apiUrl", "sign", "templateId");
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
            throw new IllegalStateException("接收人没有可用的手机号，短信未发送");
        }
        JSONObject config = JSONUtil.parseObj(StrUtil.blankToDefault(channel.getApiConfig(), "{}"));
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("phones", phones);
        body.put("sign", config.getStr("sign"));
        body.put("templateId", config.getStr("templateId"));
        body.put("content", title + "：" + content);
        body.put("appKey", StrUtil.nullToDefault(credential, ""));
        NotifyHttpPoster.post(config.getStr("apiUrl"), body);
        return true;
    }
}
