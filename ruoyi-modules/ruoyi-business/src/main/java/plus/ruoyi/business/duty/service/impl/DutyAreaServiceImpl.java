package plus.ruoyi.business.duty.service.impl;

import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import plus.ruoyi.business.device.dao.IDeviceGroupDao;
import plus.ruoyi.business.device.dao.IDeviceGroupItemDao;
import plus.ruoyi.business.device.dao.IDeviceInfoDao;
import plus.ruoyi.business.device.domain.DeviceGroup;
import plus.ruoyi.business.device.domain.DeviceGroupItem;
import plus.ruoyi.business.device.domain.DeviceInfo;
import plus.ruoyi.business.duty.dao.IDutyAreaDao;
import plus.ruoyi.business.duty.dao.IDutyAreaGroupDao;
import plus.ruoyi.business.duty.domain.DutyArea;
import plus.ruoyi.business.duty.domain.DutyAreaGroup;
import plus.ruoyi.business.duty.domain.bo.DutyAreaBindBo;
import plus.ruoyi.business.duty.domain.bo.DutyAreaBo;
import plus.ruoyi.business.duty.domain.vo.DutyAreaVo;
import plus.ruoyi.business.duty.service.IDutyAreaService;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 值班区域服务实现
 *
 * @author panchuang
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DutyAreaServiceImpl implements IDutyAreaService {

    /** 摄像头设备类型集合(0 IPC 1 Smart 5天翼看家IPC)，NVR不属于摄像头 */
    private static final List<Integer> CAMERA_DEVICE_TYPES = List.of(0, 1, 5);

    private final IDutyAreaDao dutyAreaDao;
    private final IDutyAreaGroupDao dutyAreaGroupDao;
    private final IDeviceGroupDao deviceGroupDao;
    private final IDeviceGroupItemDao deviceGroupItemDao;
    private final IDeviceInfoDao deviceInfoDao;

    /**
     * 分页查询值班区域。
     *
     * @param bo        查询条件
     * @param pageQuery 分页和排序参数
     * @return 值班区域分页结果，含绑定分组与设备统计
     */
    @Override
    public PageResult<DutyAreaVo> page(DutyAreaBo bo, PageQuery pageQuery) {
        PageResult<DutyAreaVo> result = dutyAreaDao.page(dutyAreaDao.buildQueryWrapper(bo), pageQuery)
            .convert(DutyAreaVo.class);
        fillGroupStats(result.getRecords(), false);
        return result;
    }

    /**
     * 获取值班区域详细信息。
     *
     * @param id 区域主键
     * @return 区域详情（含绑定分组id集合），不存在时返回null
     */
    @Override
    public DutyAreaVo get(Long id) {
        DutyArea entity = dutyAreaDao.getById(id);
        DutyAreaVo vo = MapstructUtils.convert(entity, DutyAreaVo.class);
        if (vo != null) {
            fillGroupStats(List.of(vo), true);
        }
        return vo;
    }

    /**
     * 查询全部值班区域列表（下拉选择用）。
     *
     * @return 全部区域列表
     */
    @Override
    public List<DutyAreaVo> list() {
        List<DutyAreaVo> voList = MapstructUtils.convert(dutyAreaDao.listAll(), DutyAreaVo.class);
        fillGroupStats(voList, false);
        return voList;
    }

    /**
     * 新增值班区域。
     *
     * @param bo 区域信息
     * @return 新增区域主键
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(DutyAreaBo bo) {
        if (dutyAreaDao.existsByAreaName(bo.getAreaName(), null)) {
            throw ServiceException.of("区域名称已存在: " + bo.getAreaName());
        }
        DutyArea entity = MapstructUtils.convert(bo, DutyArea.class);
        dutyAreaDao.insert(entity);
        return entity.getId();
    }

    /**
     * 修改值班区域。
     *
     * @param bo 区域信息，主键不能为空
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int update(DutyAreaBo bo) {
        if (bo.getId() == null) {
            throw ServiceException.of("值班区域ID不能为空");
        }
        if (!dutyAreaDao.exists(bo.getId())) {
            throw ServiceException.of("值班区域不存在");
        }
        if (dutyAreaDao.existsByAreaName(bo.getAreaName(), bo.getId())) {
            throw ServiceException.of("区域名称已存在: " + bo.getAreaName());
        }
        DutyArea entity = MapstructUtils.convert(bo, DutyArea.class);
        return dutyAreaDao.updateById(entity);
    }

    /**
     * 批量删除值班区域，同时解除区域的分组绑定。
     *
     * @param ids 区域主键集合
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchDelete(Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw ServiceException.of("值班区域ID集合不能为空");
        }
        dutyAreaGroupDao.deleteByAreaIds(ids);
        return dutyAreaDao.deleteByIds(ids);
    }

    /**
     * 绑定设备分组（全量替换），一个设备分组只允许归属一个值班区域。
     *
     * @param bo 区域id和分组id集合
     * @return 实际绑定分组数量
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int bindDeviceGroups(DutyAreaBindBo bo) {
        if (!dutyAreaDao.exists(bo.getAreaId())) {
            throw ServiceException.of("值班区域不存在: " + bo.getAreaId());
        }
        List<Long> groupIds = CollUtil.isEmpty(bo.getGroupIds()) ? List.of() : bo.getGroupIds();
        List<Long> distinctGroupIds = new LinkedHashSet<>(groupIds).stream().toList();
        if (CollUtil.isNotEmpty(distinctGroupIds)) {
            checkGroupsExist(distinctGroupIds);
            checkGroupsNotOccupied(distinctGroupIds, bo.getAreaId());
        }

        dutyAreaGroupDao.deleteByAreaIds(List.of(bo.getAreaId()));
        if (CollUtil.isEmpty(distinctGroupIds)) {
            return 0;
        }
        List<DutyAreaGroup> relations = distinctGroupIds.stream()
            .map(groupId -> {
                DutyAreaGroup relation = new DutyAreaGroup();
                relation.setAreaId(bo.getAreaId());
                relation.setGroupId(groupId);
                return relation;
            })
            .toList();
        dutyAreaGroupDao.batchInsert(relations);
        return relations.size();
    }

    /**
     * 修改区域状态（启用/禁用），禁用后该区域不参与告警路由。
     *
     * @param id         区域主键
     * @param areaStatus 目标状态(0禁用 1启用)
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int changeStatus(Long id, Integer areaStatus) {
        if (!dutyAreaDao.exists(id)) {
            throw ServiceException.of("值班区域不存在: " + id);
        }
        DutyArea entity = new DutyArea();
        entity.setId(id);
        entity.setAreaStatus(areaStatus);
        return dutyAreaDao.updateById(entity);
    }

    /**
     * 校验设备分组是否存在。
     *
     * @param groupIds 分组id集合
     */
    private void checkGroupsExist(List<Long> groupIds) {
        int foundCount = deviceGroupDao.listByIds(groupIds).size();
        if (foundCount != groupIds.size()) {
            throw ServiceException.of("部分设备分组不存在，请刷新后重试");
        }
    }

    /**
     * 校验设备分组未被其他值班区域占用。
     *
     * @param groupIds 分组id集合
     * @param areaId   当前区域id
     */
    private void checkGroupsNotOccupied(List<Long> groupIds, Long areaId) {
        List<DutyAreaGroup> occupied = dutyAreaGroupDao.listByGroupIdsExcludeArea(groupIds, areaId);
        if (CollUtil.isEmpty(occupied)) {
            return;
        }
        List<Long> occupiedGroupIds = occupied.stream().map(DutyAreaGroup::getGroupId).distinct().toList();
        Map<Long, String> groupNameMap = deviceGroupDao.listByIds(occupiedGroupIds).stream()
            .collect(Collectors.toMap(DeviceGroup::getId, DeviceGroup::getGroupName, (a, b) -> a, LinkedHashMap::new));
        String names = occupiedGroupIds.stream()
            .map(groupId -> groupNameMap.getOrDefault(groupId, String.valueOf(groupId)))
            .collect(Collectors.joining("、"));
        throw ServiceException.of("设备分组已被其他值班区域绑定: " + names);
    }

    /**
     * 填充区域的分组绑定信息与设备统计。
     *
     * @param voList        区域视图列表，允许为null或空
     * @param withGroupIds  是否填充分组id集合（详情页回显用）
     */
    private void fillGroupStats(List<DutyAreaVo> voList, boolean withGroupIds) {
        if (CollUtil.isEmpty(voList)) {
            return;
        }
        List<Long> areaIds = voList.stream().map(DutyAreaVo::getId).filter(Objects::nonNull).toList();
        if (CollUtil.isEmpty(areaIds)) {
            return;
        }

        List<DutyAreaGroup> relations = dutyAreaGroupDao.listByAreaIds(areaIds);
        Map<Long, List<DutyAreaGroup>> relationsByArea = relations.stream()
            .collect(Collectors.groupingBy(DutyAreaGroup::getAreaId));

        List<Long> allGroupIds = relations.stream().map(DutyAreaGroup::getGroupId).distinct().toList();
        Map<Long, String> groupNameMap = CollUtil.isEmpty(allGroupIds)
            ? Map.of()
            : deviceGroupDao.listByIds(allGroupIds).stream()
                .collect(Collectors.toMap(DeviceGroup::getId, DeviceGroup::getGroupName, (a, b) -> a, LinkedHashMap::new));
        Map<Long, List<DeviceGroupItem>> itemsByGroup = CollUtil.isEmpty(allGroupIds)
            ? Map.of()
            : deviceGroupItemDao.listByGroupIds(allGroupIds).stream()
                .collect(Collectors.groupingBy(DeviceGroupItem::getGroupId));

        for (DutyAreaVo vo : voList) {
            List<DutyAreaGroup> areaRelations = relationsByArea.getOrDefault(vo.getId(), List.of());
            List<Long> groupIds = areaRelations.stream().map(DutyAreaGroup::getGroupId).toList();
            vo.setGroupCount(groupIds.size());
            vo.setGroupNames(groupIds.stream()
                .map(groupId -> groupNameMap.getOrDefault(groupId, String.valueOf(groupId)))
                .toList());
            if (withGroupIds) {
                vo.setGroupIds(groupIds);
            }

            List<Long> deviceIds = groupIds.stream()
                .flatMap(groupId -> itemsByGroup.getOrDefault(groupId, List.of()).stream())
                .map(DeviceGroupItem::getDeviceId)
                .distinct()
                .toList();
            vo.setDeviceCount(deviceIds.size());
            vo.setCameraCount(countCameras(deviceIds));
        }
    }

    /**
     * 统计摄像头数量（IPC/Smart/天翼看家，不含NVR）。
     *
     * @param deviceIds 设备id集合
     * @return 摄像头数量
     */
    private int countCameras(List<Long> deviceIds) {
        if (CollUtil.isEmpty(deviceIds)) {
            return 0;
        }
        return (int) deviceInfoDao.listByIds(deviceIds).stream()
            .filter(device -> CAMERA_DEVICE_TYPES.contains(device.getDeviceType()))
            .count();
    }
}
