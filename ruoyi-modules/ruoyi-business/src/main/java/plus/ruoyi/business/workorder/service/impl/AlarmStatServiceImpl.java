package plus.ruoyi.business.workorder.service.impl;

import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.device.dao.IDeviceGroupDao;
import plus.ruoyi.business.device.dao.IDeviceInfoDao;
import plus.ruoyi.business.device.domain.DeviceGroup;
import plus.ruoyi.business.device.domain.DeviceInfo;
import plus.ruoyi.business.workorder.domain.vo.AlarmGroupStatisticsVo;
import plus.ruoyi.business.workorder.domain.vo.AlarmOverallStatisticsVo;
import plus.ruoyi.business.workorder.domain.vo.AlarmTrendVo;
import plus.ruoyi.business.workorder.mapper.AlarmStatMapper;
import plus.ruoyi.business.workorder.service.IAlarmStatService;
import plus.ruoyi.common.core.enums.DateTimeFormat;
import plus.ruoyi.common.core.utils.DateUtils;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;
import plus.ruoyi.system.core.dao.ISysUserDao;
import plus.ruoyi.system.core.domain.SysUser;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 告警统计服务实现
 * <p>
 * 统计口径统一为「最近 N 天告警」：默认 30 天、上限 365 天，起点固定取当天零点，
 * 这样同一天内多次刷新看到的数字不会因为调用时刻不同而漂移。
 * <p>
 * 聚合由 {@link AlarmStatMapper} 的 SQL 完成，本类只做一件事：
 * 把分组名称、负责人、设备数这些分组侧的属性补齐到统计结果上（SQL 只管告警表）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlarmStatServiceImpl implements IAlarmStatService {

    /**
     * 默认统计天数
     */
    private static final int DEFAULT_DAYS = 30;

    /**
     * 统计天数上限，避免一次拉太多数据
     */
    private static final int MAX_DAYS = 365;

    /**
     * 未归属分组的告警在统计明细里的占位名称（页面据 excluded 标记单独提示）
     */
    private static final String UNGROUPED_GROUP_NAME = "未归属分组";

    /**
     * 分组已被删除、仅剩告警快照时的占位名称
     */
    private static final String DELETED_GROUP_NAME = "已删除分组";

    private final AlarmStatMapper alarmStatMapper;
    private final IDeviceGroupDao deviceGroupDao;
    private final IDeviceInfoDao deviceInfoDao;
    private final ISysUserDao sysUserDao;

    /**
     * 按设备分组统计
     * <p>
     * 一行一个分组：告警数来自 SQL，分组名称、负责人、设备数在这里补齐。
     * 没有归属分组的告警会被从明细里摘出来（标记 excluded 并给出总条数），
     * 否则它们会挤在同一行「null 分组」里，把真实分组的排名压下去。
     * 分组已删除但告警快照还在时，保留快照里的原分组名，不把存量数据抹成空白。
     *
     * @param days 统计天数，空或非法取默认值
     * @return 分组统计明细，无数据时返回空列表
     */
    @Override
    public List<AlarmGroupStatisticsVo> getGroupStatistics(Integer days) {
        int statDays = normalizeDays(days);
        Date endTime = DateUtils.getNowDate();
        Date beginTime = shiftDays(endTime, statDays);

        List<AlarmGroupStatisticsVo> rows = alarmStatMapper.selectGroupStatistics(beginTime, endTime);
        if (CollUtil.isEmpty(rows)) {
            return new ArrayList<>();
        }

        // 补齐分组名称、负责人、设备数：SQL 只查告警表，分组侧属性在这里补
        Map<Long, DeviceGroup> groupCache = new HashMap<>();
        // 没有归属分组的告警按设备分组统计会全挤在一行，这里先摘出来，页面单独提示
        long ungroupedCount = 0L;
        for (AlarmGroupStatisticsVo row : rows) {
            if (row.getGroupId() == null) {
                Long count = row.getAlarmCount();
                ungroupedCount += count == null ? 0L : count;
                row.setExcluded(Boolean.TRUE);
                row.setGroupName(UNGROUPED_GROUP_NAME);
                row.setOwnerNames("");
                row.setDeviceCount(0L);
                continue;
            }
            DeviceGroup group = groupCache.get(row.getGroupId());
            if (group == null && !groupCache.containsKey(row.getGroupId())) {
                group = deviceGroupDao.getById(row.getGroupId());
                groupCache.put(row.getGroupId(), group);
            }
            if (group == null) {
                // 分组被删了但告警快照还在，如实展示历史名称
                row.setGroupName(StringUtils.isBlank(row.getGroupName())
                    ? DELETED_GROUP_NAME : row.getGroupName());
                row.setOwnerNames("");
                row.setDeviceCount(0L);
                continue;
            }
            row.setGroupName(group.getGroupName());
            row.setOwnerNames(resolveOwnerNames(group.getOwnerUserIds()));
            row.setDeviceCount(countDevices(group.getId()));
        }
        if (ungroupedCount > 0) {
            log.warn("告警统计：最近 {} 天有 {} 条告警的设备未归属任何分组，已从分组明细中排除", statDays, ungroupedCount);
        }
        return rows;
    }

    /**
     * 总体统计
     * <p>
     * 汇总卡片用：总告警数、各状态条数、闭环率与误报率、平均复核时长与平均处置时长。
     * 聚合 SQL 在无数据时返回 null，这里统一补 0，避免前端出现空白或 NaN。
     *
     * @param days 统计天数，空或非法取默认值
     * @return 总体统计，必然非空
     */
    @Override
    public AlarmOverallStatisticsVo getOverallStatistics(Integer days) {
        int statDays = normalizeDays(days);
        Date endTime = DateUtils.getNowDate();
        Date beginTime = shiftDays(endTime, statDays);

        AlarmOverallStatisticsVo vo = alarmStatMapper.selectOverallStatistics(beginTime, endTime);
        if (vo == null) {
            vo = new AlarmOverallStatisticsVo();
        }
        vo.setDays(statDays);
        // SUM 在没有数据时返回 null，这里统一补 0，避免前端显示空白
        vo.setAlarmCount(zeroIfNull(vo.getAlarmCount()));
        vo.setPendingCount(zeroIfNull(vo.getPendingCount()));
        vo.setDispatchedCount(zeroIfNull(vo.getDispatchedCount()));
        vo.setClosedCount(zeroIfNull(vo.getClosedCount()));
        vo.setFalseCount(zeroIfNull(vo.getFalseCount()));
        vo.setReviewedCount(zeroIfNull(vo.getReviewedCount()));
        if (vo.getCloseRate() == null) {
            vo.setCloseRate(0D);
        }
        if (vo.getFalseRate() == null) {
            vo.setFalseRate(0D);
        }
        if (vo.getAvgReviewMinutes() == null) {
            vo.setAvgReviewMinutes(0D);
        }
        if (vo.getAvgDisposalMinutes() == null) {
            vo.setAvgDisposalMinutes(0D);
        }
        return vo;
    }

    /**
     * 按天趋势
     * <p>
     * 折线图数据，一行一天。SQL 按告警时间分组，没有告警的日期不会返回行，
     * 缺口的日期由前端按连续日期补零，这样「哪几天平静、哪几天集中爆发」一眼能看出来。
     *
     * @param days 统计天数，空或非法取默认值
     * @return 按天的告警数与等级分布，无数据时返回空列表
     */
    @Override
    public List<AlarmTrendVo> getAlarmTrend(Integer days) {
        int statDays = normalizeDays(days);
        Date endTime = DateUtils.getNowDate();
        Date beginTime = shiftDays(endTime, statDays);
        List<AlarmTrendVo> rows = alarmStatMapper.selectAlarmTrend(beginTime, endTime);
        return rows == null ? new ArrayList<>() : rows;
    }

    /**
     * 解析分组负责人名称（多个用顿号连接）
     *
     * @param ownerUserIds 逗号分隔的用户ID串
     * @return 形如「张伟、李强」的名称串，无负责人时为空串
     */
    private String resolveOwnerNames(String ownerUserIds) {
        if (StringUtils.isBlank(ownerUserIds)) {
            return "";
        }
        List<String> names = new ArrayList<>();
        for (String part : ownerUserIds.split(",")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            try {
                SysUser user = sysUserDao.getById(Long.valueOf(trimmed));
                if (user == null) {
                    continue;
                }
                names.add(StringUtils.isNotBlank(user.getNickName())
                    ? user.getNickName() : user.getUserName());
            } catch (NumberFormatException e) {
                log.warn("分组负责人ID非法，已忽略：{}", trimmed, e);
            }
        }
        return String.join("、", names);
    }

    /**
     * 统计分组下设备数
     *
     * @param groupId 分组ID
     * @return 设备数
     */
    private Long countDevices(Long groupId) {
        PlusLambdaQuery<DeviceInfo> wrapper = PlusLambdaQuery.of();
        wrapper.eq(DeviceInfo::getGroupId, groupId);
        return deviceInfoDao.count(wrapper);
    }

    /**
     * 统计天数归一化：空值取默认，越界截断
     *
     * @param days 入参天数
     * @return 合法的统计天数
     */
    private int normalizeDays(Integer days) {
        if (days == null || days <= 0) {
            return DEFAULT_DAYS;
        }
        return Math.min(days, MAX_DAYS);
    }

    /**
     * 计算统计开始时间：结束时间往前推 N 天（含当天，所以减 N-1 天再取当天零点）
     * <p>
     * 取当天零点是为了让「最近 N 天」有个稳定的边界：不取零点的话，
     * 上午看的 7 天和下午看的 7 天覆盖的区间不一样，用户会觉得数字自己变了。
     *
     * @param endTime 结束时间
     * @param days    天数
     * @return 开始时间
     */
    private Date shiftDays(Date endTime, int days) {
        long millis = (days - 1L) * 24L * 60L * 60L * 1000L;
        Date begin = new Date(endTime.getTime() - millis);
        String day = DateUtils.parseDateToStr(DateTimeFormat.DATE, begin);
        Date zero = DateUtils.parseDate(day);
        return zero == null ? begin : zero;
    }

    /**
     * null 转 0（聚合 SQL 无数据时聚合列为 null）
     *
     * @param value 聚合值
     * @return 非空计数
     */
    private Long zeroIfNull(Long value) {
        return value == null ? 0L : value;
    }
}
