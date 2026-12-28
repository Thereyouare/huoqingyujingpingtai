package plus.ruoyi.business.notify.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.algorithmgateway.teleai.AiKeyCipher;
import plus.ruoyi.business.device.dao.IDeviceGroupDao;
import plus.ruoyi.business.device.domain.DeviceGroup;
import plus.ruoyi.business.integrationlog.util.IntegrationLogHelper;
import plus.ruoyi.business.notify.NotifyConstants;
import plus.ruoyi.business.notify.dao.INotifyChannelDao;
import plus.ruoyi.business.notify.dao.INotifyRecordDao;
import plus.ruoyi.business.notify.domain.NotifyChannel;
import plus.ruoyi.business.notify.domain.NotifyRecord;
import plus.ruoyi.business.notify.enums.NotifyChannelTypeEnum;
import plus.ruoyi.business.notify.enums.NotifyEventTypeEnum;
import plus.ruoyi.business.notify.enums.NotifySendStatusEnum;
import plus.ruoyi.business.notify.service.INotifyDispatchService;
import plus.ruoyi.business.notify.support.INotifySender;
import plus.ruoyi.business.notify.support.NotifyConfigChecker;
import plus.ruoyi.business.workorder.dao.IAlarmRuleDao;
import plus.ruoyi.business.workorder.domain.AlarmRule;
import plus.ruoyi.business.workorder.domain.AlarmTicket;
import plus.ruoyi.common.satoken.utils.LoginHelper;
import plus.ruoyi.system.core.dao.ISysUserDao;
import plus.ruoyi.system.core.domain.SysUser;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

