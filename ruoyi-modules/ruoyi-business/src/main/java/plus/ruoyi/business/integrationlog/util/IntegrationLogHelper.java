package plus.ruoyi.business.integrationlog.util;

import cn.hutool.core.util.StrUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import plus.ruoyi.business.integrationlog.dao.IIntegrationLogDao;
import plus.ruoyi.business.integrationlog.domain.IntegrationLog;
import plus.ruoyi.common.core.utils.DateUtils;
import plus.ruoyi.common.core.utils.SpringUtils;

import java.util.List;

/**
 * 对接日志埋点工具
 * <p>
 * 静态工具类，各业务调用点在外部接口调用前后埋点；内部捕获全部异常，
 * 埋点失败仅打印错误日志，绝不影响主业务流程。
 * <pre>
 * 使用示例：
 * long start = System.currentTimeMillis();
 * try {
 *     String result = HttpUtil.post(url, body);
 *     IntegrationLogHelper.record(LOG_TYPE_VIDEO_STREAM, "视频云获取实时播放地址", url, DIRECTION_OUTBOUND,
 *         body, respCode, System.currentTimeMillis() - start, true, null, deviceId);
 * } catch (Exception e) {
 *     IntegrationLogHelper.record(LOG_TYPE_VIDEO_STREAM, "视频云获取实时播放地址", url, DIRECTION_OUTBOUND,
 *         body, "EXCEPTION", System.currentTimeMillis() - start, false, e.getMessage(), deviceId);
 * }
 * </pre>
 *
 * @author fire
 */
public class IntegrationLogHelper {

    private static final Logger log = LoggerFactory.getLogger(IntegrationLogHelper.class);

    /** 日志类型：视频平台同步（当前设备手工录入暂无埋点，类型预留） */
    public static final String LOG_TYPE_VIDEO_SYNC = "video_sync";
    /** 日志类型：视频拉流（视频云播放地址获取/媒体直播开启） */
    public static final String LOG_TYPE_VIDEO_STREAM = "video_stream";
    /** 日志类型：AI识别调用 */
    public static final String LOG_TYPE_AI_RECOGNIZE = "ai_recognize";
    /** 日志类型：告警推送（SSE实时广播等） */
    public static final String LOG_TYPE_ALARM_PUSH = "alarm_push";
    /** 日志类型：通知发送（站内/短信/外呼等渠道） */
    public static final String LOG_TYPE_NOTIFY_SEND = "notify_send";

    /** 请求方向：调用方（平台出站调用外部接口） */
    public static final String DIRECTION_OUTBOUND = "outbound";
    /** 请求方向：被调用方（外部系统回调平台） */
    public static final String DIRECTION_INBOUND = "inbound";

    /** 固定的类型展示顺序（监控看板与筛选下拉共用） */
    public static final List<String> LOG_TYPE_ORDER = List.of(
        LOG_TYPE_VIDEO_SYNC, LOG_TYPE_VIDEO_STREAM, LOG_TYPE_AI_RECOGNIZE, LOG_TYPE_ALARM_PUSH, LOG_TYPE_NOTIFY_SEND);

    private IntegrationLogHelper() {
    }

    /**
     * 记录一条对接日志（同步插入，异常吞掉不影响主流程）。
     *
     * @param logType     日志类型
     * @param apiName     接口名称
     * @param apiUrl      接口地址（完整请求URL，站内广播类无URL传null）
     * @param direction   请求方向（outbound/inbound）
     * @param reqSummary  请求参数摘要（超长自动截断到1000）
     * @param respCode    响应状态码（HTTP状态码或业务码，可空）
     * @param respSummary 返回参数摘要（响应体原文，超长自动截断到2000，可空）
     * @param costMs      响应耗时（毫秒，可空）
     * @param success     是否成功
     * @param failReason  失败原因（成功传null，超长自动截断到512）
     * @param bizKey      业务关联键（设备编号/告警编号/通道编码等，可空）
     */
    public static void record(String logType, String apiName, String apiUrl, String direction, String reqSummary,
                              String respCode, String respSummary, Long costMs, boolean success, String failReason, String bizKey) {
        try {
            IntegrationLog entity = new IntegrationLog();
            entity.setLogType(logType);
            entity.setApiName(StrUtil.subPre(apiName, 128));
            entity.setApiUrl(StrUtil.subPre(apiUrl, 512));
            entity.setDirection(StrUtil.blankToDefault(direction, DIRECTION_OUTBOUND));
            entity.setReqSummary(StrUtil.subPre(reqSummary, 1000));
            entity.setRespCode(StrUtil.subPre(respCode, 32));
            entity.setRespSummary(StrUtil.subPre(respSummary, 2000));
            entity.setCostMs(costMs == null ? null : costMs.intValue());
            entity.setSuccess(success ? "1" : "0");
            entity.setFailReason(StrUtil.subPre(failReason, 512));
            entity.setBizKey(StrUtil.subPre(bizKey, 64));
            entity.setCallTime(DateUtils.getNowDate());
            SpringUtils.getBean(IIntegrationLogDao.class).insert(entity);
        } catch (Exception e) {
            log.error("对接日志埋点失败 logType={} apiName={}", logType, apiName, e);
        }
    }

    /**
     * @return 固定顺序的全部日志类型编码
     */
    public static List<String> allLogTypes() {
        return LOG_TYPE_ORDER;
    }
}
