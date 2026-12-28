package plus.ruoyi.business.common.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.common.domain.vo.WorkbenchVo;
import plus.ruoyi.business.common.service.IWorkbenchService;
import plus.ruoyi.business.device.dao.IDeviceInfoDao;
import plus.ruoyi.business.device.domain.DeviceInfo;
import plus.ruoyi.business.fire.frame.dao.IFrameGrabRecordDao;
import plus.ruoyi.business.fire.frame.domain.FrameGrabRecord;
import plus.ruoyi.business.workorder.dao.IAlarmTicketDao;
import plus.ruoyi.business.workorder.dao.IWorkOrderDao;
import plus.ruoyi.business.workorder.domain.AlarmTicket;
import plus.ruoyi.business.workorder.domain.WorkOrder;
import plus.ruoyi.common.core.utils.DateUtils;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;
import plus.ruoyi.common.satoken.utils.LoginHelper;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 工作台看板服务实现
 * <p>
 * 数据口径：
 * - 今日告警：按告警时间归日；分级统计 0提示/1一般/2重要/3紧急
 * - 待处理工单：待接单+处理中；超时预警：已过处置时限
 * - 设备在线率：启用且在线 / 设备总数
 * - AI识别调用次数：今日抽帧记录数（抽帧即触发AI识别）
 * - 待复核告警：值班人员优先展示路由/认领给自己的，其次公共池，再按等级与时间排序
 *
 * @author 抓蛙师
 * @date 2026-09-14
 */
@Service
@RequiredArgsConstructor
public class WorkbenchServiceImpl implements IWorkbenchService {

    /** 告警等级：0提示 1一般 2重要 3紧急 */
    private static final String LEVEL_NOTICE = "0";
    private static final String LEVEL_NORMAL = "1";
    private static final String LEVEL_IMPORTANT = "2";
    private static final String LEVEL_URGENT = "3";

    /** 工单状态：0待接单 1处理中 2已完成 3已关闭 */
    private static final String ORDER_STATUS_TODO = "0";
    private static final String ORDER_STATUS_PROCESSING = "1";
    private static final String ORDER_STATUS_FINISHED = "2";
    private static final String ORDER_STATUS_CLOSED = "3";

    /** 告警待复核状态 */
    private static final String TICKET_STATUS_PENDING = "0";

    /** 设备状态：0禁用 1启用；在线状态：0离线 1在线 */
    private static final Integer DEVICE_STATUS_ENABLED = 1;
    private static final Integer DEVICE_ONLINE = 1;

    private final IAlarmTicketDao alarmTicketDao;
    private final IWorkOrderDao workOrderDao;
    private final IDeviceInfoDao deviceInfoDao;
    private final IFrameGrabRecordDao frameGrabRecordDao;

    /**
     * 复核超时时限（分钟），与告警路由公共池判定一致，默认15分钟
     */

    @Override
    public WorkbenchVo getWorkbenchData() {
        Date now = DateUtils.getNowDate();
        Date todayBegin = DateUtil.beginOfDay(now);
        Date weekBegin = DateUtil.beginOfDay(DateUtil.offsetDay(now, -6));

        WorkbenchVo vo = new WorkbenchVo();
        vo.setIndicators(buildIndicators(now, todayBegin));
        vo.setAlarmTrend(buildAlarmTrend(weekBegin));
        vo.setOrderTrend(buildOrderTrend(weekBegin));
        vo.setDeviceStatusPie(buildDevicePie());
        vo.setTodoReviews(buildTodoReviews(now));
        vo.setTodoWorkOrders(buildTodoOrders());
        return vo;
    }

