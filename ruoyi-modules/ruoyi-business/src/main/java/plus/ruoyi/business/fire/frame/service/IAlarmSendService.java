package plus.ruoyi.business.fire.frame.service;

import plus.ruoyi.business.fire.frame.domain.AlarmInfo;

/**
 * 告警发送服务接口（预留）
 * <p>
 * 告警中心由其他同事开发，此处仅定义接口契约。
 * 告警中心代码合入后，实现此接口对接告警发送逻辑。
 *
 * @author fire
 */
public interface IAlarmSendService {

    /**
     * 发送告警
     *
     * @param alarmInfo 告警信息
     * @return 是否发送成功
     */
    boolean sendAlarm(AlarmInfo alarmInfo);
}
