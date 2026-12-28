package plus.ruoyi.business.duty.service.impl;

import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import plus.ruoyi.business.duty.dao.IDutyScheduleDao;
import plus.ruoyi.business.duty.dao.IDutyShiftDao;
import plus.ruoyi.business.duty.domain.DutyShift;
import plus.ruoyi.business.duty.domain.bo.DutyShiftBo;
import plus.ruoyi.business.duty.domain.vo.DutyShiftVo;
import plus.ruoyi.business.duty.service.IDutyShiftService;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.core.utils.StringUtils;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.List;

/**
 * 值班班次服务实现
 *
 * @author panchuang
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DutyShiftServiceImpl implements IDutyShiftService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter TIME_FORMATTER_WITH_SEC = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final IDutyShiftDao dutyShiftDao;
    private final IDutyScheduleDao dutyScheduleDao;

    /**
     * 查询全部班次（按显示排序升序）。
     *
     * @return 班次列表
     */
    @Override
    public List<DutyShiftVo> list() {
        List<DutyShift> entities = dutyShiftDao.listAllOrderBySort();
        return MapstructUtils.convert(entities, DutyShiftVo.class);
    }

    /**
     * 新增班次。
     *
     * @param bo 班次信息
     * @return 新增班次主键
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(DutyShiftBo bo) {
        if (dutyShiftDao.existsByShiftName(bo.getShiftName(), null)) {
            throw ServiceException.of("班次名称已存在: " + bo.getShiftName());
        }
        DutyShift entity = convertToEntity(bo);
        dutyShiftDao.insert(entity);
        return entity.getId();
    }

    /**
     * 修改班次。
     *
     * @param bo 班次信息，主键不能为空
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int update(DutyShiftBo bo) {
        if (bo.getId() == null) {
            throw ServiceException.of("班次ID不能为空");
        }
        if (!dutyShiftDao.exists(bo.getId())) {
            throw ServiceException.of("班次不存在");
        }
        if (dutyShiftDao.existsByShiftName(bo.getShiftName(), bo.getId())) {
            throw ServiceException.of("班次名称已存在: " + bo.getShiftName());
        }
        DutyShift entity = convertToEntity(bo);
        return dutyShiftDao.updateById(entity);
    }

    /**
     * 批量删除班次，已有排班引用的班次不允许删除。
     *
     * @param ids 班次主键集合
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchDelete(Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw ServiceException.of("班次ID集合不能为空");
        }
        long usedCount = dutyScheduleDao.listByShiftIds(ids).size();
        if (usedCount > 0) {
            throw ServiceException.of("班次已被排班引用，不允许删除");
        }
        return dutyShiftDao.deleteByIds(ids);
    }

    /**
     * 业务对象转实体（手动解析时间字符串，避免依赖隐式转换）。
     *
     * @param bo 班次业务对象
     * @return 班次实体
     */
    private DutyShift convertToEntity(DutyShiftBo bo) {
        DutyShift entity = new DutyShift();
        entity.setId(bo.getId());
        entity.setShiftName(bo.getShiftName());
        entity.setStartTime(parseTime(bo.getStartTime(), "班次开始时间"));
        entity.setEndTime(parseTime(bo.getEndTime(), "班次结束时间"));
        entity.setCrossDay(resolveCrossDay(entity.getStartTime(), entity.getEndTime(), bo.getCrossDay()));
        entity.setSortOrder(bo.getSortOrder() == null ? 0 : bo.getSortOrder());
        entity.setRemark(bo.getRemark());
        return entity;
    }

    /**
     * 解析时间字符串，兼容 HH:mm 与 HH:mm:ss 两种格式。
     *
     * @param timeStr 时间字符串
     * @param fieldName 字段名称（报错提示用）
     * @return 时间对象
     */
    private LocalTime parseTime(String timeStr, String fieldName) {
        if (StringUtils.isBlank(timeStr)) {
            throw ServiceException.of(fieldName + "格式不正确");
        }
        String trimmed = timeStr.trim();
        try {
            return LocalTime.parse(trimmed, TIME_FORMATTER);
        } catch (Exception ignored) {
            // 先按 HH:mm 解析，失败说明可能带了秒，交给下面再试一次；最终仍失败会统一抛格式错误
        }
        try {
            return LocalTime.parse(trimmed, TIME_FORMATTER_WITH_SEC);
        } catch (Exception ignored) {
            // 两种格式都没解析成功，由下一行统一抛出可读的业务提示
        }
        throw ServiceException.of(fieldName + "格式不正确，应为 HH:mm");
    }

    /**
     * 解析跨天标识：未指定时根据结束时间小于开始时间自动判断。
     *
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @param crossDay  前端传入的跨天标识，允许为null
     * @return 跨天标识(0否 1是)
     */
    private Integer resolveCrossDay(LocalTime startTime, LocalTime endTime, Integer crossDay) {
        if (crossDay != null) {
            return crossDay;
        }
        return endTime.isBefore(startTime) ? 1 : 0;
    }
}