    /**
     * 核心指标卡片
     */
    private WorkbenchVo.Indicators buildIndicators(Date now, Date todayBegin) {
        WorkbenchVo.Indicators ind = new WorkbenchVo.Indicators();

        // 今日告警分级统计
        List<AlarmTicket> todayTickets = alarmTicketDao.list(PlusLambdaQuery.<AlarmTicket>of()
            .select(AlarmTicket::getLevel)
            .ge(AlarmTicket::getAlarmTime, todayBegin));
        Map<String, Long> byLevel = new HashMap<>();
        todayTickets.forEach(t -> byLevel.merge(t.getLevel() == null ? LEVEL_NORMAL : t.getLevel(), 1L, Long::sum));
        ind.setTodayAlarmTotal((long) todayTickets.size());
        ind.setUrgentCount(byLevel.getOrDefault(LEVEL_URGENT, 0L));
        ind.setImportantCount(byLevel.getOrDefault(LEVEL_IMPORTANT, 0L));
        ind.setNormalCount(byLevel.getOrDefault(LEVEL_NORMAL, 0L));
        ind.setNoticeCount(byLevel.getOrDefault(LEVEL_NOTICE, 0L));

        // 待处理工单（待接单+处理中）
        ind.setPendingWorkOrderCount(workOrderDao.count(PlusLambdaQuery.<WorkOrder>of()
            .in(WorkOrder::getStatus, List.of(ORDER_STATUS_TODO, ORDER_STATUS_PROCESSING))));

        // 设备在线率：启用且在线 / 设备总数
        long total = deviceInfoDao.count(PlusLambdaQuery.of());
        long online = deviceInfoDao.count(PlusLambdaQuery.<DeviceInfo>of()
            .eq(DeviceInfo::getDeviceStatus, DEVICE_STATUS_ENABLED)
            .eq(DeviceInfo::getOnlineStatus, DEVICE_ONLINE));
        ind.setDeviceTotalCount(total);
        ind.setDeviceOnlineCount(online);
        ind.setDeviceOnlineRate(total > 0 ? Math.round(online * 1000.0 / total) / 10.0 : 0.0);

        // AI识别调用次数（今日抽帧记录数）
        ind.setAiCallCount(frameGrabRecordDao.count(PlusLambdaQuery.<FrameGrabRecord>of()
            .ge(FrameGrabRecord::getGrabTime, LocalDate.now().atStartOfDay())));
        return ind;
    }

    /**
     * 近7天告警趋势（按级别分线）
     */
    private WorkbenchVo.AlarmTrend buildAlarmTrend(Date weekBegin) {
        List<AlarmTicket> tickets = alarmTicketDao.list(PlusLambdaQuery.<AlarmTicket>of()
            .select(AlarmTicket::getAlarmTime, AlarmTicket::getLevel)
            .ge(AlarmTicket::getAlarmTime, weekBegin));

        List<String> dates = buildDates();
        Map<String, Integer> dayIndex = buildDayIndex(dates);

        Map<String, List<Long>> levelData = new HashMap<>();
        levelData.put(LEVEL_URGENT, newEmptyList());
        levelData.put(LEVEL_IMPORTANT, newEmptyList());
        levelData.put(LEVEL_NORMAL, newEmptyList());
        levelData.put(LEVEL_NOTICE, newEmptyList());

        for (AlarmTicket ticket : tickets) {
            Integer idx = ticket.getAlarmTime() == null ? null : dayIndex.get(DateUtil.format(ticket.getAlarmTime(), "MM-dd"));
            if (idx == null) {
                continue;
            }
            String level = ticket.getLevel() == null ? LEVEL_NORMAL : ticket.getLevel();
            List<Long> data = levelData.computeIfAbsent(level, k -> newEmptyList());
            data.set(idx, data.get(idx) + 1);
        }

        WorkbenchVo.AlarmTrend trend = new WorkbenchVo.AlarmTrend();
        trend.setDates(dates);
        trend.setSeries(List.of(
            new WorkbenchVo.Series("紧急", levelData.get(LEVEL_URGENT)),
            new WorkbenchVo.Series("重要", levelData.get(LEVEL_IMPORTANT)),
            new WorkbenchVo.Series("一般", levelData.get(LEVEL_NORMAL)),
            new WorkbenchVo.Series("提示", levelData.get(LEVEL_NOTICE))));
        return trend;
    }

