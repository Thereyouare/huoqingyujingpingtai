package plus.ruoyi.business.framestrategy.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.device.dao.IDeviceGroupDao;
import plus.ruoyi.business.device.dao.IDeviceGroupItemDao;
import plus.ruoyi.business.device.dao.IDeviceInfoDao;
import plus.ruoyi.business.device.domain.DeviceGroup;
import plus.ruoyi.business.device.domain.DeviceGroupItem;
import plus.ruoyi.business.device.domain.DeviceInfo;
import plus.ruoyi.business.framestrategy.dao.IFrameChannelStateDao;
import plus.ruoyi.business.framestrategy.domain.FrameChannelState;
import plus.ruoyi.business.framestrategy.domain.bo.FrameStrategyBo;
import plus.ruoyi.business.framestrategy.domain.vo.EffectiveStrategyVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameOverviewSummaryVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameOverviewVo;
import plus.ruoyi.business.framestrategy.enums.FrameRunStatusEnum;
import plus.ruoyi.business.framestrategy.service.IFrameOverviewService;
import plus.ruoyi.business.framestrategy.support.FrameStrategyResolver;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.core.utils.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 抽帧策略总览服务实现
 * <p>
 * 做法是「设备为准、策略为证」：以设备清单为骨架，逐个套上生效策略与运行态，
 * 这样「没配置策略的设备」也会出现在列表里（回落全局），而不是像 join 查询那样悄悄消失。
 *
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FrameOverviewServiceImpl implements IFrameOverviewService {

    private static final String SOURCE_GROUP = "GROUP";

    private final IDeviceInfoDao deviceInfoDao;
    private final IDeviceGroupDao deviceGroupDao;
    private final IDeviceGroupItemDao deviceGroupItemDao;
    private final IFrameChannelStateDao channelStateDao;
    private final FrameStrategyResolver strategyResolver;

    /**
     * 策略总览分页
     * <p>
     * 这份数据要先拼装（设备 + 生效策略 + 运行态）才能过滤，没有一条查询条件能直接下推成 SQL，
     * 所以采用「先全量拼装、再内存过滤、最后手动切页」：设备规模是千级，这样比写一条多表 union 更好维护。
     *
     * @param bo        查询条件（设备编码/名称、策略名、分组名）
     * @param pageQuery 分页
     * @return 分页结果
     */
    @Override
    public PageResult<FrameOverviewVo> pageOverview(FrameStrategyBo bo, PageQuery pageQuery) {
        List<FrameOverviewVo> all = buildAll(bo);
        int pageNum = pageQuery == null || pageQuery.getPageNum() == null ? 1 : pageQuery.getPageNum();
        int pageSize = pageQuery == null || pageQuery.getPageSize() == null ? all.size() : pageQuery.getPageSize();
        int from = Math.min((pageNum - 1) * pageSize, all.size());
        int to = Math.min(from + pageSize, all.size());
        return new PageResult<>(new ArrayList<>(all.subList(from, to)), all.size());
    }

    /**
     * 总览汇总（页面顶部的统计数字）
     * <p>
     * 各项都从同一份拼装结果里数出来，保证与下方列表行数一致：
     * 设备总数、已配置策略数（来源为分组策略）、异常暂停数；
     * 「全局默认数」= 总数 − 已配置数，即没有分组策略、靠兜底默认跑的设备。
     *
     * @return 汇总
     */
    @Override
    public FrameOverviewSummaryVo getSummary() {
        List<FrameOverviewVo> all = buildAll(new FrameStrategyBo());
        FrameOverviewSummaryVo summary = new FrameOverviewSummaryVo();
        summary.setTotalDevices(all.size());
        int configured = 0;
        int paused = 0;
        // 各项都从同一份拼装结果里数出来，保证卡片与列表行数对得上（全局默认 = 总数 − 已配置）
        for (FrameOverviewVo vo : all) {
            if (SOURCE_GROUP.equals(vo.getStrategySource())) {
                configured++;
            }
            if (FrameRunStatusEnum.ABNORMAL_PAUSE.getCode().equals(vo.getRunStatus())) {
                paused++;
            }
        }
        summary.setConfiguredCount(configured);
        summary.setGlobalCount(all.size() - configured);
        summary.setPausedCount(paused);
        return summary;
    }

    /**
     * 导出策略总览
     * <p>
     * 与列表共用同一套拼装与过滤逻辑，导出的是过滤后的全量，不受分页影响。
     *
     * @param bo 查询条件
     * @return 列表
     */
    @Override
    public List<FrameOverviewVo> exportOverview(FrameStrategyBo bo) {
        return buildAll(bo);
    }

    /**
     * 拼装全部设备的策略视图（总览与导出共用）
     *
     * @param bo 查询条件
     * @return 列表
     */
    private List<FrameOverviewVo> buildAll(FrameStrategyBo bo) {
        List<DeviceInfo> devices = deviceInfoDao.listAll();
        if (devices.isEmpty()) {
            return List.of();
        }
        // 一次性预取：生效策略、分组名、运行态各查一遍，避免每台设备各查一次（N+1）
        List<Long> deviceIds = devices.stream().map(DeviceInfo::getId).toList();
        Map<Long, EffectiveStrategyVo> strategyMap = strategyResolver.resolveAll(deviceIds);
        Map<Long, String> groupNames = loadGroupNames(deviceIds);
        Map<Long, FrameChannelState> stateMap = new HashMap<>();
        for (FrameChannelState state : channelStateDao.listAllState()) {
            stateMap.put(state.getDeviceId(), state);
        }

        List<FrameOverviewVo> list = new ArrayList<>(devices.size());
        for (DeviceInfo device : devices) {
            EffectiveStrategyVo strategy = strategyMap.get(device.getId());
            FrameChannelState state = stateMap.get(device.getId());
            FrameOverviewVo vo = new FrameOverviewVo();
            vo.setDeviceId(device.getId());
            vo.setDeviceCode(device.getDeviceId());
            vo.setDeviceName(device.getDeviceName());
            vo.setGroupNames(groupNames.getOrDefault(device.getId(), ""));
            if (strategy == null) {
                // 设备所在分组没有绑定生效策略：页面要能看出来，别显示成空白让人以为在跑
                vo.setStrategyName("未配置抽帧策略");
                vo.setStrategySource("");
                vo.setStrategySourceName("");
                vo.setRunStatusName("未参与调度");
            } else {
                vo.setStrategyId(strategy.getStrategyId());
                vo.setStrategyName(strategy.getStrategyName());
                vo.setStrategySource(strategy.getSource());
                vo.setStrategySourceName(SOURCE_GROUP.equals(strategy.getSource()) ? "分组策略" : "全局默认");
                vo.setIntervalSeconds(strategy.getIntervalSeconds());
            }
            if (state != null) {
                vo.setRunStatus(state.getRunStatus());
                vo.setRunStatusName(FrameRunStatusEnum.labelOf(state.getRunStatus()));
                vo.setLastGrabTime(state.getLastGrabTime());
                vo.setLastResult(state.getLastResult());
            } else {
                vo.setRunStatus(FrameRunStatusEnum.NORMAL.getCode());
                vo.setRunStatusName(FrameRunStatusEnum.NORMAL.getLabel());
            }
            if (matchFilter(vo, bo)) {
                list.add(vo);
            }
        }
        return list;
    }

    /**
     * 内存过滤（查询项都落在设备与策略的拼装结果上，没有一条能直接变成 SQL 条件）
     *
     * @param vo 行
     * @param bo 查询条件
     * @return 是否保留
     */
    private boolean matchFilter(FrameOverviewVo vo, FrameStrategyBo bo) {
        if (bo == null) {
            return true;
        }
        String search = bo.getSearchValue();
        if (StringUtils.isNotBlank(search)) {
            String text = (vo.getDeviceCode() == null ? "" : vo.getDeviceCode())
                + (vo.getDeviceName() == null ? "" : vo.getDeviceName());
            if (!text.contains(search)) {
                return false;
            }
        }
        if (StringUtils.isNotBlank(bo.getStrategyName()) && (vo.getStrategyName() == null
            || !vo.getStrategyName().contains(bo.getStrategyName()))) {
            return false;
        }
        if (StringUtils.isNotBlank(bo.getGroupName()) && (vo.getGroupNames() == null
            || !vo.getGroupNames().contains(bo.getGroupName()))) {
            return false;
        }
        return true;
    }

    /**
     * 读设备分组名
     *
     * @param deviceIds 设备主键
     * @return 设备 → 分组名串
     */
    private Map<Long, String> loadGroupNames(List<Long> deviceIds) {
        Map<Long, String> result = new HashMap<>();
        Map<Long, List<Long>> deviceToGroups = new HashMap<>();
        // 先一次性把「设备→分组」与「分组→名称」读全，再拼「设备→分组名串」，避免逐台回表
        for (DeviceGroupItem item : deviceGroupItemDao.listByDeviceIds(deviceIds)) {
            deviceToGroups.computeIfAbsent(item.getDeviceId(), k -> new ArrayList<>()).add(item.getGroupId());
        }
        List<Long> allGroupIds = deviceToGroups.values().stream().flatMap(List::stream).distinct().toList();
        if (allGroupIds.isEmpty()) {
            return result;
        }
        Map<Long, String> nameById = new HashMap<>();
        for (DeviceGroup group : deviceGroupDao.listByIds(allGroupIds)) {
            nameById.put(group.getId(), group.getGroupName());
        }
        deviceToGroups.forEach((deviceId, groupIds) -> {
            List<String> names = new ArrayList<>();
            for (Long groupId : groupIds) {
                String name = nameById.get(groupId);
                if (name != null) {
                    names.add(name);
                }
            }
            result.put(deviceId, String.join("、", names));
        });
        return result;
    }
}