/**
 * 通知派发服务实现。
 * <p>
 * 负责把一条告警送到人手上，链路上的位置是「告警落库之后、人工复核之前」：告警一旦入库，
 * 这里立刻按告警命中的规则挑渠道发出通知，让值班人员第一时间知道有火情。
 * <p>
 * 派发口径：告警规则指定「哪些渠道可用」，渠道自身的降级顺序决定「先试哪个」。
 * 逐个尝试、成功即停，失败留下一行失败记录继续下一个渠道——
 * 这样同一个人不会因为「渠道全发」而收到多条重复通知，失败也始终可见。
 * <p>
 * 三条规则：
 * <ul>
 *   <li>收件人不由规则指定，而是取告警所属设备分组的负责人；分组没人可配就不发，只记错误日志。</li>
 *   <li>同一告警、同一渠道在规则的去重窗口内已成功发过，就不再重复发。</li>
 *   <li>每次真实调用都落一行通知记录与一条对接日志，重发走「更新原记录」而不是再插一行。</li>
 * </ul>
 * 派发失败不抛异常：通知是旁路，不能因为它让告警落库整体回滚。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotifyDispatchServiceImpl implements INotifyDispatchService {

    /** 通知标题前缀 */
    private static final String TITLE_PREFIX = "火情告警 · ";

    /** 未配置分组负责人时的日志文案 */
    private static final String NO_OWNER_LOG = "设备分组「{}」未配置负责人，本次告警通知未发送：ticketNo={}";

    /** 首次发送次数 */
    private static final int INITIAL_SEND_COUNT = 1;

    /** 单个渠道最多接收的人数（超过则截断，避免一次请求打爆服务商） */
    private static final int MAX_RECEIVER_COUNT = 50;

    private final INotifyChannelDao notifyChannelDao;
    private final INotifyRecordDao notifyRecordDao;
    private final IDeviceGroupDao deviceGroupDao;
    private final ISysUserDao sysUserDao;
    private final IAlarmRuleDao alarmRuleDao;
    private final AiKeyCipher aiKeyCipher;
    private final List<INotifySender> senders;

    /**
     * 告警生成后的首次派发。
     * <p>
     * 按顺序做六件事：确认告警命中过规则 → 取规则上配置的渠道 → 取设备分组负责人当收件人 →
     * 过滤出「启用且参数齐全」的渠道并按降级顺序排序 → 逐个渠道判去重窗口 → 逐个渠道发送，第一个成功即停。
     * <p>
     * 前四步任一不满足都直接返回并记日志，不会发出任何通知：未命中规则的告警不需要通知，
     * 分组没配负责人时系统不知道该通知谁，渠道配得不全则发了也必然失败。
     *
     * @param ticket 刚入库的告警，需要带上匹配规则、设备分组、告警编号等快照字段
     */
    @Override
    public void dispatchOnAlarmCreate(AlarmTicket ticket) {
        if (ticket == null || ticket.getMatchRuleId() == null) {
            log.info("告警未命中规则，无需通知：ticketId={}", ticket == null ? null : ticket.getId());
            return;
        }
        AlarmRule rule = alarmRuleDao.getById(ticket.getMatchRuleId());
        if (rule == null) {
            log.warn("告警命中的规则已不存在，无需通知：ticketId={} ruleId={}", ticket.getId(), ticket.getMatchRuleId());
            return;
        }
        List<Long> channelIds = parseIds(rule.getNotifyChannelIds());
        if (channelIds.isEmpty()) {
            log.info("告警规则未配置触达渠道，无需通知：ruleId={} ticketNo={}", rule.getId(), ticket.getTicketNo());
            return;
        }
        List<SysUser> receivers = resolveGroupOwners(ticket.getGroupId());
        if (receivers.isEmpty()) {
            DeviceGroup group = ticket.getGroupId() == null ? null : deviceGroupDao.getById(ticket.getGroupId());
            log.error(NO_OWNER_LOG, group == null ? "（未归属）" : group.getGroupName(), ticket.getTicketNo());
            return;
        }
        List<NotifyChannel> channels = resolveChannels(channelIds);
        if (channels.isEmpty()) {
            log.warn("告警规则指定的渠道均不可用（停用或参数不齐），本次不发送：ruleId={} ticketNo={}",
                rule.getId(), ticket.getTicketNo());
            return;
        }
        Date now = new Date();
        for (NotifyChannel channel : channels) {
            if (isInDedupWindow(ticket, channel, rule, now)) {
                log.info("命中通知去重窗口，跳过渠道：ticketNo={} channel={}", ticket.getTicketNo(), channel.getChannelName());
                continue;
            }
            boolean success = sendOnce(ticket, channel, receivers, null, false);
            if (success) {
                // 降级顺序的意义就在此：第一个成功的渠道发出去就不再往下试
                return;
            }
        }
    }

    /**
     * 人工重发：按原记录所在的渠道再发一次。
     * <p>
     * 与首次派发的区别是「指哪打哪」：只发指定渠道，不排序、不降级、不再判断规则配置；
     * 成功后会更新原记录（发送次数加一、记录重发时间与重发人）。
     * <p>
     * 这里是给运维兜底用的主动操作，配置缺失一律直接抛错让页面提示，而不是像自动派发那样静默跳过。
     *
     * @param ticket      原通知关联的告警
     * @param record      待重发的通知记录，取其渠道与事件类型
     * @param ignoreDedup 是否忽略去重窗口
     * @throws IllegalArgumentException 告警为空、原渠道已删除、渠道已停用或分组无负责人
     */
    @Override
    public void dispatchSingleChannel(AlarmTicket ticket, NotifyRecord record, boolean ignoreDedup) {
        if (ticket == null) {
            throw new IllegalArgumentException("重发必须关联告警");
        }
        NotifyChannel channel = notifyChannelDao.getById(record.getChannelId());
        if (channel == null) {
            throw new IllegalArgumentException("原通知渠道已删除，无法重发");
        }
        if (channel.getChannelStatus() == null || channel.getChannelStatus() != NotifyConstants.CHANNEL_STATUS_ENABLED) {
            throw new IllegalArgumentException("渠道「" + channel.getChannelName() + "」已停用，请启用后再重发");
        }
        List<SysUser> receivers = resolveGroupOwners(ticket.getGroupId());
        if (receivers.isEmpty()) {
            throw new IllegalArgumentException("设备分组未配置负责人，无法重发通知");
        }
        sendOnce(ticket, channel, receivers, record, ignoreDedup);
    }

    /**
     * 向单个渠道发送一次，并落一条通知记录（或更新原记录）。
     *
     * @param ticket      告警
     * @param channel     渠道
     * @param receivers   接收人
     * @param exists      原记录，非空表示重发
     * @param ignoreDedup 是否忽略去重窗口
     * @return 是否发送成功
     */
    private boolean sendOnce(AlarmTicket ticket, NotifyChannel channel, List<SysUser> receivers,
                             NotifyRecord exists, boolean ignoreDedup) {
        NotifyEventTypeEnum eventType = exists == null
            ? NotifyEventTypeEnum.ALARM : NotifyEventTypeEnum.of(exists.getEventType());
        String title = buildTitle(ticket);
        String content = buildContent(ticket, channel.getChannelType());
        String credential = StrUtil.isBlank(channel.getAppKeyCipher()) ? null : aiKeyCipher.decrypt(channel.getAppKeyCipher());
        INotifySender sender = findSender(channel.getChannelType());
        long start = System.currentTimeMillis();
        boolean success = false;
        String failReason = null;
        try {
            if (sender == null) {
                throw new IllegalStateException("渠道类型「" + channel.getChannelType() + "」没有对应的发送实现");
            }
            success = sender.send(channel, credential, receivers, title, content);
            if (!success) {
                failReason = "服务商未接受本次通知";
            }
        } catch (Exception e) {
            failReason = StrUtil.blankToDefault(e.getMessage(), e.getClass().getSimpleName());
            // 落库只存一句话给页面看，控制台必须带异常类型与完整堆栈
            log.warn("通知发送失败：ticketNo={} channel={} reason={}", ticket.getTicketNo(), channel.getChannelName(), failReason, e);
        }
        long cost = System.currentTimeMillis() - start;
        writeRecord(ticket, channel, receivers, exists, success, failReason, title);
        IntegrationLogHelper.record(IntegrationLogHelper.LOG_TYPE_NOTIFY_SEND,
            "通知发送-" + NotifyChannelTypeEnum.labelOf(channel.getChannelType()),
            extractApiUrl(channel), IntegrationLogHelper.DIRECTION_OUTBOUND,
            "ticketNo=" + ticket.getTicketNo() + " channel=" + channel.getChannelName()
                + " receivers=" + receivers.size(),
            null, success ? "OK" : failReason, cost, success, failReason, ticket.getTicketNo());
        return success;
    }

    /**
     * 写通知记录：新发插入，重发更新原记录。
     *
     * @param ticket     告警
     * @param channel    渠道
     * @param receivers  接收人
     * @param exists     原记录（重发时非空）
     * @param success    是否成功
     * @param failReason 失败原因
     * @param title      标题
     */
    private void writeRecord(AlarmTicket ticket, NotifyChannel channel, List<SysUser> receivers,
                             NotifyRecord exists, boolean success, String failReason, String title) {
        NotifyRecord record = exists == null ? new NotifyRecord() : exists;
        if (exists == null) {
            record.setEventType(NotifyEventTypeEnum.ALARM.getCode());
            record.setBizId(ticket.getId());
            record.setBizNo(ticket.getTicketNo());
            record.setChannelId(channel.getId());
            record.setChannelName(channel.getChannelName());
            record.setChannelType(channel.getChannelType());
            record.setSendCount(INITIAL_SEND_COUNT);
            record.setSendTime(new Date());
            record.setReceiverInfo(buildReceiverInfo(receivers, title));
            record.setDeliverTime(success ? new Date() : null);
        } else {
            record.setChannelName(channel.getChannelName());
            record.setChannelType(channel.getChannelType());
            record.setSendCount((record.getSendCount() == null ? 0 : record.getSendCount()) + 1);
            record.setResendTime(new Date());
            record.setResendUser(LoginHelper.getUserName());
            if (success) {
                record.setDeliverTime(new Date());
            }
        }
        record.setSendStatus((success ? NotifySendStatusEnum.DELIVERED : NotifySendStatusEnum.FAILED).intCode());
        record.setFailReason(success ? null : StrUtil.sub(failReason, 0, 500));
        if (exists == null) {
            notifyRecordDao.insert(record);
        } else {
            notifyRecordDao.updateById(record);
        }
    }

    /**
     * 接收人描述（只存「谁收的」，不存手机号）。
     *
     * @param receivers 接收人
     * @param title     通知标题
     * @return 接收人描述
     */
    private String buildReceiverInfo(List<SysUser> receivers, String title) {
        List<String> names = new ArrayList<>();
        for (SysUser user : limitReceivers(receivers)) {
            names.add(StrUtil.blankToDefault(user.getNickName(), user.getUserName()));
        }
        return StrUtil.sub(title + " → " + String.join("、", names), 0, 500);
    }

    /**
     * 接收人数量裁剪。
     *
     * @param receivers 接收人
     * @return 不超过上限的接收人
     */
    private List<SysUser> limitReceivers(List<SysUser> receivers) {
        if (receivers.size() <= MAX_RECEIVER_COUNT) {
            return receivers;
        }
        log.warn("接收人超过 {} 人，本次只取前 {} 人", MAX_RECEIVER_COUNT, MAX_RECEIVER_COUNT);
        return receivers.subList(0, MAX_RECEIVER_COUNT);
    }

    /**
     * 解析规则里配置的渠道，只保留「启用 + 参数齐全」的，按降级顺序升序。
     *
     * @param channelIds 渠道主键集合
     * @return 可用渠道
     */
    private List<NotifyChannel> resolveChannels(List<Long> channelIds) {
        List<NotifyChannel> list = notifyChannelDao.listByIds(channelIds);
        List<NotifyChannel> available = new ArrayList<>();
        for (NotifyChannel channel : list) {
            if (channel.getChannelStatus() == null || channel.getChannelStatus() != NotifyConstants.CHANNEL_STATUS_ENABLED) {
                log.info("渠道已停用，派发时跳过：channel={}", channel.getChannelName());
                continue;
            }
            INotifySender sender = findSender(channel.getChannelType());
            List<String> missing = sender == null ? List.of("未知渠道类型") : NotifyConfigChecker.missingItems(channel, sender);
            if (!missing.isEmpty()) {
                log.warn("渠道参数不齐，派发时跳过：channel={} {}", channel.getChannelName(),
                    NotifyConfigChecker.describeMissing(missing));
                continue;
            }
            available.add(channel);
        }
        available.sort(Comparator.comparingInt(c -> c.getDegradeOrder() == null ? 0 : c.getDegradeOrder()));
        return available;
    }

    /**
     * 取设备分组负责人。
     *
     * @param groupId 分组主键，可空
     * @return 接收人列表，空表示没有负责人
     */
    private List<SysUser> resolveGroupOwners(Long groupId) {
        if (groupId == null) {
            return new ArrayList<>();
        }
        DeviceGroup group = deviceGroupDao.getById(groupId);
        if (group == null) {
            return new ArrayList<>();
        }
        List<Long> userIds = parseIds(group.getOwnerUserIds());
        if (userIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<SysUser> users = sysUserDao.listByIds(userIds);
        return users == null ? new ArrayList<>() : users;
    }

    /**
     * 是否在去重窗口内（同一告警、同一渠道、窗口内已成功发送过）。
     *
     * @param ticket 告警
     * @param channel 渠道
     * @param rule    告警规则，取去重窗口分钟数
     * @param now     当前时间
     * @return 在窗口内返回 true
     */
    private boolean isInDedupWindow(AlarmTicket ticket, NotifyChannel channel, AlarmRule rule, Date now) {
        if (rule.getDedupWindowMinutes() == null || rule.getDedupWindowMinutes() <= 0) {
            return false;
        }
        Date windowStart = new Date(now.getTime() - rule.getDedupWindowMinutes() * NotifyConstants.MINUTE_MILLIS);
        return notifyRecordDao.existsSuccessSince(NotifyEventTypeEnum.ALARM.getCode(),
            ticket.getId(), channel.getId(), windowStart);
    }

    /**
     * 通知标题。
     *
     * @param ticket 告警
     * @return 标题
     */
    private String buildTitle(AlarmTicket ticket) {
        String region = StrUtil.blankToDefault(ticket.getRegionName(), StrUtil.blankToDefault(ticket.getChannelName(), "未知区域"));
        String result = StrUtil.blankToDefault(ticket.getAlgoResultName(), StrUtil.blankToDefault(ticket.getAlarmType(), "火情"));
        return TITLE_PREFIX + region + " · " + result;
    }

    /**
     * 通知正文。站内消息走 JSON（前端按 type 弹窗），其余渠道走纯文本。
     *
     * @param ticket      告警
     * @param channelType 渠道类型
     * @return 正文
     */
    private String buildContent(AlarmTicket ticket, String channelType) {
        String text = buildPlainContent(ticket);
        if (NotifyChannelTypeEnum.IN_SITE.getCode().equals(channelType)) {
            JSONObject json = JSONUtil.createObj()
                .set("type", NotifyConstants.SSE_NOTIFY_TYPE)
                .set("ticketId", ticket.getId())
                .set("ticketNo", ticket.getTicketNo())
                .set("deviceCode", ticket.getChannelCode())
                .set("algo", ticket.getAlgo())
                .set("algoResultName", ticket.getAlgoResultName())
                .set("groupName", ticket.getGroupName())
                .set("level", ticket.getLevel())
                .set("confidence", ticket.getAiConfidence())
                .set("alarmTime", ticket.getAlarmTime() == null ? null : ticket.getAlarmTime().getTime())
                .set("content", text);
            return json.toString();
        }
        return text;
    }

    /**
     * 纯文本正文（短信/外呼/对讲/推送共用）。
     *
     * @param ticket 告警
     * @return 文本
     */
    private String buildPlainContent(AlarmTicket ticket) {
        StringBuilder sb = new StringBuilder("【火情预警】");
        sb.append(StrUtil.blankToDefault(ticket.getRegionName(), "未知区域"));
        sb.append(" 发现").append(StrUtil.blankToDefault(ticket.getAlgoResultName(),
            StrUtil.blankToDefault(ticket.getAlarmType(), "火情")));
        if (ticket.getAiConfidence() != null) {
            sb.append("，置信度 ").append(round2(ticket.getAiConfidence())).append("%");
        }
        sb.append("。告警编号：").append(StrUtil.blankToDefault(ticket.getTicketNo(), "—"));
        sb.append("，请尽快核实处置。");
        return sb.toString();
    }

    /**
     * 取渠道接口地址，仅用于对接日志。
     *
     * @param channel 渠道
     * @return URL 或 null
     */
    private String extractApiUrl(NotifyChannel channel) {
        if (StrUtil.isBlank(channel.getApiConfig())) {
            return null;
        }
        try {
            return JSONUtil.parseObj(channel.getApiConfig()).getStr("apiUrl");
        } catch (Exception e) {
            // apiConfig 是手工填的 JSON，解析失败说明配置写错了：日志里要能看出是哪条渠道
            log.warn("通知渠道 apiConfig 解析失败，接口地址按空处理：channel={}", channel.getChannelName(), e);
            return null;
        }
    }

    /**
     * 按类型找发送器。
     *
     * @param channelType 渠道类型编码
     * @return 发送器或 null
     */
    private INotifySender findSender(String channelType) {
        NotifyChannelTypeEnum type = NotifyChannelTypeEnum.of(channelType);
        if (type == null) {
            return null;
        }
        for (INotifySender sender : senders) {
            if (sender.type() == type) {
                return sender;
            }
        }
        return null;
    }

    /**
     * 解析逗号分隔的 ID 串。
     *
     * @param csv 逗号串
     * @return ID 列表
     */
    private List<Long> parseIds(String csv) {
        List<Long> ids = new ArrayList<>();
        if (StrUtil.isBlank(csv)) {
            return ids;
        }
        for (String item : csv.split(",")) {
            String trimmed = item.trim();
            if (StrUtil.isBlank(trimmed)) {
                continue;
            }
            try {
                ids.add(Long.parseLong(trimmed));
            } catch (NumberFormatException e) {
                log.warn("ID 串中存在非法项，已忽略：{}", trimmed, e);
            }
        }
        return ids;
    }

    /**
     * 置信度保留两位小数（入参 0~1，展示为百分比）。
     *
     * @param confidence 置信度
     * @return 百分比数值
     */
    private BigDecimal round2(Double confidence) {
        return BigDecimal.valueOf(confidence * 100).setScale(2, RoundingMode.HALF_UP);
    }
}
