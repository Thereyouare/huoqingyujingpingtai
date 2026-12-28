package plus.ruoyi.business.notify.support;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;

import java.util.Map;

/**
 * 通知渠道的 HTTP 投递工具。
 * <p>
 * 外部渠道（短信/外呼/对讲/推送）都是「POST 一个 JSON 到服务商地址」，
 * 差别只在字段名与凭证位置，因此抽出一个统一投递口。
 * <p>
 * 这里只管「请求发出去、服务商有没有明确拒绝」，返回 true/false 的语义交给各发送器；
 * 超时故意设得短——通知是旁路动作，卡住只会拖慢告警处理。
 */
public final class NotifyHttpPoster {

    /**
     * 连接与读取超时（毫秒）：通知是旁路动作，不允许把调用方拖住
     */
    private static final int TIMEOUT_MILLIS = 5000;

    private NotifyHttpPoster() {
    }

    /**
     * POST 一个 JSON 到指定地址，并按服务商的通用返回约定判定成功。
     *
     * @param url  接口地址（来自渠道参数 apiUrl）
     * @param body 请求体
     * @throws Exception 网络失败或服务商明确返回失败
     */
    public static void post(String url, Map<String, Object> body) throws Exception {
        if (StrUtil.isBlank(url)) {
            throw new IllegalStateException("渠道未配置接口地址(apiUrl)");
        }
        String response = HttpUtil.createPost(url)
            .body(JSONUtil.toJsonStr(body))
            .timeout(TIMEOUT_MILLIS)
            .execute()
            .body();
        assertAccepted(response);
    }

    /**
     * 判定服务商返回。
     * <p>
     * 约定：返回体是 JSON 且带 {@code success=false} 或 {@code code} 不等于 200/0 时算失败；
     * 不是 JSON（例如纯文本 "OK"）只要有内容就算成功——具体服务商的判定差异放在各自的 Sender 里改。
     *
     * @param response 返回体
     * @throws Exception 明确失败
     */
    private static void assertAccepted(String response) throws Exception {
        if (StrUtil.isBlank(response)) {
            throw new IllegalStateException("渠道接口返回空响应");
        }
        if (!JSONUtil.isTypeJSON(response)) {
            return;
        }
        JSONObject json = JSONUtil.parseObj(response);
        if (Boolean.FALSE.equals(json.getBool("success"))) {
            throw new IllegalStateException("渠道返回失败：" + StrUtil.blankToDefault(json.getStr("message"), response));
        }
        Object code = json.get("code");
        if (code != null && !"200".equals(String.valueOf(code)) && !"0".equals(String.valueOf(code))) {
            throw new IllegalStateException("渠道返回失败(code=" + code + ")：" + StrUtil.blankToDefault(json.getStr("message"), ""));
        }
    }
}