    /**
     * 近7天工单处置效率（已处置数量/平均处置时长）
     * 已处置=已完成/已关闭，按处置完成时间归日；处置时长=派单→处置完成
     */
    private WorkbenchVo.OrderTrend buildOrderTrend(Date weekBegin) {
        List<WorkOrder> doneOrders = workOrderDao.list(PlusLambdaQuery.<WorkOrder>of()
            .select(WorkOrder::getFinishTime, WorkOrder::getDispatchTime)
            .in(WorkOrder::getStatus, List.of(ORDER_STATUS_FINISHED, ORDER_STATUS_CLOSED))
            .ge(WorkOrder::getFinishTime, weekBegin));

        List<String> dates = buildDates();
        Map<String, Integer> dayIndex = buildDayIndex(dates);

        List<Long> finishedCounts = newEmptyList();
        List<Double> avgDisposalMinutes = new ArrayList<>();
        Map<String, List<Long>> dayDurations = new HashMap<>();
        for (WorkOrder order : doneOrders) {
            Integer idx = order.getFinishTime() == null ? null : dayIndex.get(DateUtil.format(order.getFinishTime(), "MM-dd"));
            if (idx == null) {
                continue;
            }
            finishedCounts.set(idx, finishedCounts.get(idx) + 1);
            if (order.getDispatchTime() != null) {
                long minutes = Math.max(0, (order.getFinishTime().getTime() - order.getDispatchTime().getTime()) / 60000);
                dayDurations.computeIfAbsent(DateUtil.format(order.getFinishTime(), "yyyy-MM-dd"), k -> new ArrayList<>()).add(minutes);
            }
        }
        for (int i = 0; i < 7; i++) {
            String dateKey = LocalDate.now().minusDays(6L - i).toString();
            List<Long> durations = dayDurations.get(dateKey);
            double avg = CollUtil.isEmpty(durations) ? 0.0
                : Math.round(durations.stream().mapToLong(Long::longValue).average().orElse(0.0) * 10.0) / 10.0;
            avgDisposalMinutes.add(avg);
        }

        WorkbenchVo.OrderTrend trend = new WorkbenchVo.OrderTrend();
        trend.setDates(dates);
        trend.setFinishedCounts(finishedCounts);
        trend.setAvgDisposalMinutes(avgDisposalMinutes);
        return trend;
    }

    /**
     * 设备状态分布（在线/离线/禁用）
     */
    private List<WorkbenchVo.NameValue> buildDevicePie() {
        long total = deviceInfoDao.count(PlusLambdaQuery.of());
        long enabled = deviceInfoDao.count(PlusLambdaQuery.<DeviceInfo>of()
            .eq(DeviceInfo::getDeviceStatus, DEVICE_STATUS_ENABLED));
        long online = deviceInfoDao.count(PlusLambdaQuery.<DeviceInfo>of()
            .eq(DeviceInfo::getDeviceStatus, DEVICE_STATUS_ENABLED)
            .eq(DeviceInfo::getOnlineStatus, DEVICE_ONLINE));

        List<WorkbenchVo.NameValue> pie = new ArrayList<>();
        pie.add(buildNameValue("在线", online));
        pie.add(buildNameValue("离线", enabled - online));
        pie.add(buildNameValue("禁用", total - enabled));
        return pie;
    }

