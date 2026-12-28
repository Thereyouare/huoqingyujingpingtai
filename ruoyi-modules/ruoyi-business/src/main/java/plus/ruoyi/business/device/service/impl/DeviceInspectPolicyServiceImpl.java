package plus.ruoyi.business.device.service.impl;

import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import plus.ruoyi.business.device.dao.IDeviceGroupDao;
import plus.ruoyi.business.device.dao.IDeviceInfoDao;
import plus.ruoyi.business.device.dao.IDeviceInspectPolicyDao;
import plus.ruoyi.business.device.domain.DeviceGroup;
import plus.ruoyi.business.device.domain.DeviceInfo;
import plus.ruoyi.business.device.domain.DeviceInspectPolicy;
import plus.ruoyi.business.device.domain.bo.DeviceInspectPolicyBo;
import plus.ruoyi.business.device.domain.vo.DeviceGroupVo;
import plus.ruoyi.business.device.domain.vo.DeviceInspectPolicyVo;
import plus.ruoyi.business.device.enums.JudgeModeEnum;
import plus.ruoyi.business.device.service.IDeviceInspectPolicyService;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 设备巡检策略服务实现
 *
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DeviceInspectPolicyServiceImpl implements IDeviceInspectPolicyService {

    /** 巡检时刻展示用的时间格式 */
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    private final IDeviceInspectPolicyDao deviceInspectPolicyDao;
    private final IDeviceGroupDao deviceGroupDao;
    private final IDeviceInfoDao deviceInfoDao;

    /**
     * 分页查询巡检策略。
     *
     * @param bo        查询条件
     * @param pageQuery 分页和排序参数
     * @return 巡检策略分页结果，含关联分组与覆盖设备数量
     */
    @Override
    public PageResult<DeviceInspectPolicyVo> page(DeviceInspectPolicyBo bo, PageQuery pageQuery) {
        PageResult<DeviceInspectPolicyVo> result = deviceInspectPolicyDao
            .page(deviceInspectPolicyDao.buildQueryWrapper(bo), pageQuery)
            .convert(DeviceInspectPolicyVo.class);
        fillDerivedFields(result.getRecords());
        return result;
    }

    /**
     * 获取巡检策略详细信息。
     *
     * @param id 策略主键
     * @return 策略详情，不存在时返回null
     */
    @Override
    public DeviceInspectPolicyVo get(Long id) {
        DeviceInspectPolicy entity = deviceInspectPolicyDao.getById(id);
        DeviceInspectPolicyVo vo = MapstructUtils.convert(entity, DeviceInspectPolicyVo.class);
        if (vo != null) {
            fillDerivedFields(List.of(vo));
        }
        return vo;
    }

    /**
     * 新增巡检策略。
     *
     * @param bo 策略信息
     * @return 新增策略主键
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(DeviceInspectPolicyBo bo) {
        if (deviceInspectPolicyDao.existsByPolicyName(bo.getPolicyName(), null)) {
            throw ServiceException.of("策略名称已存在: " + bo.getPolicyName());
        }
        DeviceInspectPolicy entity = MapstructUtils.convert(bo, DeviceInspectPolicy.class);
        if (entity == null) {
            throw ServiceException.of("巡检策略数据转换失败");
        }
        deviceInspectPolicyDao.insert(entity);
        // 回写关联分组：外键在分组侧，策略保存后统一按多选结果覆盖
        bindGroups(entity.getId(), bo.getGroupIds());
        return entity.getId();
    }

    /**
     * 修改巡检策略。
     *
     * @param bo 策略信息，主键不能为空
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int update(DeviceInspectPolicyBo bo) {
        if (bo.getId() == null) {
            throw ServiceException.of("巡检策略ID不能为空");
        }
        if (!deviceInspectPolicyDao.exists(bo.getId())) {
            throw ServiceException.of("巡检策略不存在");
        }
        if (deviceInspectPolicyDao.existsByPolicyName(bo.getPolicyName(), bo.getId())) {
            throw ServiceException.of("策略名称已存在: " + bo.getPolicyName());
        }
        DeviceInspectPolicy entity = MapstructUtils.convert(bo, DeviceInspectPolicy.class);
        if (entity == null) {
            throw ServiceException.of("巡检策略数据转换失败");
        }
        int rows = deviceInspectPolicyDao.updateById(entity);
        // 分组关联可能增减，按本次提交的多选结果整体重绑
        bindGroups(bo.getId(), bo.getGroupIds());
        return rows;
    }

    /**
     * 批量删除巡检策略。
     * <p>
     * 巡检记录与明细属于历史留痕，不随策略删除而清除；
     * 但仍有分组关联本策略时禁止删除，避免分组指向已失效策略。
     *
     * @param ids 策略主键集合
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchDelete(Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw ServiceException.of("巡检策略ID集合不能为空");
        }
        Long relatedCount = deviceGroupDao.count(PlusLambdaQuery.of(DeviceGroup.class)
            .in(DeviceGroup::getInspectPolicyId, ids));
        if (relatedCount != null && relatedCount > 0) {
            throw ServiceException.of("巡检策略已被设备分组关联，请先在分组中解除关联后再删除");
        }
        return deviceInspectPolicyDao.deleteByIds(ids);
    }

    /**
     * 查询可被当前策略关联的分组列表。
     * <p>
     * 一个分组只能关联一条策略：已被其他策略关联的分组不再出现；
     * 编辑时当前策略已关联的分组仍然返回，避免保存时被误清空。
     *
     * @param policyId 当前策略主键，新增时可为null
     * @return 可用分组列表，含设备数量
     */
    @Override
    public List<DeviceGroupVo> listAvailableGroups(Long policyId) {
        PlusLambdaQuery<DeviceGroup> wrapper = PlusLambdaQuery.of(DeviceGroup.class);
        if (policyId != null) {
            wrapper.and(w -> w.isNull(DeviceGroup::getInspectPolicyId)
                .or().eq(DeviceGroup::getInspectPolicyId, policyId));
        } else {
            wrapper.isNull(DeviceGroup::getInspectPolicyId);
        }
        List<DeviceGroupVo> voList = MapstructUtils.convert(deviceGroupDao.list(wrapper), DeviceGroupVo.class);
        fillGroupDeviceCount(voList);
        return voList;
    }

    /**
     * 查询巡检策略已关联的分组列表。
     *
     * @param policyId 策略主键
     * @return 关联分组列表
     */
    @Override
    public List<DeviceGroupVo> listPolicyGroups(Long policyId) {
        if (policyId == null) {
            throw ServiceException.of("巡检策略ID不能为空");
        }
        List<DeviceGroup> groups = deviceGroupDao.list(PlusLambdaQuery.of(DeviceGroup.class)
            .eq(DeviceGroup::getInspectPolicyId, policyId));
        List<DeviceGroupVo> voList = MapstructUtils.convert(groups, DeviceGroupVo.class);
        fillGroupDeviceCount(voList);
        return voList;
    }

    /**
     * 查询全部已启用的巡检策略（定时任务使用）。
     *
     * @return 启用状态的策略列表
     */
    @Override
    public List<DeviceInspectPolicyVo> listEnabled() {
        List<DeviceInspectPolicyVo> voList = MapstructUtils.convert(deviceInspectPolicyDao.listEnabled(),
            DeviceInspectPolicyVo.class);
        fillDerivedFields(voList);
        return voList;
    }


    /**
     * 按多选结果重绑分组关联。
     * <p>
     * 分组与策略是一对多但外键在分组侧（b_device_group.inspect_policy_id），
     * 因此策略侧保存等价于：先解除本策略已关联但本次未选中的分组，再绑定本次选中的分组。
     *
     * @param policyId 策略主键
     * @param groupIds 本次选中的分组ID集合，允许为null或空表示解除全部关联
     */
    private void bindGroups(Long policyId, Collection<Long> groupIds) {
        Set<Long> targetIds = groupIds == null ? new LinkedHashSet<>() : new LinkedHashSet<>(groupIds);
        List<DeviceGroup> currentGroups = deviceGroupDao.list(PlusLambdaQuery.of(DeviceGroup.class)
            .eq(DeviceGroup::getInspectPolicyId, policyId));

        // 1. 解除本次未选中的分组（含全部取消的场景）
        //    这里必须用 lambdaUpdate().set(...)，实体 update 默认忽略 null，无法把 inspect_policy_id 置空
        List<Long> unbindIds = currentGroups.stream()
            .map(DeviceGroup::getId)
            .filter(id -> !targetIds.contains(id))
            .toList();
        if (CollUtil.isNotEmpty(unbindIds)) {
            deviceGroupDao.lambdaUpdate()
                .set(DeviceGroup::getInspectPolicyId, null)
                .in(DeviceGroup::getId, unbindIds)
                .update();
        }

        if (CollUtil.isEmpty(targetIds)) {
            return;
        }

        // 2. 校验目标分组是否存在且未被其他策略占用（一个分组只能关联一条策略）
        List<DeviceGroup> targetGroups = deviceGroupDao.listByIds(targetIds);
        if (targetGroups.size() != targetIds.size()) {
            throw ServiceException.of("部分设备分组不存在，请刷新后重试");
        }
        List<Long> occupiedIds = targetGroups.stream()
            .filter(group -> group.getInspectPolicyId() != null && !group.getInspectPolicyId().equals(policyId))
            .map(DeviceGroup::getId)
            .toList();
        if (CollUtil.isNotEmpty(occupiedIds)) {
            String names = targetGroups.stream()
                .filter(group -> occupiedIds.contains(group.getId()))
                .map(DeviceGroup::getGroupName)
                .collect(Collectors.joining("、"));
            throw ServiceException.of("以下分组已关联其他巡检策略: " + names);
        }

        // 3. 绑定本次选中的分组
        DeviceGroup bind = new DeviceGroup();
        bind.setInspectPolicyId(policyId);
        deviceGroupDao.update(bind, PlusLambdaQuery.of(DeviceGroup.class).in(DeviceGroup::getId, targetIds));
    }

    /**
     * 填充策略列表的派生字段。
     *
     * @param voList 策略视图列表，允许为null或空
     */
    private void fillDerivedFields(List<DeviceInspectPolicyVo> voList) {
        if (CollUtil.isEmpty(voList)) {
            return;
        }
        List<Long> policyIds = voList.stream()
            .map(DeviceInspectPolicyVo::getId)
            .filter(Objects::nonNull)
            .toList();
        Map<Long, List<DeviceGroup>> groupsByPolicy = policyIds.isEmpty() ? Map.of()
            : deviceGroupDao.list(PlusLambdaQuery.of(DeviceGroup.class)
                .in(DeviceGroup::getInspectPolicyId, policyIds))
            .stream()
            .filter(group -> group.getInspectPolicyId() != null)
            .collect(Collectors.groupingBy(DeviceGroup::getInspectPolicyId));

        // 一次性查出所有相关分组的设备归属，用于统计覆盖设备数
        List<Long> allGroupIds = groupsByPolicy.values().stream()
            .flatMap(List::stream)
            .map(DeviceGroup::getId)
            .toList();
        Map<Long, Long> deviceCountByGroup = allGroupIds.isEmpty() ? Map.of()
            : deviceInfoDao.list(PlusLambdaQuery.of(DeviceInfo.class).in(DeviceInfo::getGroupId, allGroupIds))
            .stream()
            .filter(device -> device.getGroupId() != null)
            .collect(Collectors.groupingBy(DeviceInfo::getGroupId, Collectors.counting()));

        for (DeviceInspectPolicyVo vo : voList) {
            vo.setJudgeModeName(judgeModeName(vo.getJudgeMode()));
            List<DeviceGroup> groups = groupsByPolicy.getOrDefault(vo.getId(), List.of());
            vo.setGroupIds(groups.stream().map(DeviceGroup::getId).toList());
            vo.setGroupNames(groups.stream().map(DeviceGroup::getGroupName).toList());
            vo.setGroupCount(groups.size());
            vo.setDeviceCount(groups.stream()
                .map(group -> deviceCountByGroup.getOrDefault(group.getId(), 0L))
                .mapToInt(Long::intValue)
                .sum());
            vo.setScheduleDesc(buildScheduleDesc(vo));
        }
    }

    /**
     * 填充分组列表的设备数量与在线状态统计。
     *
     * @param voList 分组视图列表，允许为null或空
     */
    private void fillGroupDeviceCount(List<DeviceGroupVo> voList) {
        if (CollUtil.isEmpty(voList)) {
            return;
        }
        List<Long> groupIds = voList.stream().map(DeviceGroupVo::getId).filter(Objects::nonNull).toList();
        if (CollUtil.isEmpty(groupIds)) {
            return;
        }
        Map<Long, List<DeviceInfo>> devicesByGroup = deviceInfoDao
            .list(PlusLambdaQuery.of(DeviceInfo.class).in(DeviceInfo::getGroupId, groupIds))
            .stream()
            .filter(device -> device.getGroupId() != null)
            .collect(Collectors.groupingBy(DeviceInfo::getGroupId));

        for (DeviceGroupVo vo : voList) {
            List<DeviceInfo> groupDevices = devicesByGroup.getOrDefault(vo.getId(), List.of());
            vo.setDeviceCount(groupDevices.size());
            int online = 0;
            int offline = 0;
            int disabled = 0;
            for (DeviceInfo device : groupDevices) {
                if (Integer.valueOf(0).equals(device.getDeviceStatus())) {
                    disabled++;
                } else if (Integer.valueOf(1).equals(device.getOnlineStatus())) {
                    online++;
                } else {
                    offline++;
                }
            }
            vo.setOnlineCount(online);
            vo.setOfflineCount(offline);
            vo.setDisabledCount(disabled);
        }
    }

    /**
     * 取判定方式中文名。
     *
     * @param judgeMode 判定方式编码
     * @return 中文名，编码非法时返回原值
     */
    private String judgeModeName(String judgeMode) {
        if (StringUtils.isBlank(judgeMode)) {
            return null;
        }
        JudgeModeEnum mode = JudgeModeEnum.of(judgeMode);
        return mode == null ? judgeMode : mode.getLabel();
    }

    /**
     * 生成巡检时段描述，如 08:00 / 09:00 / 10:00。
     * <p>
     * 巡检时间三要素：开始时间 + 间隔 × 次数，从开始时间起每隔间隔分钟执行一次共次数次。
     *
     * @param vo 策略视图
     * @return 时段描述，参数缺失时返回null
     */
    private String buildScheduleDesc(DeviceInspectPolicyVo vo) {
        LocalTime start = vo.getInspectStartTime();
        Integer interval = vo.getInspectIntervalMinutes();
        Integer times = vo.getInspectTimes();
        if (start == null || interval == null || times == null || times < 1) {
            return null;
        }
        List<String> points = new ArrayList<>(times);
        for (int i = 0; i < times; i++) {
            points.add(start.plusMinutes((long) interval * i).format(TIME_FORMATTER));
        }
        return String.join(" / ", points);
    }
}
