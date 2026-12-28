package plus.ruoyi.business.duty.service.impl;

import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.duty.dao.IDutyHandoverDao;
import plus.ruoyi.business.duty.domain.DutyHandover;
import plus.ruoyi.business.duty.domain.bo.DutyHandoverBo;
import plus.ruoyi.business.duty.domain.bo.DutyRecordBo;
import plus.ruoyi.business.duty.domain.vo.DutyHandoverVo;
import plus.ruoyi.business.duty.domain.vo.DutyRecordVo;
import plus.ruoyi.business.duty.domain.vo.DutyScheduleVo;
import plus.ruoyi.business.duty.service.IDutyRecordService;
import plus.ruoyi.business.duty.service.IDutyScheduleService;
import plus.ruoyi.business.workorder.dao.IAlarmTicketDao;
import plus.ruoyi.business.workorder.domain.AlarmTicket;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;
import plus.ruoyi.common.satoken.utils.LoginHelper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 值班记录服务实现
 * <p>
 * 值班记录 = 排班投影（记录人员/区域/班次/实际起止时间） + 值班期间复核统计
 * （该区域该时段内被复核的告警：确认数/误报数/平均响应时长），实时聚合不落表；
 * 交接班记录落表 b_duty_handover，交班人必须是该排班的主/备值班人员。
 *
 * @author panchuang
 * @date 2026-09-14
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DutyRecordServiceImpl implements IDutyRecordService {

    /** 已完成复核的告警状态：1已确认 2误报 3已派单 4已关闭 */
    private static final List<String> AUDITED_STATUSES = List.of("1", "2", "3", "4");
    private static final String STATUS_FALSE = "2";

    private final IDutyScheduleService dutyScheduleService;
    private final IDutyHandoverDao dutyHandoverDao;
    private final IAlarmTicketDao alarmTicketDao;

    /**
     * 分页查询值班记录。
     */
    @Override
    public PageResult<DutyRecordVo> page(DutyRecordBo bo, PageQuery pageQuery) {
        List<DutyRecordVo> records = listRecords(bo);
        int total = records.size();
        int start = Math.max(0, (pageQuery.getPageNum() - 1) * pageQuery.getPageSize());
        int end = Math.min(total, start + pageQuery.getPageSize());
        List<DutyRecordVo> pageRecords = start < total ? records.subList(start, end) : List.of();
        return new PageResult<>(pageRecords, total);
    }

    /**
     * 查询值班记录详情（含交接班记录）。
     */
    @Override
    public DutyRecordVo get(Long scheduleId) {
        DutyScheduleVo schedule = dutyScheduleService.get(scheduleId);
        if (schedule == null) {
            throw ServiceException.of("排班记录不存在");
        }
        DutyRecordVo vo = toRecordVo(schedule);
        fillAuditStatistics(List.of(vo), List.of(schedule));
        List<DutyHandover> handovers = dutyHandoverDao.listByScheduleId(scheduleId);
        vo.setHandovers(handovers.stream().map(this::toHandoverVo).toList());
        vo.setHandoverCount(handovers.size());
        return vo;
    }

    /**
     * 查询值班记录列表（导出用，不分页）。
     */
    @Override
    public List<DutyRecordVo> listForExport(DutyRecordBo bo) {
        return listRecords(bo);
    }

    /**
     * 登记交接班：校验当前用户为该排班主/备值班人员后落表。
     */
    @Override
    public Long addHandover(DutyHandoverBo bo) {
        DutyScheduleVo schedule = dutyScheduleService.get(bo.getScheduleId());
        if (schedule == null) {
            throw ServiceException.of("排班记录不存在");
        }
        Long userId = LoginHelper.getUserId();
        if (!userId.equals(schedule.getPrimaryUserId()) && !userId.equals(schedule.getBackupUserId())) {
            throw ServiceException.of("仅该班次的主/备值班人员可登记交接班");
        }
        DutyHandover handover = MapstructUtils.convert(bo, DutyHandover.class);
        handover.setAreaId(schedule.getAreaId());
        handover.setAreaName(schedule.getAreaName());
        handover.setDutyDate(schedule.getDutyDate());
        handover.setShiftId(schedule.getShiftId());
        handover.setShiftName(schedule.getShiftName());
        handover.setFromUserId(userId);
        handover.setFromUserName(LoginHelper.getLoginUser().getNickName());
        dutyHandoverDao.insert(handover);
        log.info("【值班记录】交接班登记：scheduleId={} 区域={} 交班人={}",
            bo.getScheduleId(), schedule.getAreaName(), handover.getFromUserName());
        return handover.getId();
    }

    /**
     * 构建值班记录列表：排班 → 记录，填充复核统计与交接次数，日期倒序。
     */
    private List<DutyRecordVo> listRecords(DutyRecordBo bo) {
        LocalDate begin = bo.getBeginDutyDate();
        LocalDate end = bo.getEndDutyDate();
        if (begin == null && end == null) {
            // 默认查询最近7天
            end = LocalDate.now();
            begin = end.minusDays(6);
        }
        List<DutyScheduleVo> schedules = dutyScheduleService.listByDateRange(begin, end, bo.getAreaId());

        // 人员姓名过滤
        if (StringUtils.isNotBlank(bo.getUserName())) {
            String name = bo.getUserName();
            schedules = schedules.stream()
                .filter(s -> (s.getPrimaryUserName() != null && s.getPrimaryUserName().contains(name))
                    || (s.getBackupUserName() != null && s.getBackupUserName().contains(name)))
                .toList();
        }
        if (schedules.isEmpty()) {
            return List.of();
        }

        List<DutyRecordVo> records = schedules.stream().map(this::toRecordVo).toList();
        fillAuditStatistics(records, schedules);

        // 交接次数
        Set<Long> scheduleIds = schedules.stream().map(DutyScheduleVo::getId).collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, Long> handoverCountMap = dutyHandoverDao.listByScheduleIds(scheduleIds).stream()
            .collect(Collectors.groupingBy(DutyHandover::getScheduleId, Collectors.counting()));
        records.forEach(r -> r.setHandoverCount(handoverCountMap.getOrDefault(r.getScheduleId(), 0L).intValue()));

        // 日期倒序，同级按班次开始时间倒序（可变列表，Stream.toList() 不可排序）
        List<DutyRecordVo> sortable = new ArrayList<>(records);
        sortable.sort(Comparator.comparing(DutyRecordVo::getDutyDate).reversed()
            .thenComparing(Comparator.comparing((DutyRecordVo r) -> LocalTime.parse(r.getStartTime())).reversed()));
        return sortable;
    }

    /**
     * 填充值班期间复核统计：该区域该时段内被复核的告警，按排班时段归类统计。
     */
    private void fillAuditStatistics(List<DutyRecordVo> records, List<DutyScheduleVo> schedules) {
        // 全部涉及区域与时间范围
        Set<Long> areaIds = schedules.stream().map(DutyScheduleVo::getAreaId).collect(Collectors.toCollection(LinkedHashSet::new));
        LocalDateTime minStart = null;
        LocalDateTime maxEnd = null;
        for (DutyScheduleVo s : schedules) {
            LocalDateTime start = shiftStart(s);
            LocalDateTime end = shiftEnd(s);
            if (minStart == null || start.isBefore(minStart)) {
                minStart = start;
            }
            if (maxEnd == null || end.isAfter(maxEnd)) {
                maxEnd = end;
            }
        }
        if (minStart == null || !minStart.isBefore(maxEnd)) {
            return;
        }

        // 查询时间范围内该区域集合的已复核告警（demo 数据量一次查询内存归类）
        List<AlarmTicket> alarms = alarmTicketDao.list(PlusLambdaQuery.of(AlarmTicket.class)
            .in(AlarmTicket::getRouteAreaId, areaIds)
            .isNotNull(AlarmTicket::getAuditTime)
            .between(AlarmTicket::getAuditTime, toDate(minStart), toDate(maxEnd))
            .in(AlarmTicket::getStatus, AUDITED_STATUSES));
        if (CollUtil.isEmpty(alarms)) {
            return;
        }

        // 归类到各排班时段
        for (int i = 0; i < records.size(); i++) {
            DutyRecordVo record = records.get(i);
            DutyScheduleVo schedule = schedules.get(i);
            LocalDateTime start = shiftStart(schedule);
            LocalDateTime end = shiftEnd(schedule);
            int confirmed = 0;
            int falseCount = 0;
            long responseSum = 0;
            for (AlarmTicket alarm : alarms) {
                LocalDateTime auditTime = toLocalDateTime(alarm.getAuditTime());
                if (schedule.getAreaId().equals(alarm.getRouteAreaId())
                    && !auditTime.isBefore(start) && auditTime.isBefore(end)) {
                    if (STATUS_FALSE.equals(alarm.getStatus())) {
                        falseCount++;
                    } else {
                        confirmed++;
                    }
                    if (alarm.getAlarmTime() != null) {
                        long minutes = java.time.Duration.between(toLocalDateTime(alarm.getAlarmTime()), auditTime).toMinutes();
                        responseSum += Math.max(0, minutes);
                    }
                }
            }
            int total = confirmed + falseCount;
            record.setConfirmedCount(confirmed);
            record.setFalseCount(falseCount);
            record.setAvgResponseMinutes(total > 0 ? responseSum / total : 0L);
        }
    }

    /**
     * 排班 → 值班记录投影（不含统计）。
     */
    private DutyRecordVo toRecordVo(DutyScheduleVo s) {
        DutyRecordVo vo = new DutyRecordVo();
        vo.setScheduleId(s.getId());
        vo.setAreaId(s.getAreaId());
        vo.setAreaName(s.getAreaName());
        vo.setDutyDate(s.getDutyDate());
        vo.setShiftId(s.getShiftId());
        vo.setShiftName(s.getShiftName());
        vo.setStartTime(s.getStartTime());
        vo.setEndTime(s.getEndTime());
        vo.setCrossDay(s.getCrossDay());
        vo.setPrimaryUserName(s.getPrimaryUserName());
        vo.setBackupUserName(s.getBackupUserName());
        vo.setConfirmedCount(0);
        vo.setFalseCount(0);
        vo.setAvgResponseMinutes(0L);
        vo.setHandoverCount(0);
        return vo;
    }

    /**
     * 交接记录实体 → 视图。
     */
    private DutyHandoverVo toHandoverVo(DutyHandover h) {
        DutyHandoverVo vo = new DutyHandoverVo();
        vo.setId(h.getId());
        vo.setScheduleId(h.getScheduleId());
        vo.setAreaName(h.getAreaName());
        vo.setDutyDate(h.getDutyDate());
        vo.setShiftName(h.getShiftName());
        vo.setFromUserName(h.getFromUserName());
        vo.setHandoverRemark(h.getHandoverRemark());
        vo.setCreateTime(h.getCreateTime() == null ? null : toLocalDateTime(h.getCreateTime()));
        return vo;
    }

    /** 排班实际开始时间：值班日期 + 班次开始时间 */
    private LocalDateTime shiftStart(DutyScheduleVo s) {
        return s.getDutyDate().atTime(LocalTime.parse(s.getStartTime()));
    }

    /** 排班实际结束时间：跨天则次日 */
    private LocalDateTime shiftEnd(DutyScheduleVo s) {
        LocalDate endDate = Integer.valueOf(1).equals(s.getCrossDay()) ? s.getDutyDate().plusDays(1) : s.getDutyDate();
        return endDate.atTime(LocalTime.parse(s.getEndTime()));
    }

    private LocalDateTime toLocalDateTime(Date date) {
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    private Date toDate(LocalDateTime dateTime) {
        return Date.from(dateTime.atZone(ZoneId.systemDefault()).toInstant());
    }
}
