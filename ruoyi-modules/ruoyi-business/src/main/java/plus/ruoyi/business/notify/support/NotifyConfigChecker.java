package plus.ruoyi.business.notify.support;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import plus.ruoyi.business.notify.domain.NotifyChannel;

import java.util.ArrayList;
import java.util.List;

/**
 * 渠道参数齐全度检查。
 * <p>
 * 只回答「能不能用」：普通参数看 {@code api_config} 的 JSON，
 * 凭证看 {@code app_key_cipher} 是否有值。缺哪项要能点名，页面直接高亮。
 * <p>
 * 这个判定同时被三处使用：渠道管理页显示「参数是否齐全」、告警规则选择触达渠道时过滤不可用项、
 * 连通性测试前先自查一遍避免白调一次。三处共用同一份逻辑，才不会出现「页面显示齐全、实际发不出去」。
 */
public final class NotifyConfigChecker {

    private NotifyConfigChecker() {
    }

    /**
     * 返回缺失的参数项；空集合表示齐全。
     *
     * @param channel 渠道
     * @param sender  该渠道类型对应的发送器
     * @return 缺失项名称列表
     */
    public static List<String> missingItems(NotifyChannel channel, INotifySender sender) {
        List<String> missing = new ArrayList<>();
        JSONObject config = StrUtil.isBlank(channel.getApiConfig())
            ? new JSONObject() : JSONUtil.parseObj(channel.getApiConfig());
        for (String key : sender.requiredConfigKeys()) {
            if (StrUtil.isBlank(config.getStr(key))) {
                missing.add(key);
            }
        }
        if (sender.requiresCredential() && StrUtil.isBlank(channel.getAppKeyCipher())) {
            missing.add("凭证(appKey)");
        }
        return missing;
    }

    /**
     * 是否齐全。
     *
     * @param channel 渠道
     * @param sender  发送器
     * @return 齐全返回 true
     */
    public static boolean isComplete(NotifyChannel channel, INotifySender sender) {
        return missingItems(channel, sender).isEmpty();
    }

    /**
     * 缺失项拼接成中文提示。
     *
     * @param missing 缺失项
     * @return 形如「缺少参数：apiUrl、凭证(appKey)」的文案
     */
    public static String describeMissing(List<String> missing) {
        return missing.isEmpty() ? "" : "缺少参数：" + String.join("、", missing);
    }
}
