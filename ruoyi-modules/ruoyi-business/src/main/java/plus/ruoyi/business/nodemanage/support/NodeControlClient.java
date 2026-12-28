package plus.ruoyi.business.nodemanage.support;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import plus.ruoyi.business.nodemanage.domain.FrameNode;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 控制面 → 执行端指令客户端（H1~H5 与性能采集配置）
 * <p>
 * 方向严格单向：控制面<b>主动下发</b>走 HTTP，执行端<b>上报</b>只走数据库（心跳）与 Kafka（回写），
 * 执行端从来不反向调用控制面。这么分的原因：
 * 上行数据是「批量、可重放、要对账」的，走库与队列最稳；
 * 下行指令是「少、要求立即生效、失败要立刻知道」的，因此用同步 HTTP 拿结果码。
 * <p>
 * 统一鉴权头 {@code X-Control-Secret}，对应控制面配置 {@code node.control.secret}；
 * 留空表示不允许下发（防止误配成「谁都能给节点下指令」）。
 * <p>
 * 地址来源：节点心跳里带 {@code hostIp} + {@code hostPort}——这是执行端唯一一次披露自己的地址，
 * 之后控制面就用它发指令。心跳里不带的节点下发必然失败，会在 {@code b_node_event} 里留 COMMAND_FAIL。
 * <p>
 * 本类不抛异常：指令失败是常态（节点重启、网络抖动），一律返回 boolean，
 * 失败原因放在 {@link #lastError()} 里供调用方写事件与页面提示。
 *
 */
@Slf4j
@Component
public class NodeControlClient {

    /** 鉴权头名，两侧保持一致 */
    public static final String HEADER_SECRET = "X-Control-Secret";

    /** 指令路径，与执行端 ControlController 的映射一致 */
    private static final String PATH_OVERLOAD = "/control/overload";
    private static final String PATH_STOP_SUBSCRIBE = "/control/stopSubscribe";
    private static final String PATH_SWITCH_TOPIC = "/control/switchTopic";
    private static final String PATH_IMAGE_CONFIG = "/control/imageConfig";
    private static final String PATH_METRIC_CONFIG = "/control/metricConfig";
    private static final String PATH_PING = "/control/ping";

    /** 单个指令的超时（毫秒）：指令是「立刻生效」性质，等太久不如判失败下一轮重发 */
    private static final int TIMEOUT_MILLIS = 3000;

    /**
     * 下发密钥：控制面与执行端两侧配置一致；留空则拒绝所有下发
     */
    @Value("${node.control.secret:}")
    private String controlSecret;

    /**
     * 最近一次失败原因（给调用方写事件用）
     * <p>
     * 不用抛异常传递：指令失败是常态（节点重启、网络抖动），
     * 用返回值 + lastError 的组合让调用方写得短。
     * 用 ThreadLocal 而不是普通字段，是为了并发下发给多个节点时失败原因不会串到别的节点上。
     */
    private final ThreadLocal<String> lastError = new ThreadLocal<>();

    /**
     * 最近一次失败原因
     * <p>
     * 只在当前线程内有效，方法内部每次下发前先清空。
     *
     * @return 失败原因，成功时为 null
     */
    public String lastError() {
        return lastError.get();
    }

    /**
     * H1 下发过载阈值
     * <p>
     * 节点按这份阈值判断自己是否过载、要不要停止领取新任务。策略变更后由调用方触发一次，
     * 定时补推再按指纹兜底。
     *
     * @param node 节点
     * @param body 阈值配置（CPU/内存的告警、熔断、恢复阈值与连续轮数）
     * @return 是否下发成功
     */
    public boolean overload(FrameNode node, Map<String, Object> body) {
        return post(node, PATH_OVERLOAD, body);
    }

    /**
     * H2 停止订阅
     * <p>
     * 传的是完整清单：执行端按它把本地订阅逐个摘掉，并等待在途任务到达优雅停机时间。
     * 节点停用时调用，让它别再消费新任务。
     *
     * @param node            节点
     * @param topics          要停掉的清单（完整清单）
     * @param reason          原因，写进执行端日志
     * @param gracefulSeconds 优雅停机秒数
     * @return 是否下发成功
     */
    public boolean stopSubscribe(FrameNode node, List<String> topics, String reason, int gracefulSeconds) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("topics", topics);
        body.put("reason", reason);
        body.put("gracefulSeconds", gracefulSeconds);
        return post(node, PATH_STOP_SUBSCRIBE, body);
    }

    /**
     * H3 切换订阅清单
     * <p>
     * 传的是<b>完整清单</b>而不是增量：执行端按这份清单做「先加后减」，
     * 传增量会让「控制面以为节点订了 A、节点实际订了 A+B」这种状态永远修不回来。
     *
     * @param node          节点
     * @param consumerGroup 消费组
     * @return 是否下发成功
     */
    public boolean switchTopic(FrameNode node, String consumerGroup) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("topics", splitTopics(node.getSubscribeTopics()));
        body.put("consumerGroup", consumerGroup);
        body.put("reason", "控制面订阅清单变更");
        return post(node, PATH_SWITCH_TOPIC, body);
    }

    /**
     * H4 下发图片目录与访问方式
     * <p>
     * 执行端抽到的帧落在自己机器上，控制面要通过节点暴露的图片接口取图，
     * 所以必须把根目录、访问基地址、磁盘水位一起告诉它：
     * 根目录决定存哪，基地址决定控制面怎么取，水位决定什么时候停止领新任务。
     *
     * @param node 节点
     * @param rootDir          图片根目录
     * @param accessBaseUrl    图片访问基地址（控制面取图用，节点端口需可达）
     * @param diskWarnPercent  磁盘水位阈值（低于即拒收新任务）
     * @return 是否下发成功
     */
    public boolean imageConfig(FrameNode node, String rootDir, String accessBaseUrl, Integer diskWarnPercent) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("rootDir", rootDir);
        body.put("accessBaseUrl", accessBaseUrl);
        body.put("diskWarnPercent", diskWarnPercent);
        return post(node, PATH_IMAGE_CONFIG, body);
    }

    /**
     * H7 下发心跳采集间隔与性能数据保留天数
     * <p>
     * 采集频率与保留天数是节点页面的字段（落 {@code b_frame_node}），
     * 改完必须通知执行端，否则它仍按启动时的间隔采样，页面上改了半天看不到效果。
     *
     * @param node           节点
     * @param metricItems    采集项，逗号分隔（1CPU 2内存 3磁盘 4网络 5运行任务数）
     * @param metricInterval 采集频率（秒）
     * @param metricKeepDays 性能数据保留天数
     * @return 是否下发成功
     */
    public boolean metricConfig(FrameNode node, String metricItems, Integer metricInterval, Integer metricKeepDays) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("metricItems", metricItems);
        body.put("metricInterval", metricInterval);
        body.put("metricKeepDays", metricKeepDays);
        return post(node, PATH_METRIC_CONFIG, body);
    }

    /**
     * H5 连通性探测
     * <p>
     * 节点页的「测试连通性」按钮走这里。与其它指令一样校验密钥：
     * 未配置密钥时连探测都不发，直接判失败并说明原因。
     *
     * @param node 节点
     * @return 是否可达
     */
    public boolean ping(FrameNode node) {
        lastError.remove();
        if (StrUtil.isBlank(controlSecret)) {
            lastError.set("未配置 node.control.secret，拒绝下发指令");
            return false;
        }
        String url = baseUrl(node) + PATH_PING;
        try (HttpResponse response = HttpRequest.get(url)
            .header(HEADER_SECRET, controlSecret)
            .timeout(TIMEOUT_MILLIS)
            .execute()) {
            if (response.isOk()) {
                return true;
            }
            lastError.set("节点返回 HTTP " + response.getStatus());
            return false;
        } catch (Exception e) {
            // 指令下发失败要能在控制台追到原因（超时/连接拒绝/证书），lastError 只给页面看一句话
            log.warn("节点 ping 失败：{} -> {}", describe(node), e.getMessage(), e);
            lastError.set("节点不可达：" + e.getMessage());
            return false;
        }
    }

    /**
     * 统一 POST 下发
     * <p>
     * 依次校验：密钥是否配置、节点是否披露过地址、HTTP 是否 2xx、执行端返回体里的 success 是否不为 false。
     * 返回体不是 JSON 对象时按 HTTP 2xx 视为成功，避免因为返回格式细节互相扯皮；
     * 任何一步失败都写 lastError 并记一条 warn 日志，不抛异常。
     *
     * @param node 节点
     * @param path 指令路径
     * @param body 请求体
     * @return 是否成功（HTTP 2xx 且执行端返回 success=true）
     */
    private boolean post(FrameNode node, String path, Map<String, Object> body) {
        lastError.remove();
        if (StrUtil.isBlank(controlSecret)) {
            lastError.set("未配置 node.control.secret，拒绝下发指令");
            log.warn("未配置 node.control.secret，跳过指令下发：{}{}", describe(node), path);
            return false;
        }
        if (node == null || StrUtil.isBlank(node.getHostIp()) || node.getHostPort() == null) {
            lastError.set("节点未上报地址（hostIp/hostPort），无法下发");
            return false;
        }
        String url = baseUrl(node) + path;
        String json = JSONUtil.toJsonStr(body);
        try (HttpResponse response = HttpRequest.post(url)
            .header(HEADER_SECRET, controlSecret)
            .contentType("application/json")
            .body(json)
            .timeout(TIMEOUT_MILLIS)
            .execute()) {
            String text = response.body();
            if (!response.isOk()) {
                lastError.set("节点返回 HTTP " + response.getStatus() + "：" + StrUtil.subPre(text, 200));
                log.warn("指令下发失败：{} {} -> {}", describe(node), path, lastError.get());
                return false;
            }
            // 约定执行端返回 {"success":true}；返回非 JSON 时按 HTTP 2xx 视为成功，避免因为格式细节互相扯皮
            if (StrUtil.isNotBlank(text) && JSONUtil.isTypeJSONObject(text)) {
                JSONObject result = JSONUtil.parseObj(text);
                if (Boolean.FALSE.equals(result.getBool("success"))) {
                    lastError.set(StrUtil.blankToDefault(result.getStr("message"), "执行端返回失败"));
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            lastError.set("指令下发异常：" + e.getMessage());
            log.warn("指令下发异常：{} {} -> {}", describe(node), path, e.getMessage(), e);
            return false;
        }
    }

    /**
     * 拼执行端基地址
     *
     * @param node 节点
     * @return http://ip:port
     */
    private String baseUrl(FrameNode node) {
        return "http://" + node.getHostIp() + ":" + node.getHostPort();
    }

    /**
     * 逗号分隔的订阅清单转列表
     *
     * @param text 清单串
     * @return 列表，空串返回空列表
     */
    public static List<String> splitTopics(String text) {
        if (StrUtil.isBlank(text)) {
            return List.of();
        }
        return java.util.Arrays.stream(text.split("[,，;；\\s]+"))
            .map(String::trim)
            .filter(item -> !item.isEmpty())
            .distinct()
            .toList();
    }

    /**
     * 日志用的节点描述
     * <p>
     * 编码优先、名称为备，再带上地址端口：排障时先按编码对日志、再按地址确认打得通打不通。
     *
     * @param node 节点
     * @return 描述串
     */
    private String describe(FrameNode node) {
        if (node == null) {
            return "node=null";
        }
        return "node=" + StrUtil.blankToDefault(node.getNodeCode(), node.getNodeName())
            + "@" + node.getHostIp() + ":" + node.getHostPort();
    }
}
