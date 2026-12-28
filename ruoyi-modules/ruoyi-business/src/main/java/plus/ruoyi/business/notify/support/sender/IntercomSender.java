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
 * 对讲发送器。
 * <p>
 * 把告警播报到现场对讲频道，由频道里所有在线的对讲设备同时收听，适合火情这种需要在现场喊人的场景。
 * 参数：apiUrl（对接地址）、channelCode（频道号）；
 * 对讲是「频道广播」语义，不按接收人手机号发送，因此接收人可以只记录不参与调用。
 */
@Component
public class IntercomSender implements INotifySender {

    @Override
    public NotifyChannelTypeEnum type() {
        return NotifyChannelTypeEnum.INTERCOM;
    }

    @Override
    public List<String> requiredConfigKeys() {
        return List.of("apiUrl", "channelCode");
    }

    @Override
    public boolean requiresCredential() {
        return false;
    }

    @Override
    public boolean send(NotifyChannel channel, String credential, List<SysUser> receivers,
                        String title, String content) throws Exception {
        JSONObject config = JSONUtil.parseObj(StrUtil.blankToDefault(channel.getApiConfig(), "{}"));
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("channelCode", config.getStr("channelCode"));
        body.put("title", title);
        body.put("content", content);
        NotifyHttpPoster.post(config.getStr("apiUrl"), body);
        return true;
    }
}
