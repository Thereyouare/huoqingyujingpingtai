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
 * APP 推送发送器。
 * <p>
 * 面向移动端：把接收人的用户 ID 列表交给推送服务，由服务商按用户已绑定的设备令牌下发通知。
 * 参数：apiUrl（推送服务地址）、appId（应用标识）；
 * 凭证：应用证书或密钥。
 * <p>
 * 这里传的是用户 ID 而不是设备令牌：令牌随登录设备变化，由推送服务侧维护映射。
 */
@Component
public class PushSender implements INotifySender {

    @Override
    public NotifyChannelTypeEnum type() {
        return NotifyChannelTypeEnum.PUSH;
    }

    @Override
    public List<String> requiredConfigKeys() {
        return List.of("apiUrl", "appId");
    }

    @Override
    public boolean requiresCredential() {
        return true;
    }

    @Override
    public boolean send(NotifyChannel channel, String credential, List<SysUser> receivers,
                        String title, String content) throws Exception {
        JSONObject config = JSONUtil.parseObj(StrUtil.blankToDefault(channel.getApiConfig(), "{}"));
        List<String> userIds = new ArrayList<>();
        for (SysUser user : receivers) {
            userIds.add(String.valueOf(user.getUserId()));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("appId", config.getStr("appId"));
        body.put("userIds", userIds);
        body.put("title", title);
        body.put("content", content);
        body.put("appKey", StrUtil.nullToDefault(credential, ""));
        NotifyHttpPoster.post(config.getStr("apiUrl"), body);
        return true;
    }
}
