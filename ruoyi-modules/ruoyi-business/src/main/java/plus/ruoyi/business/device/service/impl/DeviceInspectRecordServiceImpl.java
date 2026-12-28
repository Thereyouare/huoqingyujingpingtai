package plus.ruoyi.business.device.service.impl;

import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.device.dao.IDeviceGroupDao;
import plus.ruoyi.business.device.dao.IDeviceInfoDao;
import plus.ruoyi.business.device.dao.IDeviceInspectDetailDao;
import plus.ruoyi.business.device.dao.IDeviceInspectPolicyDao;
import plus.ruoyi.business.device.dao.IDeviceInspectRecordDao;
import plus.ruoyi.business.device.domain.DeviceGroup;
import plus.ruoyi.business.device.domain.DeviceInfo;
import plus.ruoyi.business.device.domain.DeviceInspectDetail;
import plus.ruoyi.business.device.domain.DeviceInspectPolicy;
import plus.ruoyi.business.device.domain.DeviceInspectRecord;
import plus.ruoyi.business.device.domain.vo.DeviceInspectDetailVo;
import plus.ruoyi.business.device.domain.vo.DeviceInspectPolicySummaryVo;
import plus.ruoyi.business.device.domain.vo.DeviceInspectRecordVo;
import plus.ruoyi.business.device.service.IDeviceInspectRecordService;
import plus.ruoyi.business.workorder.dao.IWorkOrderDao;
import plus.ruoyi.business.workorder.domain.WorkOrder;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 设备巡检记录查询服务实现
 *
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DeviceInspectRecordServiceImpl implements IDeviceInspectRecordService {

    /** 回溯天数默认值 */
    private static final int DEFAULT_DAYS = 1;

    /** 回溯天数上限：记录全部保留不清理，不限制的话一次查询会拖出整年历史 */
    private static final int MAX_DAYS = 31;

    /** 明细里「异常」标识 */
    private static final String ABNORMAL_YES = "1";

    /** 批量回填工单号时的单批上限，避免 IN 条件过长 */
    private static final int WORK_ORDER_BATCH_SIZE = 500;

    private final IDeviceInspectRecordDao deviceInspectRecordDao;
    private final IDeviceInspectDetailDao deviceInspectDetailDao;
    private final IDeviceInspectPolicyDao deviceInspectPolicyDao;
    private final IDeviceGroupDao deviceGroupDao;
    private final IDeviceInfoDao deviceInfoDao;
    private final IWorkOrderDao workOrderDao;

    /**
     * 查询某策略最近若干天的执行记录。
     *
     * @param policyId 策略主键
     * @param days     回溯天数，小于 1 按 1 处理，大于 31 按 31 处理
     * @return 执行记录列表，按开始时间倒序
     */
    @Override
    public List<DeviceInspectRecordVo> listRecentRecords(Long policyId, Integer days) {
        if (policyId == null) {
            throw ServiceException.of("巡检策略ID不能为空");
        }
        int span = normaliseDays(days);
        LocalDateTime from = LocalDateTime.now().minusDays(span);
        List<DeviceInspectRecord> records = deviceInspectRecordDao.listByPolicySince(policyId, from);
        List<DeviceInspectRecordVo> voList = MapstructUtils.convert(records, DeviceInspectRecordVo.class);
        if (CollUtil.isEmpty(voList)) {
            return List.of();
        }
        // 耗时由起止时间推算：表里不存这一列，避免任务异常退出时留下与实际不符的耗时
        for (DeviceInspectRecordVo vo : voList) {
            vo.setCostMs(betweenMillis(vo.getStartTime(), vo.getEndTime()));
        }
        return voList;
    }

    /**
     * 查询某台设备最近若干天被巡检过的轮次。
     * <p>
     * 用「明细定轮次」而不是「策略定轮次」：设备换了分组、换了策略之后，
     * 旧轮次依然属于这台设备的历史，按当前绑定的策略查会把它整段丢掉。
     *
     * @param deviceId 设备主键
     * @param days     回溯天数
     * @return 执行记录列表，按开始时间倒序
     */
    @Override
    public List<DeviceInspectRecordVo> listRecentRecordsByDevice(Long deviceId, Integer days) {
        if (deviceId == null) {
            throw ServiceException.of("设备ID不能为空");
        }
        int span = normaliseDays(days);
        LocalDateTime from = LocalDateTime.now().minusDays(span);
        List<DeviceInspectDetail> details = deviceInspectDetailDao.listByDeviceSince(deviceId, from);
        if (CollUtil.isEmpty(details)) {
            return List.of();
        }
        // 明细 → 轮次：同一轮里这台设备只有一条，但去重仍然要做，历史脏数据可能重复
        Set<Long> recordIds = details.stream()
            .map(DeviceInspectDetail::getRecordId)
            .filter(Objects::nonNull)
            .collect(Collectors.toCollection(LinkedHashSet::new));
        if (recordIds.isEmpty()) {
            return List.of();
        }
        List<DeviceInspectRecord> records = deviceInspectRecordDao.listByIds(recordIds);
        List<DeviceInspectRecordVo> voList = MapstructUtils.convert(records, DeviceInspectRecordVo.class);
        if (CollUtil.isEmpty(voList)) {
            return List.of();
        }
        for (DeviceInspectRecordVo vo : voList) {
            vo.setCostMs(betweenMillis(vo.getStartTime(), vo.getEndTime()));
        }
        // 明细本身已按时间倒序，但记录头要自己排：listByIds 返回顺序由数据库决定
        voList.sort(Comparator.comparing(
            (DeviceInspectRecordVo vo) -> vo.getStartTime() == null ? LocalDateTime.MIN : vo.getStartTime()).reversed());
        return voList;
    }

    /**
     * 查询某一条巡检记录下的设备级明细。
     *
     * @param recordId 巡检记录主键
     * @return 明细列表，异常设备排前面
     */
    @Override
    public List<DeviceInspectDetailVo> listDetails(Long recordId) {
        if (recordId == null) {
            throw ServiceException.of("巡检记录ID不能为空");
        }
        List<DeviceInspectDetail> details = deviceInspectDetailDao.listByRecordId(recordId);
        List<DeviceInspectDetailVo> voList = MapstructUtils.convert(details, DeviceInspectDetailVo.class);
        if (CollUtil.isEmpty(voList)) {
            return List.of();
        }
        fillWorkOrderNo(voList);
        // 异常设备排最前：运维打开明细就是来找「哪些设备出事了」，正常设备放后面
        voList.sort(Comparator
            .comparing((DeviceInspectDetailVo vo) -> ABNORMAL_YES.equals(vo.getAbnormal()) ? 0 : 1)
            .thenComparing(vo -> vo.getDeviceName() == null ? "" : vo.getDeviceName()));
        return voList;
    }

    /**
     * 查询策略的执行汇总。
     *
     * @param policyId 策略主键
     * @return 汇总数据，策略不存在时报业务错误
     */
    @Override
    public DeviceInspectPolicySummaryVo getSummary(Long policyId) {
        if (policyId == null) {
            throw ServiceException.of("巡检策略ID不能为空");
        }
        DeviceInspectPolicy policy = deviceInspectPolicyDao.getById(policyId);
        if (policy == null) {
            throw ServiceException.of("巡检策略不存在或已删除");
        }

        DeviceInspectPolicySummaryVo summary = new DeviceInspectPolicySummaryVo();
        summary.setPolicyId(policyId);

        // 1. 分组与覆盖设备：与策略列表的派生口径保持一致，都走「分组外键在分组侧」的查法
        List<DeviceGroup> groups = deviceGroupDao.list(PlusLambdaQuery.of(DeviceGroup.class)
            .eq(DeviceGroup::getInspectPolicyId, policyId));
        summary.setGroupCount(groups.size());
        summary.setDeviceCount(countDevices(groups));

        // 2. 最近一次执行：没有记录时保持 null，页面据此显示「还没有执行记录」而不是一堆 0
        DeviceInspectRecord latest = deviceInspectRecordDao.getLatestByPolicy(policyId);
        if (latest != null) {
            summary.setLatestRecordId(latest.getId());
            summary.setLatestStartTime(latest.getStartTime());
            summary.setLatestEndTime(latest.getEndTime());
            summary.setLatestCostMs(betweenMillis(latest.getStartTime(), latest.getEndTime()));
            summary.setLatestHitCount(latest.getHitCount());
            summary.setLatestSuppressCount(latest.getSuppressCount());
            summary.setLatestResult(latest.getResult());
            summary.setLatestFailReason(latest.getFailReason());
            // 「当前命中」取记录里落的异常设备数，不用实时状态推算：巡检快照才是判断依据
            summary.setAbnormalCount(latest.getAbnormalCount());
        }
        return summary;
    }

    /**
     * 统计分组下的设备并集数量。
     * <p>
     * 用设备ID去重：理论上一个设备只属于一个分组，但存量数据里存在跨分组残留，
     * 直接累加分组设备数会把同一台设备算两次，导致「覆盖设备」虚高。
     *
     * @param groups 关联分组列表
     * @return 去重后的设备数量
     */
    private int countDevices(List<DeviceGroup> groups) {
        if (CollUtil.isEmpty(groups)) {
            return 0;
        }
        List<Long> groupIds = groups.stream()
            .map(DeviceGroup::getId)
            .filter(Objects::nonNull)
            .toList();
        if (CollUtil.isEmpty(groupIds)) {
            return 0;
        }
        List<DeviceInfo> devices = deviceInfoDao.list(PlusLambdaQuery.of(DeviceInfo.class)
            .in(DeviceInfo::getGroupId, groupIds));
        Set<Long> deviceIds = devices.stream()
            .map(DeviceInfo::getId)
            .filter(Objects::nonNull)
            .collect(Collectors.toCollection(LinkedHashSet::new));
        return deviceIds.size();
    }

    /**
     * 批量回填明细里的工单编号。
     * <p>
     * 明细表只存 work_order_id，页面要显示工单号才能点进工单详情，
     * 这里一次性把涉及的工单查出来做映射，避免逐行查库。
     *
     * @param voList 明细视图列表
     */
    private void fillWorkOrderNo(List<DeviceInspectDetailVo> voList) {
        List<Long> orderIds = voList.stream()
            .map(DeviceInspectDetailVo::getWorkOrderId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (CollUtil.isEmpty(orderIds)) {
            return;
        }
        Map<Long, String> orderNoById = loadWorkOrderNo(orderIds);
        if (orderNoById.isEmpty()) {
            return;
        }
        for (DeviceInspectDetailVo vo : voList) {
            if (vo.getWorkOrderId() != null) {
                vo.setWorkOrderNo(orderNoById.get(vo.getWorkOrderId()));
            }
        }
    }

    /**
     * 按工单ID批量查工单编号。
     *
     * @param orderIds 工单ID集合
     * @return 工单ID到工单编号的映射，查不到时为空映射
     */
    private Map<Long, String> loadWorkOrderNo(Collection<Long> orderIds) {
        List<Long> idList = new ArrayList<>(orderIds);
        Map<Long, String> result = new HashMap<>(idList.size());
        for (int start = 0; start < idList.size(); start += WORK_ORDER_BATCH_SIZE) {
            List<Long> batch = idList.subList(start, Math.min(start + WORK_ORDER_BATCH_SIZE, idList.size()));
            List<WorkOrder> orders = workOrderDao.list(PlusLambdaQuery.of(WorkOrder.class)
                .in(WorkOrder::getId, batch));
            for (WorkOrder order : orders) {
                if (order.getId() != null) {
                    result.put(order.getId(), order.getOrderNo());
                }
            }
        }
        return result;
    }

    /**
     * 规范化回溯天数。
     *
     * @param days 入参天数
     * @return 1~31 之间的天数
     */
    private int normaliseDays(Integer days) {
        if (days == null || days < 1) {
            return DEFAULT_DAYS;
        }
        return Math.min(days, MAX_DAYS);
    }

    /**
     * 计算两个时间点之间的毫秒数。
     * <p>
     * 巡检记录可能还在执行中（endTime 为空），此时返回 null 让页面显示「执行中」。
     *
     * @param start 开始时间
     * @param end   结束时间
     * @return 毫秒数，任一为空时返回 null
     */
    private Long betweenMillis(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null) {
            return null;
        }
        long millis = Duration.between(start, end).toMillis();
        // 结束时间早于开始时间属于脏数据，宁可显示 0 也不显示负数
        return Math.max(millis, 0L);
    }
}
