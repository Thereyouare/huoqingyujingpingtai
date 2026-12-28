package plus.ruoyi.business.framestrategy.support;

import cn.hutool.http.HttpRequest;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * SnailJob 任务触发周期读取器
 * <p>
 * 调度触发周期的唯一真相在 SnailJob 控制台（需求提出人在控制台改周期），
 * 控制面不落库、不写死；页面要展示「调度周期」时，由本读取器实时调 SnailJob 服务端
 * OpenApi（GET /api/job/detail/id）取该任务的真实触发周期，换算成秒返回。
 * <p>
 * 能力边界：只读触发周期，不改任务、不触发任务；任何失败（未配置 / 网络不通 / 非
 * 固定间隔类型）都返回 null，调用方按「读不到」处理——绝不回退到写死值，否则双轨又回来了。
 *
 */
@Slf4j
@Component
public class FrameScheduleJobApiClient {

    /** SnailJob 触发类型：固定时间间隔（triggerInterval 为秒数字符串） */
    private static final int TRIGGER_TYPE_SCHEDULED_TIME = 2;

    /** OpenApi 鉴权与定位头：命名空间 */
    private static final String HEADER_NAMESPACE = "namespace-id";

    /** OpenApi 鉴权与定位头：分组名 */
    private static final String HEADER_GROUP_NAME = "group-name";

    /** OpenApi 鉴权与定位头：接入令牌 */
    private static final String HEADER_TOKEN = "token";

    /** SnailJob 服务端 OpenApi 基础地址（含上下文路径，如 http://127.0.0.1:8800/snail-job）；为空表示不读取 */
    @Value("${frame.schedule.snailjob-api-url:}")
    private String apiUrl;

    /** SnailJob 抽帧调度任务的 job id（控制台任务列表可见）；为空或 0 表示不读取 */
    @Value("${frame.schedule.snailjob-job-id:0}")
    private long jobId;

    /** 命名空间（复用客户端接入配置） */
    @Value("${snail-job.namespace:}")
    private String namespace;

    /** 分组名（复用客户端接入配置） */
    @Value("${snail-job.group:}")
    private String group;

    /** 接入令牌（复用客户端接入配置） */
    @Value("${snail-job.token:}")
    private String token;

    /**
     * 读取调度任务的真实触发周期（秒）
     * <p>
     * 只读、无副作用。未配置 API 地址或 job id、网络失败、任务非「固定时间间隔」类型时
     * 返回 null；调用方不得以任何写死值兜底。
     *
     * @return 触发周期秒数，读不到返回 null
     */
    public Integer getTriggerPeriodSeconds() {
        if (apiUrl.isBlank() || jobId <= 0) {
            return null;
        }
        try {
            String body = HttpRequest.get(apiUrl + "/api/job/detail/id?id=" + jobId)
                .header(HEADER_NAMESPACE, namespace)
                .header(HEADER_GROUP_NAME, group)
                .header(HEADER_TOKEN, token)
                .timeout(3000)
                .execute()
                .body();
            JSONObject json = JSONUtil.parseObj(body);
            if (json.getInt("status", -1) != 200) {
                log.warn("SnailJob OpenApi 返回非成功状态，无法读取触发周期：jobId={} status={}", jobId, json.getInt("status"));
                return null;
            }
            JSONObject job = json.getJSONObject("data");
            if (job == null) {
                log.warn("SnailJob OpenApi 未返回任务数据：jobId={}", jobId);
                return null;
            }
            Integer type = job.getInt("triggerType");
            if (type == null || type != TRIGGER_TYPE_SCHEDULED_TIME) {
                log.warn("调度任务不是固定时间间隔类型，无法换算成秒：jobId={} triggerType={}", jobId, type);
                return null;
            }
            return parseIntervalSeconds(job.getStr("triggerInterval"));
        } catch (Exception e) {
            log.warn("读取 SnailJob 触发周期失败：jobId={}", jobId, e);
            return null;
        }
    }

    /**
     * 把触发间隔字符串换算成秒
     * <p>
     * 固定间隔类型的 triggerInterval 是秒数字符串；兼容带时间单位后缀的写法（S/M/H/D/W）。
     * 解析不了返回 null，不猜测默认值。
     */
    private Integer parseIntervalSeconds(String interval) {
        if (interval == null || interval.isBlank()) {
            return null;
        }
        String value = interval.trim();
        char unit = value.charAt(value.length() - 1);
        if (Character.isDigit(unit)) {
            return Integer.valueOf(value);
        }
        long number = Long.parseLong(value.substring(0, value.length() - 1));
        return switch (Character.toUpperCase(unit)) {
            case 'S' -> (int) number;
            case 'M' -> Math.toIntExact(number * 60);
            case 'H' -> Math.toIntExact(number * 3600);
            case 'D' -> Math.toIntExact(number * 86400);
            case 'W' -> Math.toIntExact(number * 604800);
            default -> null;
        };
    }
}
