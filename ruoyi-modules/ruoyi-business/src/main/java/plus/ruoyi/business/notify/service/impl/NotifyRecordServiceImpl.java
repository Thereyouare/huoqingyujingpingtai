package plus.ruoyi.business.notify.service.impl;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.notify.dao.INotifyRecordDao;
import plus.ruoyi.business.notify.domain.NotifyRecord;
import plus.ruoyi.business.notify.domain.bo.NotifyRecordBo;
import plus.ruoyi.business.notify.domain.vo.NotifyRecordVo;
import plus.ruoyi.business.notify.enums.NotifyChannelTypeEnum;
import plus.ruoyi.business.notify.enums.NotifyEventTypeEnum;
import plus.ruoyi.business.notify.enums.NotifySendStatusEnum;
import plus.ruoyi.business.notify.service.INotifyDispatchService;
import plus.ruoyi.business.notify.service.INotifyRecordService;
import plus.ruoyi.business.workorder.dao.IAlarmTicketDao;
import plus.ruoyi.business.workorder.domain.AlarmTicket;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.ArrayList;
import java.util.List;

/**
 * 通知发送记录服务实现。
 * <p>
 * 这个类管的是「发过什么、发给谁、发成没发成」——派发服务写记录，本服务负责把记录查出来给人看，
 * 并在发送失败时提供人工重发。记录只能由系统产生，页面不提供新增与修改入口。
 * <p>
 * 一条记录对应「一次告警 × 一个渠道」：同一告警换渠道重发会新增一行，同一渠道重发则更新原来那一行。
 * 重发允许覆盖原来的失败结论，这样同一条记录始终反映该渠道最后一次的真实结果。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotifyRecordServiceImpl implements INotifyRecordService {

    private final INotifyRecordDao notifyRecordDao;
    private final IAlarmTicketDao alarmTicketDao;
    private final INotifyDispatchService notifyDispatchService;

    /**
     * 分页查询发送记录，页面按发送时间倒序。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 带类型中文名与可重发标记的记录分页结果
     */
    @Override
    public PageResult<NotifyRecordVo> page(NotifyRecordBo bo, PageQuery pageQuery) {
        PageResult<NotifyRecordVo> result = notifyRecordDao.page(notifyRecordDao.buildQueryWrapper(bo), pageQuery)
            .convert(NotifyRecordVo.class);
        result.getRecords().forEach(this::fillDerived);
        return result;
    }

    /**
     * 查询记录详情。
     *
     * @param id 记录主键
     * @return 记录视图对象；不存在时返回 null
     */
    @Override
    public NotifyRecordVo get(Long id) {
        NotifyRecordVo vo = MapstructUtils.convert(notifyRecordDao.getById(id), NotifyRecordVo.class);
        fillDerived(vo);
        return vo;
    }

    /**
     * 重发一条失败记录。
     * <p>
     * 只允许对「失败」状态的记录重发；事件类型目前只有火情告警支持重发，
     * 因为重发需要能找回原始告警内容，而其它事件没有对应的业务对象。
     * 重发时绕过去重窗口强制发一次，否则刚失败的记录会被窗口挡住，永远发不出去。
     * <p>
     * 结果以重新读到的记录状态为准：发送过程不抛异常，成功与否只体现在写回的状态列上。
     *
     * @param id 记录主键
     * @return 给页面的结果说明，成功为「重发成功」，失败带失败原因
     * @throws ServiceException 记录不存在、状态不允许重发、事件类型不支持或原告警已不存在
     */
    @Override
    public String resend(Long id) {
        NotifyRecord record = notifyRecordDao.getById(id);
        if (record == null) {
            throw ServiceException.of("发送记录不存在");
        }
        if (!NotifySendStatusEnum.canResend(record.getSendStatus())) {
            throw ServiceException.of("该记录当前状态为「" + NotifySendStatusEnum.labelOf(record.getSendStatus())
                + "」，无需重发");
        }
        NotifyEventTypeEnum eventType = NotifyEventTypeEnum.of(record.getEventType());
        if (eventType != NotifyEventTypeEnum.ALARM) {
            throw ServiceException.of("该事件类型暂不支持重发：" + NotifyEventTypeEnum.labelOf(record.getEventType()));
        }
        AlarmTicket ticket = alarmTicketDao.getById(record.getBizId());
        if (ticket == null) {
            throw ServiceException.of("关联告警已不存在，无法重发");
        }
        notifyDispatchService.dispatchSingleChannel(ticket, record, true);
        // 重发结果写在原记录上，这里重新读一次给出准确答复
        NotifyRecord latest = notifyRecordDao.getById(id);
        boolean success = latest != null && NotifySendStatusEnum.isSuccess(latest.getSendStatus());
        return success ? "重发成功" : "重发失败："
            + StrUtil.blankToDefault(latest == null ? null : latest.getFailReason(), "渠道未接受本次通知");
    }

    /**
     * 导出用列表。
     * <p>
     * 导出只覆盖火情告警事件：其它事件类型没有对外导出价值，也避免把无关记录一起带走。
     * 事件类型由服务端强制覆盖，前端即便传了别的值也不会生效。
     *
     * @param bo 查询条件
     * @return 记录列表
     */
    @Override
    public List<NotifyRecordVo> listForExport(NotifyRecordBo bo) {
        // 导出只覆盖火情告警事件
        bo.setEventType(NotifyEventTypeEnum.ALARM.getCode());
        List<NotifyRecord> list = notifyRecordDao.list(notifyRecordDao.buildQueryWrapper(bo));
        List<NotifyRecordVo> vos = new ArrayList<>();
        for (NotifyRecord record : list) {
            NotifyRecordVo vo = MapstructUtils.convert(record, NotifyRecordVo.class);
            fillDerived(vo);
            vos.add(vo);
        }
        return vos;
    }

    /**
     * 填充派生字段：事件类型/渠道类型/发送状态的中文名与「可重发」标记。
     *
     * @param vo 记录视图对象
     */
    private void fillDerived(NotifyRecordVo vo) {
        if (vo == null) {
            return;
        }
        vo.setEventTypeName(NotifyEventTypeEnum.labelOf(vo.getEventType()));
        vo.setChannelTypeName(NotifyChannelTypeEnum.labelOf(vo.getChannelType()));
        vo.setSendStatusName(NotifySendStatusEnum.labelOf(vo.getSendStatus()));
        vo.setCanResend(NotifySendStatusEnum.canResend(vo.getSendStatus()));
    }
}