    /**
     * 待复核告警列表（最新5条，值班人员视图）
     * 排序：路由/认领给我的 → 公共池 → 其他；同级内等级高优先、时间倒序
     */
    private List<WorkbenchVo.TodoReview> buildTodoReviews(Date now) {
        Long userId = LoginHelper.getUserId();
        List<AlarmTicket> pending = new ArrayList<>(alarmTicketDao.list(PlusLambdaQuery.<AlarmTicket>of()
            .eq(AlarmTicket::getStatus, TICKET_STATUS_PENDING)
            .orderByDesc(AlarmTicket::getLevel)
            .orderByDesc(AlarmTicket::getAlarmTime)
            .last("limit 100")));
        if (CollUtil.isEmpty(pending)) {
            return new ArrayList<>();
        }

        // 计算每条告警的展示分组：我的(0)/公共池(1)/其他(2)
        Map<Long, Integer> groupMap = new HashMap<>();
        Map<Long, Integer> poolMap = new HashMap<>();
        for (AlarmTicket ticket : pending) {
            boolean isPool = ticket.getClaimUserId() == null
                && ticket.getRouteUserId() == null;
            boolean isMine = userId != null
                && (userId.equals(ticket.getClaimUserId())
                    || userId.equals(ticket.getRouteUserId()));
            groupMap.put(ticket.getId(), isMine ? 0 : (isPool ? 1 : 2));
            poolMap.put(ticket.getId(), isPool ? 1 : 0);
        }
        pending.sort(Comparator
            .comparing((AlarmTicket t) -> groupMap.getOrDefault(t.getId(), 2))
            .thenComparing(t -> t.getLevel() == null ? "" : t.getLevel(), Comparator.reverseOrder())
            .thenComparing(AlarmTicket::getAlarmTime, Comparator.nullsLast(Comparator.reverseOrder())));

        List<WorkbenchVo.TodoReview> todos = new ArrayList<>();
        for (AlarmTicket ticket : pending.subList(0, Math.min(5, pending.size()))) {
            WorkbenchVo.TodoReview item = new WorkbenchVo.TodoReview();
            item.setTicketId(ticket.getId());
            item.setTicketNo(ticket.getTicketNo());
            item.setChannelName(ticket.getChannelName());
            item.setLevel(ticket.getLevel());
            item.setAlarmTime(ticket.getAlarmTime());
            item.setRouteAreaName(ticket.getRouteAreaName());
            item.setPoolFlag(poolMap.getOrDefault(ticket.getId(), 0));
            todos.add(item);
        }
        return todos;
    }

    /**
     * 待处理工单列表（最新5条）
     */
    private List<WorkbenchVo.TodoOrder> buildTodoOrders() {
        List<WorkOrder> todoOrders = workOrderDao.list(PlusLambdaQuery.<WorkOrder>of()
            .in(WorkOrder::getStatus, List.of(ORDER_STATUS_TODO, ORDER_STATUS_PROCESSING))
            .orderByDesc(WorkOrder::getLevel)
            .orderByDesc(WorkOrder::getDispatchTime)
            .last("limit 5"));

        List<WorkbenchVo.TodoOrder> todos = new ArrayList<>();
        for (WorkOrder order : todoOrders) {
            WorkbenchVo.TodoOrder item = new WorkbenchVo.TodoOrder();
            item.setOrderId(order.getId());
            item.setOrderNo(order.getOrderNo());
            item.setChannelName(order.getChannelName());
            item.setLevel(order.getLevel());
            item.setStatus(order.getStatus());
            item.setDispatchTime(order.getDispatchTime());
            todos.add(item);
        }
        return todos;
    }

    /**
     * 构建饼图数据项
     */
    private WorkbenchVo.NameValue buildNameValue(String name, long value) {
        WorkbenchVo.NameValue item = new WorkbenchVo.NameValue();
        item.setName(name);
        item.setValue(Math.max(0, value));
        return item;
    }

    /**
     * 近7天X轴日期（MM-dd，升序）
     */
    private List<String> buildDates() {
        List<String> dates = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            dates.add(DateUtil.format(DateUtil.offsetDay(new Date(), -i), "MM-dd"));
        }
        return dates;
    }

    /**
     * 日期 → 下标映射
     */
    private Map<String, Integer> buildDayIndex(List<String> dates) {
        Map<String, Integer> dayIndex = new HashMap<>();
        for (int i = 0; i < dates.size(); i++) {
            dayIndex.put(dates.get(i), i);
        }
        return dayIndex;
    }

    /**
     * 初始化7天长度的数据列表（全0）
     */
    private List<Long> newEmptyList() {
        List<Long> list = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            list.add(0L);
        }
        return list;
    }
}
