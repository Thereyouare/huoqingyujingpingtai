package plus.ruoyi.business.workorder.service.impl;

import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import plus.ruoyi.business.device.dao.IDeviceGroupItemDao;
import plus.ruoyi.business.device.dao.IDeviceInfoDao;
import plus.ruoyi.business.device.domain.DeviceGroupItem;
import plus.ruoyi.business.device.domain.DeviceInfo;
import plus.ruoyi.business.duty.dao.IDutyAreaDao;
import plus.ruoyi.business.duty.dao.IDutyAreaGroupDao;
import plus.ruoyi.business.duty.domain.DutyArea;
import plus.ruoyi.business.duty.domain.DutyAreaGroup;
import plus.ruoyi.business.duty.domain.vo.CurrentDutyVo;
import plus.ruoyi.business.duty.service.IDutyScheduleService;
import plus.ruoyi.business.workorder.dao.IAlarmTicketDao;
import plus.ruoyi.business.workorder.domain.AlarmTicket;
import plus.ruoyi.business.workorder.enums.AlarmTicketStatusEnum;
import plus.ruoyi.business.workorder.service.IAlarmRouteService;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.DateUtils;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;
import plus.ruoyi.common.satoken.utils.LoginHelper;

import java.util.List;

/**
 * 告警复核路由服务实现
 * <p>
 * 解决的是「新告警该落到谁头上」：按 设备 → 分组 → 值班区域 → 当前班次 的顺序找到当班人，
 * 把结果写回告警的路由字段。链路任何一环断了（无通道编码、设备未分组、区域未启用、当班无人），
 * 告警都不会被丢掉，而是留在公共池由在岗人员手工认领。
 * <p>
 * 路由失败也绝不阻断告警生成：告警本身已经入库，路由只是「预先指定复核人」这一步的便利。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlarmRouteServiceImpl implements IAlarmRouteService {

    /** 值班区域状态：1启用（DutyAreaServiceImpl.changeStatus 约定 0禁用 1启用） */
    private static final Integer AREA_STATUS_ENABLED = 1;

    private final IAlarmTicketDao alarmTicketDao;
    private final IDeviceInfoDao deviceInfoDao;
    private final IDeviceGroupItemDao deviceGroupItemDao;
    private final IDutyAreaGroupDao dutyAreaGroupDao;
    private final IDutyAreaDao dutyAreaDao;
    private final IDutyScheduleService dutyScheduleService;

    /**
     * 告警路由到当前值班人员
     * <p>
     * 链路：通道编码 → 设备 → 设备分组 → 绑定的启用值班区域 → 当前班次在岗人员。
     * 通道编码即设备编码，这是告警与设备之间唯一的关联纽带。
     * <p>
     * 整段包在 try/catch 里、每一步失败都只打日志不抛异常：告警入库在前、路由在后，
     * 路由出错时告警已经存在，抛异常会让调用方误以为告警没生成。
     * 主值班优先、备用值班兜底，两者都空视为无人值班，留给公共池。
     *
     * @param ticket 已入库的告警，路由结果会回写到该记录
     */
    @Override
    public void routeOnCreate(AlarmTicket ticket) {
        try {
            // 1. 通道编码 → 设备（通道编码与设备编码是同一套编码）
            if (StringUtils.isBlank(ticket.getChannelCode())) {
                log.info("【告警路由】告警无通道编码，直接进公共池：ticketNo={}", ticket.getTicketNo());
                return;
            }
            List<DeviceInfo> devices = deviceInfoDao.list(
                PlusLambdaQuery.of(DeviceInfo.class)
                    .eq(DeviceInfo::getDeviceId, ticket.getChannelCode()));
            DeviceInfo device = CollUtil.isEmpty(devices) ? null : devices.get(0);
            if (device == null) {
                log.info("【告警路由】通道编码未匹配到设备，直接进公共池：ticketNo={} channelCode={}",
                    ticket.getTicketNo(), ticket.getChannelCode());
                return;
            }

            // 2. 设备 → 所在分组
            List<DeviceGroupItem> items = deviceGroupItemDao.listByDeviceId(device.getId());
            if (CollUtil.isEmpty(items)) {
                log.info("【告警路由】设备未加入任何分组，直接进公共池：ticketNo={} deviceId={}",
                    ticket.getTicketNo(), device.getId());
                return;
            }

            // 3. 分组 → 绑定的启用值班区域（一个分组只归属一个区域，取第一条启用记录）
            List<Long> groupIds = items.stream().map(DeviceGroupItem::getGroupId).distinct().toList();
            List<DutyAreaGroup> bindings = dutyAreaGroupDao.listByGroupIds(groupIds);
            DutyArea targetArea = null;
            for (DutyAreaGroup binding : bindings) {
                DutyArea area = dutyAreaDao.getById(binding.getAreaId());
                if (area != null && AREA_STATUS_ENABLED.equals(area.getAreaStatus())) {
                    targetArea = area;
                    break;
                }
            }
            if (targetArea == null) {
                log.info("【告警路由】设备分组未绑定启用的值班区域，直接进公共池：ticketNo={} groupIds={}",
                    ticket.getTicketNo(), groupIds);
                return;
            }

            // 4. 区域 → 当前班次在岗人员（主优先、备次之）
            List<CurrentDutyVo> dutyList = dutyScheduleService.getCurrentDuty(targetArea.getId());
            CurrentDutyVo current = dutyList.stream()
                .filter(d -> d.getPrimaryUserId() != null || d.getBackupUserId() != null)
                .findFirst().orElse(null);
            if (current == null) {
                log.info("【告警路由】值班区域当前班次无在岗人员，直接进公共池：ticketNo={} areaId={}",
                    ticket.getTicketNo(), targetArea.getId());
                return;
            }
            Long dutyUserId = current.getPrimaryUserId() != null ? current.getPrimaryUserId() : current.getBackupUserId();
            String dutyUserName = current.getPrimaryUserId() != null ? current.getPrimaryUserName() : current.getBackupUserName();

            // 5. 回写路由字段
            AlarmTicket update = new AlarmTicket();
            update.setId(ticket.getId());
            update.setRouteAreaId(targetArea.getId());
            update.setRouteAreaName(targetArea.getAreaName());
            update.setRouteUserId(dutyUserId);
            update.setRouteUserName(dutyUserName);
            update.setRouteTime(DateUtils.getNowDate());
            alarmTicketDao.updateById(update);
            log.info("【告警路由】路由成功：ticketNo={} 区域={} 值班人员={}",
                ticket.getTicketNo(), targetArea.getAreaName(), dutyUserName);
        } catch (Exception e) {
            log.error("【告警路由】路由失败，告警进入公共池兜底：ticketNo={}", ticket.getTicketNo(), e);
        }
    }

    /**
     * 认领公共池告警
     * <p>
     * 三道前置条件：待复核、无人认领、认领人在岗。前两条避免两个人同时处理同一张告警，
     * 第三条保证「没值班的人翻到这张告警也不能拿走」，与路由的派单口径保持一致。
     *
     * @param ticketId 告警主键
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int claimFromPool(Long ticketId) {
        AlarmTicket ticket = alarmTicketDao.getById(ticketId);
        if (ticket == null) {
            throw ServiceException.of("告警不存在");
        }
        if (!AlarmTicketStatusEnum.PENDING_REVIEW.getCode().equals(ticket.getStatus())) {
            throw ServiceException.of("告警不是待复核状态，无需认领");
        }
        if (ticket.getClaimUserId() != null) {
            throw ServiceException.of("告警已被 " + ticket.getClaimUserName() + " 认领");
        }
        if (!isCurrentUserOnDuty()) {
            throw ServiceException.of("仅当前在岗值班人员可认领公共池告警");
        }
        AlarmTicket update = new AlarmTicket();
        update.setId(ticketId);
        update.setClaimUserId(LoginHelper.getUserId());
        update.setClaimUserName(LoginHelper.getLoginUser().getNickName());
        update.setClaimTime(DateUtils.getNowDate());
        int rows = alarmTicketDao.updateById(update);
        log.info("【公共池】告警被认领：ticketNo={} 认领人={}", ticket.getTicketNo(), LoginHelper.getLoginUser().getNickName());
        return rows;
    }

    /**
     * 当前用户是否在岗
     * <p>
     * 判定口径：任一值班区域的当前班次里，主值班或备用值班是本人都算在岗。
     * 不限定区域，是因为需要「能不能处理」这个答案的调用方（认领、口径校验）都只关心人，不关心区域。
     *
     * @return 在岗返回 true，未登录或无班次返回 false
     */
    @Override
    public boolean isCurrentUserOnDuty() {
        Long userId = LoginHelper.getUserId();
        if (userId == null) {
            return false;
        }
        return dutyScheduleService.getCurrentDuty(null).stream()
            .anyMatch(d -> userId.equals(d.getPrimaryUserId()) || userId.equals(d.getBackupUserId()));
    }
}
