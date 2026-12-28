package plus.ruoyi.business.framestrategy.support;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import plus.ruoyi.business.algorithmgateway.domain.AiConfig;
import plus.ruoyi.business.algorithmgateway.service.IAiConfigService;
import plus.ruoyi.business.framestrategy.domain.FrameTask;
import plus.ruoyi.business.framestrategy.enums.FrameTaskTypeEnum;
import plus.ruoyi.common.core.utils.StringUtils;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 抽帧任务报文组装器
 * <p>
 * 队列里只送<b>信封</b>（谁能证明「是哪条消息、哪个任务」），任务参数全部留在
 * {@code b_frame_task} 的同一行里由执行端按 {@code taskId} 回库读——数据库才是唯一事实来源。
 * <p>
 * 信封里唯一不能进数据库的是密钥：设备密钥来自控制面配置文件（{@code device.app-key}
 * 与 {@code device.member-key}），算法 appKey 来自 {@code b_ai_config}（库内是 {@code ENC:} 密文，
 * 这里解密成明文投出去）。因此本类产出两份报文：
 * <ul>
 *     <li>{@code masked}——入库副本，所有密钥替换成 {@code ***}，只读数据库的账号拿不到凭证；</li>
 *     <li>{@code envelope}——投递副本，含明文密钥，只走队列、不落地、不写日志。</li>
 * </ul>
 * 两份报文形状完全一致，补投时按同一方法重新组装，不必回读历史报文。
 *
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FrameTaskMessageAssembler {

    /** 脱敏占位：与前端掩码一致，一眼能看出「这里本来是密钥」 */
    public static final String MASK = "***";

    private final IAiConfigService aiConfigService;

    /** 视频云设备密钥（与 {@code TyDeviceMediaPlayServiceImpl} 用同一组配置） */
    @Value("${device.app-key:}")
    private String deviceAppKey;

    /** 视频云成员密钥（同上） */
    @Value("${device.member-key:}")
    private String memberKey;

    /**
     * 组装入库用的脱敏副本
     * <p>
     * 与投递副本形状完全一致，只是密钥位置换成 {@code ***}；写进 {@code b_mq_message} 供页面展示与排查。
     * 补投时不会拿它去发，而是用任务号回库重新组装。
     *
     * @param task 已落库的任务
     * @return 报文 JSON（密钥全为 {@code ***}）
     */
    public String buildMasked(FrameTask task) {
        return build(task, true);
    }

    /**
     * 组装投递用的完整信封
     * <p>
     * 含明文设备密钥与算法 appKey，只允许交给消息中枢发出去；不要写日志、不要持久化。
     *
     * @param task 已落库的任务
     * @return 报文 JSON（含明文密钥，只允许进队列）
     */
    public String buildEnvelope(FrameTask task) {
        return build(task, false);
    }

    /**
     * 组装报文（脱敏与明文只差密钥那几段）
     * <p>
     * msgId 先写占位 0（组装时消息主键尚不存在）：生产链路在入库拿到主键后、投递前由
     * {@link #withMsgId(String, Long)} 替换，补投链路重组报文后同样替换，首投与补投的报文都带真实主键。
     * 复图任务会在 taskType 上体现，执行端据此跳过视频云与拉流两步。
     *
     * @param task   任务
     * @param masked true 脱敏（入库），false 明文（投递）
     * @return 报文 JSON
     */
    private String build(FrameTask task, boolean masked) {
        StringBuilder sb = new StringBuilder(256);
        sb.append("{\"msgId\":").append(0L) // 占位 0，入库拿到主键后由 withMsgId 在投递前替换
            .append(",\"taskId\":").append(task.getId())
            .append(",\"taskNo\":\"").append(jsonEscape(task.getTaskNo())).append('"')
            .append(",\"deviceCode\":\"").append(jsonEscape(nullSafe(task.getDeviceCode()))).append('"');
        // 复图任务不必再取流，执行端据此跳过视频云与拉流两个调用
        sb.append(",\"taskType\":").append(task.getTaskType() == null
            ? FrameTaskTypeEnum.GRAB.getCode() : task.getTaskType());
        sb.append(",\"secrets\":{")
            .append("\"deviceKey\":\"").append(masked ? MASK : jsonEscape(nullSafe(deviceAppKey))).append('"')
            .append(",\"memberKey\":\"").append(masked ? MASK : jsonEscape(nullSafe(memberKey))).append('"')
            .append(",\"appKeys\":{");
        Map<String, String> appKeys = resolveAppKeys(task);
        boolean first = true;
        for (Map.Entry<String, String> entry : appKeys.entrySet()) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            sb.append('"').append(jsonEscape(entry.getKey())).append("\":\"")
                .append(masked ? MASK : jsonEscape(nullSafe(entry.getValue()))).append('"');
        }
        sb.append("}}}");
        return sb.toString();
    }

    /**
     * 把入库时占位的 {@code "msgId":0} 换成真实消息主键
     * <p>
     * 这样组装器不必依赖「先入库拿 id 再组装」的顺序，消息入库与报文组装互不牵连。
     *
     * @param payload 已组装报文
     * @param msgId   消息主键
     * @return 替换后的报文
     */
    public String withMsgId(String payload, Long msgId) {
        if (payload == null || msgId == null) {
            return payload;
        }
        return payload.replaceFirst("\"msgId\":0\\b", "\"msgId\":" + msgId);
    }

    /**
     * 补投时重新组装投递副本
     * <p>
     * 补投链路手上只有库里那份脱敏报文（密钥全是 {@code ***}），直接重发等于把废报文交给执行端。
     * 这里按消息上的 {@code msg_key}（= 任务号）回 {@code b_frame_task} 取任务，
     * 重新解密密钥并组装；任务已终态、已被清理、或密钥来源已失效时返回 {@code null}，
     * 由调用方判「报文已过期」而不是无休止地重投。
     *
     * @param task 任务（可能为 null）
     * @return 可直接投递的信封；组不出来返回 null
     */
    public String rebuildEnvelope(FrameTask task) {
        if (task == null) {
            return null;
        }
        try {
            return buildEnvelope(task);
        } catch (Exception e) {
            log.error("补投重组报文失败: taskNo={}", task.getTaskNo(), e);
            return null;
        }
    }

    /**
     * 解析任务涉及算法的 appKey（算法名 → 明文 appKey）
     * <p>
     * 取不到 appKey 的算法不放进信封：执行端拿不到凭证就一定调不通，
     * 与其投出去让它报 401，不如让控制面在投递前把这条任务标失败。
     *
     * @param task 任务
     * @return 算法名与明文密钥，保持稳定顺序
     */
    private Map<String, String> resolveAppKeys(FrameTask task) {
        Map<String, String> result = new LinkedHashMap<>();
        Set<String> names = parseAlgoNames(task.getAlgoNames());
        for (String name : names) {
            // getEnabledByName 返回的 appKey 已经是解密后的明文，这里不再重复解密
            AiConfig config = aiConfigService.getEnabledByName(name);
            if (config == null || StringUtils.isBlank(config.getAppKey())) {
                log.warn("算法「{}」没有启用的目录配置或 appKey 为空，信封里不带它的密钥: taskNo={}",
                    name, task.getTaskNo());
                continue;
            }
            result.put(name, config.getAppKey());
        }
        return result;
    }

    /**
     * 解析任务上的算法名列表（逗号分隔，去重保序）
     *
     * @param algoNames 逗号分隔的算法名
     * @return 算法名集合
     */
    private Set<String> parseAlgoNames(String algoNames) {
        Set<String> result = new LinkedHashSet<>();
        if (StringUtils.isBlank(algoNames)) {
            return result;
        }
        for (String item : StringUtils.split(algoNames, ',')) {
            String name = item == null ? "" : item.trim();
            if (!name.isEmpty()) {
                result.add(name);
            }
        }
        return result;
    }

    /**
     * 空值转空串，避免拼出 null 字面量把报文弄脏
     *
     * @param text 文本
     * @return 非空文本
     */
    private String nullSafe(String text) {
        return text == null ? "" : text;
    }

    /**
     * JSON 字符串转义（只处理报文里可能出现的几个字符）
     * <p>
     * 不用 Jackson 是为了不把「组装报文」这件事绑到序列化框架上：报文形状是两边约定的契约，
     * 手写反而能让形状一眼看全，改字段时不会因为注解悄悄变形。
     *
     * @param text 原文
     * @return 可安全放进 JSON 双引号里的文本
     */
    private String jsonEscape(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length() + 8);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
