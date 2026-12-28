package plus.ruoyi.business.duty.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import plus.ruoyi.business.duty.dao.IDutyAreaDao;
import plus.ruoyi.business.duty.dao.IDutyScheduleDao;
import plus.ruoyi.business.duty.dao.IDutyShiftDao;
import plus.ruoyi.business.duty.domain.DutyArea;
import plus.ruoyi.business.duty.domain.DutySchedule;
import plus.ruoyi.business.duty.domain.DutyShift;
import plus.ruoyi.business.duty.domain.bo.DutyScheduleBatchBo;
import plus.ruoyi.business.duty.domain.bo.DutyScheduleBo;
import plus.ruoyi.business.duty.domain.bo.DutyScheduleCopyBo;
import plus.ruoyi.business.duty.domain.vo.CurrentDutyVo;
import plus.ruoyi.business.duty.domain.vo.DutyScheduleVo;
import plus.ruoyi.business.duty.service.IDutyScheduleService;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.system.core.domain.SysUser;
import plus.ruoyi.system.core.mapper.SysUserMapper;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 值班排班服务实现
 *
 * @author panchuang
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DutyScheduleServiceImpl implements IDutyScheduleService {

    private final IDutyScheduleDao dutyScheduleDao;
    private final IDutyAreaDao dutyAreaDao;
    private final IDutyShiftDao dutyShiftDao;
    private final SysUserMapper sysUserMapper;

    /**
     * 分页查询排班。
     *
     * @param bo        查询条件
     * @param pageQuery 分页和排序参数
     * @return 排班分页数据，含区域/班次/人员名称
     */
    @Override
    public PageResult<DutyScheduleVo> page(DutyScheduleBo bo, PageQuery pageQuery) {
        PageResult<DutySchedule> result = dutyScheduleDao.page(dutyScheduleDao.buildQueryWrapper(bo), pageQuery);
        List<DutyScheduleVo> voList = convertToVoList(result.getRecords());
        PageResult<DutyScheduleVo> voResult = new PageResult<>(voList, result.getTotal());
        return voResult;
    }

    /**
     * 查询日期范围内的排班（日历视图用）。
     *
     * @param startDate 开始日期(含)
     * @param endDate   结束日期(含)
     * @param areaId    值班区域id，允许为null
     * @return 排班列表
     */
    @Override
    public List<DutyScheduleVo> listByDateRange(LocalDate startDate, LocalDate endDate, Long areaId) {
        List<DutySchedule> entities = dutyScheduleDao.listByDateRange(startDate, endDate, areaId);
        return convertToVoList(entities);
    }

    /**
     * 获取排班详细信息。
     *
     * @param id 排班主键
     * @return 排班详情，不存在时返回null
     */
    @Override
    public DutyScheduleVo get(Long id) {
        DutySchedule entity = dutyScheduleDao.getById(id);
        if (entity == null) {
            return null;
        }
        return convertToVoList(List.of(entity)).get(0);
    }

    /**
     * 新增排班，主备人员至少一人，进行跨区域时间冲突检测。
     *
     * @param bo 排班信息
     * @return 新增排班主键
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(DutyScheduleBo bo) {
        checkUsers(bo.getPrimaryUserId(), bo.getBackupUserId());
        checkAreaAndShiftExist(bo.getAreaId(), bo.getShiftId());
        if (dutyScheduleDao.getByAreaShiftDate(bo.getAreaId(), bo.getShiftId(), bo.getDutyDate()) != null) {
            throw ServiceException.of("该区域该班次当日已排班，请直接修改");
        }
        checkConflict(bo.getAreaId(), bo.getDutyDate(), bo.getShiftId(),
            bo.getPrimaryUserId(), bo.getBackupUserId(), null);

        DutySchedule entity = boToEntity(bo);
        dutyScheduleDao.insert(entity);
        return entity.getId();
    }

    /**
     * 修改排班，进行跨区域时间冲突检测。
     *
     * @param bo 排班信息，主键不能为空
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int update(DutyScheduleBo bo) {
        if (bo.getId() == null) {
            throw ServiceException.of("排班ID不能为空");
        }
        if (!dutyScheduleDao.exists(bo.getId())) {
            throw ServiceException.of("排班记录不存在");
        }
        checkUsers(bo.getPrimaryUserId(), bo.getBackupUserId());
        checkAreaAndShiftExist(bo.getAreaId(), bo.getShiftId());
        DutySchedule exist = dutyScheduleDao.getByAreaShiftDate(bo.getAreaId(), bo.getShiftId(), bo.getDutyDate());
        if (exist != null && !Objects.equals(exist.getId(), bo.getId())) {
            throw ServiceException.of("该区域该班次当日已存在排班记录");
        }
        checkConflict(bo.getAreaId(), bo.getDutyDate(), bo.getShiftId(),
            bo.getPrimaryUserId(), bo.getBackupUserId(), bo.getId());

        DutySchedule entity = boToEntity(bo);
        return dutyScheduleDao.updateById(entity);
    }

    /**
     * 批量删除排班。
     *
     * @param ids 排班主键集合
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchDelete(Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw ServiceException.of("排班ID集合不能为空");
        }
        return dutyScheduleDao.deleteByIds(ids);
    }

    /**
     * 批量排班：日期范围内按星期过滤逐日生成/覆盖排班。
     *
     * @param bo 区域、班次、主备人员、日期范围、星期过滤
     * @return 实际生成的排班天数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchAdd(DutyScheduleBatchBo bo) {
        if (bo.getEndDate().isBefore(bo.getStartDate())) {
            throw ServiceException.of("结束日期不能早于开始日期");
        }
        if (bo.getEndDate().isAfter(bo.getStartDate().plusDays(366))) {
            throw ServiceException.of("批量排班日期范围不能超过一年");
        }
        if (bo.getPrimaryUserId() != null && Objects.equals(bo.getPrimaryUserId(), bo.getBackupUserId())) {
            throw ServiceException.of("主值班人员与备值班人员不能相同");
        }
        checkAreaAndShiftExist(bo.getAreaId(), bo.getShiftId());

        Set<Integer> weekdays = CollUtil.isEmpty(bo.getWeekdays())
            ? null
            : new LinkedHashSet<>(bo.getWeekdays());

        int created = 0;
        for (LocalDate date = bo.getStartDate(); !date.isAfter(bo.getEndDate()); date = date.plusDays(1)) {
            if (weekdays != null && !weekdays.contains(date.getDayOfWeek().getValue())) {
                continue;
            }
            upsertSchedule(bo.getAreaId(), bo.getShiftId(), date, bo.getPrimaryUserId(), bo.getBackupUserId());
            created++;
        }
        return created;
    }

    /**
     * 复制排班：将源日期的排班复制到目标日期（覆盖式）。
     *
     * @param bo 源日期、目标日期、区域过滤
     * @return 复制的排班条数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int copySchedule(DutyScheduleCopyBo bo) {
        if (Objects.equals(bo.getSourceDate(), bo.getTargetDate())) {
            throw ServiceException.of("目标日期不能与源日期相同");
        }
        List<DutySchedule> sourceList = dutyScheduleDao.listByDateRange(bo.getSourceDate(), bo.getSourceDate(), bo.getAreaId());
        if (CollUtil.isEmpty(sourceList)) {
            throw ServiceException.of("源日期没有可复制的排班");
        }
        for (DutySchedule source : sourceList) {
            upsertSchedule(source.getAreaId(), source.getShiftId(), bo.getTargetDate(),
                source.getPrimaryUserId(), source.getBackupUserId());
        }
        return sourceList.size();
    }

    /**
     * 当前在岗查询：根据当前时间匹配各区域班次（含跨天班次）。
     *
     * @param areaId 值班区域id，允许为null表示全部区域
     * @return 在岗值班信息列表
     */
    @Override
    public List<CurrentDutyVo> getCurrentDuty(Long areaId) {
        LocalDate today = LocalDate.now();
        LocalDate yesterday = today.minusDays(1);
        LocalTime now = LocalTime.now();
        int nowMinutes = now.getHour() * 60 + now.getMinute();

        // 今日班次（覆盖当前时刻） + 昨日跨天班次（延续到今天）
        List<DutySchedule> candidates = new ArrayList<>(dutyScheduleDao.listByDateRange(today, today, areaId));
        candidates.addAll(dutyScheduleDao.listByDateRange(yesterday, yesterday, areaId));

        Map<Long, DutyShift> shiftMap = shiftMapByIds(candidates.stream().map(DutySchedule::getShiftId).toList());

        List<CurrentDutyVo> onDuty = new ArrayList<>();
        Set<String> seenKeys = new LinkedHashSet<>();
        for (DutySchedule schedule : candidates) {
            DutyShift shift = shiftMap.get(schedule.getShiftId());
            if (shift == null) {
                continue;
            }
            boolean matches;
            if (isCrossDay(shift)) {
                // 跨天班次：昨天的班次在今天0点后仍有效(now < end)；今天的班次在now >= start后有效
                if (today.equals(schedule.getDutyDate())) {
                    matches = toMinutes(shift.getStartTime()) <= nowMinutes;
                } else {
                    matches = nowMinutes < toMinutes(shift.getEndTime());
                }
            } else {
                if (!today.equals(schedule.getDutyDate())) {
                    continue;
                }
                int start = toMinutes(shift.getStartTime());
                int end = toMinutes(shift.getEndTime());
                matches = start <= nowMinutes && nowMinutes < end;
            }
            if (!matches) {
                continue;
            }
            String key = schedule.getAreaId() + "-" + schedule.getShiftId();
            if (!seenKeys.add(key)) {
                continue;
            }
            onDuty.add(buildCurrentDutyVo(schedule, shift));
        }
        return onDuty;
    }

    /**
     * 生成/覆盖一条排班（同区域同班次同日期存在则覆盖主备人员）。
     *
     * @param areaId         区域id
     * @param shiftId        班次id
     * @param dutyDate       值班日期
     * @param primaryUserId  主值班人员id
     * @param backupUserId   备值班人员id
     */
    private void upsertSchedule(Long areaId, Long shiftId, LocalDate dutyDate, Long primaryUserId, Long backupUserId) {
        checkUsers(primaryUserId, backupUserId);
        checkConflict(areaId, dutyDate, shiftId, primaryUserId, backupUserId, null);

        DutySchedule exist = dutyScheduleDao.getByAreaShiftDate(areaId, shiftId, dutyDate);
        if (exist != null) {
            DutySchedule updateEntity = new DutySchedule();
            updateEntity.setId(exist.getId());
            updateEntity.setPrimaryUserId(primaryUserId);
            updateEntity.setBackupUserId(backupUserId);
            dutyScheduleDao.updateById(updateEntity);
        } else {
            DutySchedule entity = new DutySchedule();
            entity.setAreaId(areaId);
            entity.setShiftId(shiftId);
            entity.setDutyDate(dutyDate);
            entity.setPrimaryUserId(primaryUserId);
            entity.setBackupUserId(backupUserId);
            dutyScheduleDao.insert(entity);
        }
    }

    /**
     * 跨区域排班冲突检测：同一人员同一时间被排到其他区域时提示冲突。
     * 规则：同班次排到其他区域直接冲突；不同班次但时段重叠也冲突。
     *
     * @param areaId        当前区域id
     * @param dutyDate      值班日期
     * @param shiftId       当前班次id
     * @param primaryUserId 主值班人员id
     * @param backupUserId  备值班人员id
     * @param excludeId     修改时排除的排班主键，新增时传null
     */
    private void checkConflict(Long areaId, LocalDate dutyDate, Long shiftId,
                               Long primaryUserId, Long backupUserId, Long excludeId) {
        Set<Long> userIds = new LinkedHashSet<>();
        if (primaryUserId != null) {
            userIds.add(primaryUserId);
        }
        if (backupUserId != null) {
            userIds.add(backupUserId);
        }
        if (userIds.isEmpty()) {
            return;
        }

        DutyShift currentShift = dutyShiftDao.getById(shiftId);
        List<DutySchedule> sameDate = dutyScheduleDao.listByDate(dutyDate);
        for (DutySchedule other : sameDate) {
            if (Objects.equals(other.getId(), excludeId) || Objects.equals(other.getAreaId(), areaId)) {
                continue;
            }
            DutyShift otherShift = dutyShiftDao.getById(other.getShiftId());
            if (otherShift == null) {
                continue;
            }
            boolean timeConflict = Objects.equals(other.getShiftId(), shiftId)
                || isTimeOverlap(currentShift, otherShift);
            if (!timeConflict) {
                continue;
            }
            Set<Long> otherUsers = new LinkedHashSet<>();
            if (other.getPrimaryUserId() != null) {
                otherUsers.add(other.getPrimaryUserId());
            }
            if (other.getBackupUserId() != null) {
                otherUsers.add(other.getBackupUserId());
            }
            Set<Long> conflictUsers = new LinkedHashSet<>(userIds);
            conflictUsers.retainAll(otherUsers);
            if (conflictUsers.isEmpty()) {
                continue;
            }
            String userNames = resolveUserNames(conflictUsers).stream().collect(Collectors.joining("、"));
            String areaName = resolveAreaName(other.getAreaId());
            throw ServiceException.of(StrUtil.format(
                "排班冲突：{} 在 {} 的「{}」已被排到值班区域「{}」",
                userNames, dutyDate, otherShift.getShiftName(), areaName));
        }
    }

    /**
     * 判断两个班次时间区间是否重叠（按当天分钟数计算，跨天班次结束时间加一天）。
     *
     * @param a 班次A
     * @param b 班次B
     * @return 重叠返回true
     */
    private boolean isTimeOverlap(DutyShift a, DutyShift b) {
        int aStart = toMinutes(a.getStartTime());
        int aEnd = toMinutes(a.getEndTime()) + (isCrossDay(a) ? 24 * 60 : 0);
        int bStart = toMinutes(b.getStartTime());
        int bEnd = toMinutes(b.getEndTime()) + (isCrossDay(b) ? 24 * 60 : 0);
        return aStart < bEnd && bStart < aEnd;
    }

    /**
     * 校验主备人员至少一人且不能相同。
     *
     * @param primaryUserId 主值班人员id
     * @param backupUserId  备值班人员id
     */
    private void checkUsers(Long primaryUserId, Long backupUserId) {
        if (primaryUserId == null && backupUserId == null) {
            throw ServiceException.of("主值班人员与备值班人员至少填写一人");
        }
        if (primaryUserId != null && Objects.equals(primaryUserId, backupUserId)) {
            throw ServiceException.of("主值班人员与备值班人员不能相同");
        }
    }

    /**
     * 校验区域和班次存在。
     *
     * @param areaId  区域id
     * @param shiftId 班次id
     */
    private void checkAreaAndShiftExist(Long areaId, Long shiftId) {
        if (!dutyAreaDao.exists(areaId)) {
            throw ServiceException.of("值班区域不存在: " + areaId);
        }
        if (!dutyShiftDao.exists(shiftId)) {
            throw ServiceException.of("班次不存在: " + shiftId);
        }
    }

    /**
     * 业务对象转实体。
     *
     * @param bo 排班业务对象
     * @return 排班实体
     */
    private DutySchedule boToEntity(DutyScheduleBo bo) {
        DutySchedule entity = new DutySchedule();
        entity.setId(bo.getId());
        entity.setAreaId(bo.getAreaId());
        entity.setShiftId(bo.getShiftId());
        entity.setDutyDate(bo.getDutyDate());
        entity.setPrimaryUserId(bo.getPrimaryUserId());
        entity.setBackupUserId(bo.getBackupUserId());
        return entity;
    }

    /**
     * 实体列表转视图列表，填充区域/班次/人员名称。
     *
     * @param entities 排班实体列表
     * @return 视图列表
     */
    private List<DutyScheduleVo> convertToVoList(List<DutySchedule> entities) {
        if (CollUtil.isEmpty(entities)) {
            return List.of();
        }
        Map<Long, DutyArea> areaMap = areaMapByIds(entities.stream().map(DutySchedule::getAreaId).toList());
        Map<Long, DutyShift> shiftMap = shiftMapByIds(entities.stream().map(DutySchedule::getShiftId).toList());
        Set<Long> userIds = new LinkedHashSet<>();
        entities.forEach(e -> {
            if (e.getPrimaryUserId() != null) {
                userIds.add(e.getPrimaryUserId());
            }
            if (e.getBackupUserId() != null) {
                userIds.add(e.getBackupUserId());
            }
        });
        Map<Long, String> userNameMap = userNameMapByIds(userIds);

        return entities.stream().map(entity -> {
            DutyScheduleVo vo = new DutyScheduleVo();
            vo.setId(entity.getId());
            vo.setAreaId(entity.getAreaId());
            DutyArea area = areaMap.get(entity.getAreaId());
            vo.setAreaName(area == null ? String.valueOf(entity.getAreaId()) : area.getAreaName());
            vo.setShiftId(entity.getShiftId());
            DutyShift shift = shiftMap.get(entity.getShiftId());
            if (shift != null) {
                vo.setShiftName(shift.getShiftName());
                vo.setStartTime(shift.getStartTime() == null ? null : shift.getStartTime().toString());
                vo.setEndTime(shift.getEndTime() == null ? null : shift.getEndTime().toString());
                vo.setCrossDay(shift.getCrossDay());
            }
            vo.setDutyDate(entity.getDutyDate());
            vo.setPrimaryUserId(entity.getPrimaryUserId());
            vo.setPrimaryUserName(userNameMap.get(entity.getPrimaryUserId()));
            vo.setBackupUserId(entity.getBackupUserId());
            vo.setBackupUserName(userNameMap.get(entity.getBackupUserId()));
            return vo;
        }).collect(Collectors.toList());
    }

    /**
     * 构建在岗视图对象。
     *
     * @param schedule 排班记录
     * @param shift    班次
     * @return 在岗视图
     */
    private CurrentDutyVo buildCurrentDutyVo(DutySchedule schedule, DutyShift shift) {
        CurrentDutyVo vo = new CurrentDutyVo();
        vo.setAreaId(schedule.getAreaId());
        vo.setAreaName(resolveAreaName(schedule.getAreaId()));
        vo.setShiftId(shift.getId());
        vo.setShiftName(shift.getShiftName());
        vo.setStartTime(shift.getStartTime());
        vo.setEndTime(shift.getEndTime());
        vo.setCrossDay(shift.getCrossDay());
        vo.setPrimaryUserId(schedule.getPrimaryUserId());
        vo.setBackupUserId(schedule.getBackupUserId());
        Map<Long, String> names = userNameMapByIds(new LinkedHashSet<>(List.of(
            schedule.getPrimaryUserId(), schedule.getBackupUserId())));
        vo.setPrimaryUserName(names.get(schedule.getPrimaryUserId()));
        vo.setBackupUserName(names.get(schedule.getBackupUserId()));
        vo.setDutyUserNames(List.of(names.get(schedule.getPrimaryUserId()), names.get(schedule.getBackupUserId()))
            .stream().filter(Objects::nonNull).distinct().toList());
        return vo;
    }

    /**
     * 批量解析区域名称。
     *
     * @param areaId 区域id
     * @return 区域名称
     */
    private String resolveAreaName(Long areaId) {
        DutyArea area = dutyAreaDao.getById(areaId);
        return area == null ? String.valueOf(areaId) : area.getAreaName();
    }

    /**
     * 批量解析用户姓名。
     *
     * @param userIds 用户id集合
     * @return 姓名集合
     */
    private List<String> resolveUserNames(Collection<Long> userIds) {
        return new ArrayList<>(userNameMapByIds(new LinkedHashSet<>(userIds)).values());
    }

    /**
     * 区域id到实体的映射。
     *
     * @param areaIds 区域id集合
     * @return 映射
     */
    private Map<Long, DutyArea> areaMapByIds(Collection<Long> areaIds) {
        if (CollUtil.isEmpty(areaIds)) {
            return Map.of();
        }
        return dutyAreaDao.listByIds(areaIds).stream()
            .collect(Collectors.toMap(DutyArea::getId, a -> a, (x, y) -> x, LinkedHashMap::new));
    }

    /**
     * 班次id到实体的映射。
     *
     * @param shiftIds 班次id集合
     * @return 映射
     */
    private Map<Long, DutyShift> shiftMapByIds(Collection<Long> shiftIds) {
        if (CollUtil.isEmpty(shiftIds)) {
            return Map.of();
        }
        return dutyShiftDao.listByIds(shiftIds).stream()
            .collect(Collectors.toMap(DutyShift::getId, s -> s, (x, y) -> x, LinkedHashMap::new));
    }

    /**
     * 用户id到姓名的映射。
     *
     * @param userIds 用户id集合
     * @return 映射
     */
    private Map<Long, String> userNameMapByIds(Collection<Long> userIds) {
        Set<Long> distinctIds = userIds == null ? Set.of() : new LinkedHashSet<>(userIds);
        distinctIds.removeIf(Objects::isNull);
        if (distinctIds.isEmpty()) {
            return Map.of();
        }
        return sysUserMapper.selectByIds(new ArrayList<>(distinctIds)).stream()
            .collect(Collectors.toMap(SysUser::getUserId, SysUser::getNickName, (x, y) -> x, LinkedHashMap::new));
    }

    /**
     * 是否跨天班次。
     *
     * @param shift 班次
     * @return 跨天返回true
     */
    private boolean isCrossDay(DutyShift shift) {
        return shift.getCrossDay() != null && shift.getCrossDay() == 1;
    }

    /**
     * 时间转当天分钟数。
     *
     * @param time 时间
     * @return 分钟数
     */
    private int toMinutes(LocalTime time) {
        return time.getHour() * 60 + time.getMinute();
    }
}
