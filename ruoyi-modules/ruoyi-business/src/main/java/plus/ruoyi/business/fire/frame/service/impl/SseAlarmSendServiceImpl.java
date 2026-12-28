package plus.ruoyi.business.fire.frame.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.fire.frame.domain.AlarmInfo;
import plus.ruoyi.business.fire.frame.service.IAlarmSendService;
import plus.ruoyi.business.integrationlog.util.IntegrationLogHelper;
import plus.ruoyi.common.sse.utils.SseMessageUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * 告警发送服务实现 —— 通过 SSE 推送告警到大屏
 * <p>
 * 当 AI 识别到火焰/烟雾且置信度达标时，FrameGrabServiceImpl 调用此服务，
 * 将告警信息以 JSON 格式通过 SSE 广播给所有在线用户（大屏页面监听）。
 *
 * @author fire
 */
@Slf4j
@Service
public class SseAlarmSendServiceImpl implements IAlarmSendService {

    /** SSE 消息类型标识，前端据此区分告警消息 */
    private static final String ALARM_TYPE = "fire_alarm";

    @Override
    public boolean sendAlarm(AlarmInfo alarmInfo) {
        // 对接日志埋点：SSE实时告警广播
        long startMs = System.currentTimeMillis();
        try {
            Map<String, Object> message = new HashMap<>();
            message.put("type", ALARM_TYPE);
            message.put("deviceCode", alarmInfo.getDeviceCode());
            message.put("alarmType", alarmInfo.getAlarmType());
            message.put("confidence", alarmInfo.getConfidence());
            message.put("imageBase64", alarmInfo.getImageBase64());
            message.put("alarmTime", alarmInfo.getAlarmTime() != null
                    ? alarmInfo.getAlarmTime().toString() : null);
            message.put("rtspUrl", alarmInfo.getRtspUrl());

            String json = JSONUtil.toJsonStr(message);
            SseMessageUtils.publishAll(json);

            log.info("告警已通过SSE推送，设备: {}, 类型: {}, 置信度: {}",
                    alarmInfo.getDeviceCode(), alarmInfo.getAlarmType(), alarmInfo.getConfidence());
            IntegrationLogHelper.record(IntegrationLogHelper.LOG_TYPE_ALARM_PUSH, "SSE实时告警广播",
                null, IntegrationLogHelper.DIRECTION_OUTBOUND,
                "deviceCode=" + alarmInfo.getDeviceCode() + ", alarmType=" + alarmInfo.getAlarmType()
                    + ", confidence=" + alarmInfo.getConfidence(),
                null, null, System.currentTimeMillis() - startMs, true, null, alarmInfo.getDeviceCode());
            return true;
        } catch (Exception e) {
            // 失败原因带上异常类型：大屏推送失败常见于连接已断开（IOException）与序列化失败（JSONException），
            // 只记 message 时两者看起来都是「null」，排查无从下手
            String failReason = e.getClass().getSimpleName() + ": " + StrUtil.nullToDefault(e.getMessage(), "");
            log.error("SSE推送告警失败，设备: {}", alarmInfo.getDeviceCode(), e);
            IntegrationLogHelper.record(IntegrationLogHelper.LOG_TYPE_ALARM_PUSH, "SSE实时告警广播",
                null, IntegrationLogHelper.DIRECTION_OUTBOUND,
                "deviceCode=" + alarmInfo.getDeviceCode() + ", alarmType=" + alarmInfo.getAlarmType(),
                "EXCEPTION", null, System.currentTimeMillis() - startMs, false, failReason, alarmInfo.getDeviceCode());
            return false;
        } finally {
            // 广播不占用外部连接，但整段耗时是排查「告警到屏延迟」的唯一依据，成功失败都要留痕
            log.info("SSE告警广播结束，设备: {}, 耗时: {} ms",
                    alarmInfo.getDeviceCode(), System.currentTimeMillis() - startMs);
        }
    }
}
