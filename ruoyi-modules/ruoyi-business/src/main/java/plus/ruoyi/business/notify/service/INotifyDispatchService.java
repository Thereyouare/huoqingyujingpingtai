package plus.ruoyi.business.notify.service;

import plus.ruoyi.business.notify.domain.NotifyRecord;
import plus.ruoyi.business.workorder.domain.AlarmTicket;

/**
 * 通知派发服务接口
 *
 */
public interface INotifyDispatchService {

    /**
     * 告警生成时按「告警规则指定渠道 + 渠道降级顺序」派发通知。
     * <p>
     * 逐个渠道尝试，成功即停（同一个人不应收到多条重复通知）；
     * 渠道参数不齐或发送失败时记一条失败记录并继续尝试下一个渠道。
     *
     * @param ticket 告警记录，必须带 matchRuleId 与 groupId
     */
    void dispatchOnAlarmCreate(AlarmTicket ticket);

    /**
     * 按指定记录重发单个渠道。
     *
     * @param ticket       关联告警，重发需要重建通知内容
     * @param record       原通知记录
     * @param ignoreDedup  是否忽略去重窗口（人工重发为 true）
     */
    void dispatchSingleChannel(AlarmTicket ticket, NotifyRecord record, boolean ignoreDedup);
}
