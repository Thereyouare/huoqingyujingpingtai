package plus.ruoyi.business.framestrategy.support;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import plus.ruoyi.business.device.dao.IDeviceGroupItemDao;
import plus.ruoyi.business.device.domain.DeviceGroupItem;
import plus.ruoyi.business.framestrategy.dao.IFrameStrategyDao;
import plus.ruoyi.business.framestrategy.dao.IFrameStrategyGroupDao;
import plus.ruoyi.business.framestrategy.domain.FrameStrategy;
import plus.ruoyi.business.framestrategy.domain.FrameStrategyGroup;
import plus.ruoyi.business.framestrategy.domain.vo.EffectiveStrategyVo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 设备生效策略解析器
 * <p>
 * 回答一个问题：这台设备这一轮按哪条策略跑。规则是
 * 「设备所属分组 → 分组被哪条生效策略覆盖 → 命中多条取 id 最小（最早创建）→ 一条都没命中视为未配置策略」。
 * 调度一轮要对几百台设备问同一个问题，所以既提供单台 resolve，也提供一次性预取的 resolveAll。
 *
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FrameStrategyResolver {

    /** 来源：分组策略 */
    public static final String SOURCE_GROUP = "GROUP";

    private final IFrameStrategyDao strategyDao;
    private final IFrameStrategyGroupDao strategyGroupDao;
    private final IDeviceGroupItemDao deviceGroupItemDao;

    /**
     * 解析单台设备的生效策略（设备列表、任务详情等单点场景用）
     * <p>
     * 内部走批量入口只查一台，保证与调度一轮的判定口径完全一致；不要改成单独写一套 SQL。
     *
     * @param deviceId 设备主键
     * @return 生效策略，未配置策略时返回 null
     */
    public EffectiveStrategyVo resolve(Long deviceId) {
        return resolveAll(List.of(deviceId)).get(deviceId);
    }

    /**
     * 解析某个分组本身的生效策略
     * <p>
     * 与 {@link #resolve(Long)} 的区别只在于入口：设备走「设备→分组→策略」，分组直接走「分组→策略」。
     * 两条路径最终都落到同一个 resolveOne，避免「设备列表说 A 策略、分组详情说 B 策略」这种自相矛盾。
     *
     * @param groupId 分组主键
     * @return 生效策略，该分组未绑定生效策略时返回 null
     */
    public EffectiveStrategyVo resolveByGroup(Long groupId) {
        if (groupId == null) {
            return null;
        }
        Map<Long, FrameStrategy> effectiveById = effectiveGroupStrategies();

        Map<Long, List<FrameStrategyGroup>> groupIdToRelations = new HashMap<>();
        for (FrameStrategyGroup relation : strategyGroupDao.listByGroupIds(List.of(groupId))) {
            if (!effectiveById.containsKey(relation.getStrategyId())) {
                continue;
            }
            groupIdToRelations.computeIfAbsent(relation.getGroupId(), k -> new ArrayList<>()).add(relation);
        }

        DeviceGroupItem self = new DeviceGroupItem();
        self.setGroupId(groupId);
        return resolveOne(groupId, List.of(self), groupIdToRelations, effectiveById);
    }

    /**
     * 批量解析（一次把「设备-分组」「分组-策略」「生效策略」全读进内存，避免 N+1）
     * <p>
     * 调度一轮要对几百台设备问同一个问题，所以固定三条查询而不是每台设备各查一遍。
     * 停用/草稿策略在启动时就被剔掉，挂在它们下面的分组等同于没有绑定策略。
     *
     * @param deviceIds 设备主键集合
     * @return 设备主键 → 生效策略（未配置策略的设备不出现在结果里）
     */
    public Map<Long, EffectiveStrategyVo> resolveAll(Collection<Long> deviceIds) {
        if (deviceIds == null || deviceIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, FrameStrategy> effectiveById = effectiveGroupStrategies();

        Map<Long, List<FrameStrategyGroup>> groupIdToRelations = new HashMap<>();
        for (FrameStrategyGroup relation : strategyGroupDao.listAllRelations()) {
            if (!effectiveById.containsKey(relation.getStrategyId())) {
                continue;
            }
            groupIdToRelations.computeIfAbsent(relation.getGroupId(), k -> new ArrayList<>()).add(relation);
        }

        Map<Long, List<DeviceGroupItem>> deviceIdToItems = new HashMap<>();
        for (DeviceGroupItem item : deviceGroupItemDao.listByDeviceIds(deviceIds)) {
            deviceIdToItems.computeIfAbsent(item.getDeviceId(), k -> new ArrayList<>()).add(item);
        }

        Map<Long, EffectiveStrategyVo> result = new LinkedHashMap<>(deviceIds.size());
        for (Long deviceId : deviceIds) {
            EffectiveStrategyVo vo = resolveOne(deviceId, deviceIdToItems.get(deviceId), groupIdToRelations, effectiveById);
            if (vo != null) {
                result.put(deviceId, vo);
            }
        }
        return result;
    }

    /**
     * 取当前生效的「分组级」策略，按 id 建索引
     *
     * @return 生效策略 id → 策略
     */
    private Map<Long, FrameStrategy> effectiveGroupStrategies() {
        // 关联表里可能挂着已停用/草稿策略的分组，先按「策略是否生效」过滤，停用的分组就等于没绑策略
        return strategyDao.listEffective().stream()
            .filter(s -> !Objects.equals(s.getIsGlobal(), 1))
            .collect(Collectors.toMap(FrameStrategy::getId, s -> s, (a, b) -> a));
    }

    /**
     * 单台设备的解析主体
     * <p>
     * 设备挂了多个分组时，把所有分组命中的策略放在一起比较：命中一条即用它；命中多条取最早创建的那条执行，
     * 同一分组被多条策略覆盖属正常配置，不视为冲突。
     *
     * @param deviceId           设备主键
     * @param items              设备的分组归属
     * @param groupIdToRelations 分组 → 关联行
     * @param effectiveById      生效策略
     * @return 生效策略，一个分组都没绑定生效策略时返回 null
     */
    private EffectiveStrategyVo resolveOne(Long deviceId,
                                           List<DeviceGroupItem> items,
                                           Map<Long, List<FrameStrategyGroup>> groupIdToRelations,
                                           Map<Long, FrameStrategy> effectiveById) {
        List<DeviceGroupItem> groups = items == null ? List.of() : items;
        Set<Long> matchedStrategyIds = new LinkedHashSet<>();
        Set<String> matchedGroupNames = new LinkedHashSet<>();
        for (DeviceGroupItem item : groups) {
            List<FrameStrategyGroup> relations = groupIdToRelations.get(item.getGroupId());
            if (relations == null || relations.isEmpty()) {
                continue;
            }
            for (FrameStrategyGroup relation : relations) {
                matchedStrategyIds.add(relation.getStrategyId());
                matchedGroupNames.add(relation.getGroupName());
            }
        }

        if (matchedStrategyIds.isEmpty()) {
            log.debug("设备未命中任何生效策略, deviceId={} 视为未配置", deviceId);
            return null;
        }

        List<FrameStrategy> matched = matchedStrategyIds.stream()
            .map(effectiveById::get)
            .filter(Objects::nonNull)
            // 命中多条时取 id 最小：id 是雪花号，越大越晚创建，取最小即「最早创建的策略说了算」，与「保留全局默认策略行」的约定一致
            .sorted(Comparator.comparing(FrameStrategy::getId))
            .toList();
        if (matched.isEmpty()) {
            return null;
        }

        FrameStrategy chosen = matched.get(0);
        EffectiveStrategyVo vo = fromStrategy(chosen, SOURCE_GROUP);
        vo.setMatchedGroupNames(String.join("、", matchedGroupNames));
        if (matched.size() > 1) {
            log.debug("设备命中了多条策略, deviceId={} 取最早创建的: {}", deviceId, chosen.getStrategyName());
        }
        return vo;
    }

    /**
     * 由策略行构造生效策略视图（调度按策略展开时用）
     * <p>
     * 与 {@link #resolve(Long)} 的区别在于入口：调度按策略展开时手上已经拿到策略行，
     * 不需要再走「设备→分组→策略」的解析，直接把策略行转成全量参数副本即可。
     *
     * @param strategy 策略
     * @param source   来源（分组策略 GROUP / 全局默认 GLOBAL）
     * @return 生效策略视图
     */
    public EffectiveStrategyVo of(FrameStrategy strategy, String source) {
        return fromStrategy(strategy, source);
    }

    /**
     * 由分组策略构造结果
     * <p>
     * 输出的是策略的全量参数副本，调用方只读这份副本，不再回查策略表；
     * 因此任务生成时必须先把参数写进任务快照，否则策略一改历史任务就跟着变。
     *
     * @param strategy 策略
     * @param source   来源（当前只有 GROUP）
     * @return 生效策略
     */
    private EffectiveStrategyVo fromStrategy(FrameStrategy strategy, String source) {
        EffectiveStrategyVo vo = new EffectiveStrategyVo();
        vo.setStrategyId(strategy.getId());
        vo.setStrategyName(strategy.getStrategyName());
        vo.setIsGlobal(strategy.getIsGlobal());
        vo.setSource(source);
        vo.setStatus(strategy.getStatus() == null ? null : String.valueOf(strategy.getStatus()));
        vo.setPauseAfterFail(strategy.getPauseAfterFail());
        vo.setIntervalSeconds(strategy.getIntervalSeconds());
        vo.setGrabCount(strategy.getGrabCount());
        vo.setTimeStart(strategy.getTimeStart());
        vo.setStreamType(strategy.getStreamType());
        vo.setImageWidth(strategy.getImageWidth());
        vo.setImageHeight(strategy.getImageHeight());
        vo.setImageQuality(strategy.getImageQuality());
        vo.setImageKeepDays(strategy.getImageKeepDays());
        vo.setConnectTimeout(strategy.getConnectTimeout());
        vo.setReadTimeout(strategy.getReadTimeout());
        vo.setAiConnectTimeoutSeconds(strategy.getAiConnectTimeoutSeconds());
        vo.setRetryCount(strategy.getRetryCount());
        vo.setRetryBackoffSeconds(strategy.getRetryBackoffSeconds());
        vo.setAiMinIntervalSeconds(strategy.getAiMinIntervalSeconds());
        vo.setAiConcurrency(strategy.getAiConcurrency());
        vo.setBackoffThreshold(strategy.getBackoffThreshold());
        vo.setBackoffSeconds(strategy.getBackoffSeconds());
        vo.setReuseWindowHours(strategy.getReuseWindowHours());
        vo.setImageKeepDays(strategy.getImageKeepDays());
        vo.setAlgos(strategy.getAlgos());
        vo.setAlgoIds(strategy.getAlgoIds());
        vo.setRuleIds(strategy.getRuleIds());
        return vo;
    }
}
