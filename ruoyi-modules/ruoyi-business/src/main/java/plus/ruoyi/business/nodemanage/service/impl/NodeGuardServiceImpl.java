package plus.ruoyi.business.nodemanage.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import plus.ruoyi.business.nodemanage.constant.NodeConstants;
import plus.ruoyi.business.nodemanage.dao.IFrameNodeDao;
import plus.ruoyi.business.nodemanage.dao.INodeGuardPolicyDao;
import plus.ruoyi.business.nodemanage.domain.FrameNode;
import plus.ruoyi.business.nodemanage.domain.NodeGuardPolicy;
import plus.ruoyi.business.nodemanage.domain.bo.NodeGuardPolicyBo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeGuardPolicyVo;
import plus.ruoyi.business.nodemanage.enums.NodeEventTypeEnum;
import plus.ruoyi.business.nodemanage.enums.NodeRunStatusEnum;
import plus.ruoyi.business.nodemanage.service.INodeGuardService;
import plus.ruoyi.business.nodemanage.support.NodeControlClient;
import plus.ruoyi.business.nodemanage.support.NodeEventWriter;
import plus.ruoyi.common.core.dict.DictEnableStatus;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.DateUtils;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;
import plus.ruoyi.common.redis.utils.RedisUtils;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 节点过载保护服务实现
 * <p>
 * 过载保护解决的是「一台抽帧节点扛不住了怎么办」：控制面按节点上报的 CPU / 内存，
 * 判定告警、熔断、恢复三种状态，并把阈值下发给节点，由节点据此暂停领取新任务。
 * <p>
 * 判定链路：指标 ≥ 熔断阈值连续 N 轮 → 熔断；≥ 告警阈值 → 告警；
 * CPU 与内存<b>同时</b>回落到各自的恢复阈值以下才解除熔断（只回落一项不算，
 * 否则会在阈值附近一天抖几十次）；落在恢复阈值与告警阈值之间时保持现状。
 * <p>
 * 状态以库为准（b_frame_node.run_status），Redis 只放「连续命中计数」与「已下发策略指纹」，
 * 不另存一份熔断标记，避免两处状态打架。
 * <p>
 * 策略不带「生效范围」：由节点登记时选择一条策略（b_frame_node.guard_policy_id），
 * 没选或所选策略被停用/删除时退回默认策略。策略改动后立即向受影响节点下发 H1 指令，
 * 同时保留定时补推，防止一次下发失败就再也不同步。
 *
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NodeGuardServiceImpl implements INodeGuardService {

    private final INodeGuardPolicyDao nodeGuardPolicyDao;
    private final IFrameNodeDao frameNodeDao;
    private final NodeEventWriter nodeEventWriter;
    private final NodeControlClient nodeControlClient;

    /** 已下发策略指纹的缓存键前缀：命中即说明阈值没变，不必重发 */
    private static final String NODE_POLICY_KEY = "node:policy:";

    private static final long MILLIS_PER_SECOND = 1000L;
    private static final int HIT_NONE = NodeConstants.HIT_NONE;
    private static final int HIT_WARN = NodeConstants.HIT_WARN;
    private static final int HIT_FUSE = NodeConstants.HIT_FUSE;

    /** 提示语里最多列出的节点名数量，再多就用「等」代替 */
    private static final int BOUND_NODE_NAME_LIMIT = 3;

    /**
     * 分页查询过载保护策略
     * <p>
     * 取回后逐行补算「被多少个节点绑定、其中有没有正在熔断的、绑定的节点叫什么」，
     * 让运维一眼看出这条策略改下去会影响谁。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 策略分页结果
     */
    @Override
    public PageResult<NodeGuardPolicyVo> page(NodeGuardPolicyBo bo, PageQuery pageQuery) {
        PageResult<NodeGuardPolicyVo> result = nodeGuardPolicyDao
            .page(nodeGuardPolicyDao.buildQueryWrapper(bo), pageQuery)
            .convert(NodeGuardPolicyVo.class);
        result.getRecords().forEach(this::fillDerived);
        return result;
    }

    /**
     * 查询单条策略详情
     *
     * @param id 策略主键
     * @return 策略详情，不存在时抛出业务异常
     */
    @Override
    public NodeGuardPolicyVo get(Long id) {
        NodeGuardPolicy policy = getRequired(id);
        return fillDerived(MapstructUtils.convert(policy, NodeGuardPolicyVo.class));
    }

    /**
     * 新增过载保护策略
     * <p>
     * 保存前校验阈值关系（熔断必须高于告警、恢复必须低于告警）与名称唯一。
     * 新建策略默认启用，但不会自动绑定到任何节点，要生效仍需在节点登记里选择。
     *
     * @param bo 策略表单
     * @return 新策略主键
     */
    @Override
    public Long add(NodeGuardPolicyBo bo) {
        validateThreshold(bo);
        checkNameUnique(bo.getPolicyName(), null);
        NodeGuardPolicy policy = MapstructUtils.convert(bo, NodeGuardPolicy.class);
        if (StringUtils.isBlank(policy.getStatus())) {
            policy.setStatus(DictEnableStatus.ENABLE.getValue());
        }
        nodeGuardPolicyDao.insert(policy);
        return policy.getId();
    }

    /**
     * 修改过载保护策略
     * <p>
     * 改完立刻把新阈值推给绑定这条策略的节点，不等定时轮询：
     * 页面上的「保存成功」必须和执行端真正用上新阈值对应得上。
     * 下发失败不影响保存结果，由定时补推与心跳链路兜底。
     *
     * @param bo 策略表单
     * @return 影响行数
     */
    @Override
    public int update(NodeGuardPolicyBo bo) {
        getRequired(bo.getId());
        validateThreshold(bo);
        checkNameUnique(bo.getPolicyName(), bo.getId());
        NodeGuardPolicy policy = MapstructUtils.convert(bo, NodeGuardPolicy.class);
        int rows = nodeGuardPolicyDao.updateById(policy);
        // 改完立刻推给绑定了这条策略的节点，别等到下一轮定时下发
        syncPolicyToNodes(bo.getId());
        return rows;
    }

    /**
     * 批量删除过载保护策略
     * <p>
     * 1207 R2：策略被节点绑定时不允许删除。以前的实现在删除后把「回落默认策略」的结果推给节点，
     * 默认策略一撤，这个回落就没有对象了，删除会让节点悄悄变成无保护状态，
     * 所以改成一整批拒绝，不做部分删除——部分成功会让用户看不出到底是哪条没删掉。
     *
     * @param ids 策略主键集合
     * @return 删除行数
     * @throws ServiceException 任一策略仍被节点绑定时
     */
    @Override
    public int batchDelete(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw ServiceException.of("请选择要删除的策略");
        }
        for (Long id : ids) {
            long bound = countBoundNodes(id);
            if (bound > 0) {
                throw ServiceException.of(boundMessage("删除", policyNameOf(id), bound, listBoundNodeNames(id, BOUND_NODE_NAME_LIMIT)));
            }
        }
        return nodeGuardPolicyDao.deleteByIds(ids);
    }

    /**
     * 启用或停用策略
     * <p>
     * 1207 R2：停用前必须确认没有节点还绑着它。停用一条策略会让绑定它的节点直接失去过载判定，
     * 这种影响面不该由用户点一下开关就静默发生，必须先解绑或改绑到别的策略。
     * 启用没有这个限制，启用后立即把阈值推给绑定节点，等定时轮询会白等一轮。
     *
     * @param id     策略主键
     * @param status 目标状态（0停用 / 1启用）
     * @return 影响行数
     */
    @Override
    public int changeStatus(Long id, String status) {
        NodeGuardPolicy policy = getRequired(id);
        if (!DictEnableStatus.ENABLE.getValue().equals(status) && !DictEnableStatus.DISABLED.getValue().equals(status)) {
            throw ServiceException.of("状态取值只能是 0停用 1启用");
        }
        if (DictEnableStatus.DISABLED.getValue().equals(status)) {
            long bound = countBoundNodes(id);
            if (bound > 0) {
                throw ServiceException.of(boundMessage("停用", policy.getPolicyName(), bound, listBoundNodeNames(id, BOUND_NODE_NAME_LIMIT)));
            }
        }
        NodeGuardPolicy update = new NodeGuardPolicy();
        update.setId(id);
        update.setStatus(status);
        int rows = nodeGuardPolicyDao.updateById(update);
        // 启用后绑定节点立刻按新阈值判定，不等定时轮询
        if (DictEnableStatus.ENABLE.getValue().equals(status)) {
            syncPolicyToNodes(id);
        }
        return rows;
    }

    /**
     * 统计绑定到指定策略的节点数量
     * <p>
     * 只统计启用中的节点：停用节点本来就不参与调度与判定，不该成为「策略不能停用」的理由，
     * 否则运维会因为一台早已下线的节点被永远锁住。
     *
     * @param policyId 策略主键
     * @return 绑定节点数
     */
    @Override
    public long countBoundNodes(Long policyId) {
        if (policyId == null) {
            return 0L;
        }
        PlusLambdaQuery<FrameNode> lqw = PlusLambdaQuery.of();
        lqw.eq(FrameNode::getGuardPolicyId, policyId);
        lqw.eq(FrameNode::getEnableStatus, DictEnableStatus.ENABLE.getValue());
        Long count = frameNodeDao.count(lqw);
        return count == null ? 0L : count;
    }

    /**
     * 取绑定到指定策略的节点名称，用于拼提示语
     *
     * @param policyId 策略主键
     * @param limit    最多取多少个名称，避免提示框被几十个节点名撑爆
     * @return 节点名称列表，按节点编码升序
     */
    @Override
    public List<String> listBoundNodeNames(Long policyId, int limit) {
        List<String> names = new ArrayList<>();
        if (policyId == null) {
            return names;
        }
        int max = limit <= 0 ? 1 : limit;
        PlusLambdaQuery<FrameNode> lqw = PlusLambdaQuery.of();
        lqw.eq(FrameNode::getGuardPolicyId, policyId);
        lqw.eq(FrameNode::getEnableStatus, DictEnableStatus.ENABLE.getValue());
        lqw.orderByAsc(FrameNode::getNodeCode);
        for (FrameNode node : frameNodeDao.list(lqw)) {
            if (names.size() >= max) {
                break;
            }
            names.add(node.getNodeName() == null ? node.getNodeCode() : node.getNodeName());
        }
        return names;
    }

    /**
     * 拼「策略正被 N 个节点使用」的提示语
     *
     * @param action    动作名（停用 / 删除）
     * @param policyName 策略名
     * @param bound     绑定节点数
     * @param nodeNames 节点名称（最多 3 个）
     * @return 提示语
     */
    private String boundMessage(String action, String policyName, long bound, List<String> nodeNames) {
        String nodes = nodeNames.isEmpty() ? "" : "（" + String.join("、", nodeNames)
            + (bound > nodeNames.size() ? " 等" : "") + "）";
        return "策略「" + policyName + "」正被 " + bound + " 个节点使用" + nodes
            + "，请先在这些节点上改绑其它策略后再" + action;
    }

    /**
     * 下拉用的策略选项（只列启用中的策略）
     * <p>
     * 停用策略不参与判定，列进下拉会出现「选了策略却完全没有保护」的情况。
     *
     * @return 策略选项列表
     */
    @Override
    public List<NodeGuardPolicyVo> listOptions() {
        List<NodeGuardPolicyVo> options = new ArrayList<>();
        for (NodeGuardPolicy policy : nodeGuardPolicyDao.listEnabled()) {
            options.add(fillDerived(MapstructUtils.convert(policy, NodeGuardPolicyVo.class)));
        }
        return options;
    }

    /**
     * 校验策略能否被节点关联，能关联时返回策略名
     * <p>
     * 只在节点登记/修改时调用。策略不存在或已停用都直接报错，不做静默回退：
     * 用户明确选了一条策略，结果系统悄悄换成默认策略，阈值与预期不符时很难查。
     *
     * @param policyId 策略主键，可为 null 表示不绑定
     * @return 策略名称；policyId 为空时返回 null
     */
    @Override
    public String checkAssignable(Long policyId) {
        if (policyId == null) {
            return null;
        }
        NodeGuardPolicy policy = nodeGuardPolicyDao.getById(policyId);
        if (policy == null) {
            throw ServiceException.of("所选的过载保护策略不存在或已被删除");
        }
        if (!DictEnableStatus.ENABLE.getValue().equals(policy.getStatus())) {
            throw ServiceException.of("过载保护策略「" + policy.getPolicyName() + "」已停用，请先启用再关联节点");
        }
        return policy.getPolicyName();
    }

    /**
     * 取策略名称用于列表回显
     * <p>
     * 与 {@link #checkAssignable(Long)} 不同，这里对已删除策略返回「已删除策略」而不是报错：
     * 节点上绑着的策略被删时，页面仍要能显示出来，否则用户只看到一个空白格，不知道发生了什么。
     *
     * @param policyId 策略主键，可为 null
     * @return 策略名称
     */
    @Override
    public String policyNameOf(Long policyId) {
        if (policyId == null) {
            return null;
        }
        NodeGuardPolicy policy = nodeGuardPolicyDao.getById(policyId);
        return policy == null ? "已删除策略" : policy.getPolicyName();
    }

    /**
     * 解析节点实际生效的过载保护策略（判定链路用）
     * <p>
     * 1207 R3：只认节点自己绑定且处于启用的策略，没有就是没有。
     * 不再回落到任何内置默认策略——兜底策略会让「谁都没给它配阈值」的节点
     * 悄悄按代码里的常量熔断，运维在页面上看不出这台节点到底受谁约束。
     * 绑定的策略被停用或删除时同样返回 null，由调用方（judge）跳过判定并打日志。
     *
     * @param nodeId 节点主键
     * @return 生效策略；节点不存在或未绑定可用策略时返回 null
     */
    @Override
    public NodeGuardPolicy resolve(Long nodeId) {
        FrameNode node = frameNodeDao.getById(nodeId);
        if (node == null) {
            return null;
        }
        Long assignedId = node.getGuardPolicyId();
        if (assignedId == null) {
            return null;
        }
        NodeGuardPolicy assigned = nodeGuardPolicyDao.getById(assignedId);
        if (assigned == null) {
            return null;
        }
        return DictEnableStatus.ENABLE.getValue().equals(assigned.getStatus()) ? assigned : null;
    }

    /**
     * 解析节点在详情页应当展示的策略
     * <p>
     * 与 {@link #resolve(Long)} 的差别只在「绑定的策略被停用」这一种情况：
     * 判定链路会把它当成无保护，页面回显的仍是用户当初绑定的那条。
     * 详情页要回答的是「这台节点绑的是哪条策略」，显示成别的策略会让用户以为自己没绑。
     *
     * @param nodeId 节点主键
     * @return 展示用策略；节点不存在或未绑定时返回 null
     */
    @Override
    public NodeGuardPolicy resolveDisplay(Long nodeId) {
        FrameNode node = frameNodeDao.getById(nodeId);
        if (node == null) {
            return null;
        }
        Long assignedId = node.getGuardPolicyId();
        if (assignedId == null) {
            return null;
        }
        return nodeGuardPolicyDao.getById(assignedId);
    }

    /**
     * 立即向单个节点下发 H1 过载指令（页面「立即下发」按钮与心跳补推共用）
     * <p>
     * 1207 R3：只为「绑定了启用中策略」的节点下发。没有可用策略时不下发空报文，
     * 否则等于用一份全 0 阈值把节点判成熔断，比不保护更糟；跳过时照样在事件里留痕，便于排查。
     *
     * @param nodeId 节点主键
     * @return 是否下发成功；节点不存在或没有可用策略时返回 false
     */
    @Override
    public boolean pushPolicy(Long nodeId) {
        FrameNode node = frameNodeDao.getById(nodeId);
        if (node == null) {
            return false;
        }
        NodeGuardPolicy policy = resolve(nodeId);
        if (policy == null) {
            // 1207 R3：没有绑定启用中的策略就不发报文，也不给执行端留一份过期阈值，事件里留痕便于排查
            nodeEventWriter.recordSystem(node, NodeEventTypeEnum.COMMAND_FAIL, "2",
                "未绑定启用中的过载保护策略，跳过 H1 指令");
            return false;
        }
        if (nodeControlClient.overload(node, buildOverloadBody(node, policy))) {
            nodeEventWriter.recordSystem(node, NodeEventTypeEnum.COMMAND, "1",
                "已下发过载阈值：" + policy.getPolicyName());
            return true;
        }
        nodeEventWriter.recordSystem(node, NodeEventTypeEnum.COMMAND_FAIL, "2",
            "下发过载阈值失败：" + nodeControlClient.lastError());
        return false;
    }

    /**
     * 定时补推：把「阈值有变化」的节点的策略重发一遍
     * <p>
     * 用策略指纹（阈值 + 并发上限）去 Redis 比对，没变就跳过。
     * 不比对就会每轮给所有节点发一遍内容完全相同的指令，节点规模一上来日志与网络都被自己刷爆。
     * 从未上报过心跳的节点跳过，它连地址都还没有，发过去必然失败。
     *
     * @return 本次成功下发数
     */
    @Override
    public int pushChangedPolicies() {
        int sent = 0;
        for (FrameNode node : frameNodeDao.listEnabled()) {
            // 离线节点下发必然失败，等它心跳回来由心跳链路补推
            if (node.getLastHeartbeatTime() == null) {
                continue;
            }
            NodeGuardPolicy policy = resolve(node.getId());
            if (policy == null) {
                continue;
            }
            String fingerprint = policyFingerprint(node, policy);
            String redisKey = NODE_POLICY_KEY + node.getId();
            String cached = RedisUtils.getCacheObject(redisKey);
            if (fingerprint.equals(cached)) {
                // 阈值没变就不下发：400 台节点每分钟一次无变化指令等于自己刷自己的日志
                continue;
            }
            if (nodeControlClient.overload(node, buildOverloadBody(node, policy))) {
                RedisUtils.setCacheObject(redisKey, fingerprint, Duration.ofDays(1));
                sent++;
            }
        }
        return sent;
    }

    /**
     * 策略变更后立即同步给受影响的节点
     * <p>
     * 页面改完阈值如果只等定时轮询，最长要等一轮才生效；这里在保存的同一个请求里推一次。
     * 1207 R3：受影响节点只有一类——当前绑定这条策略、且这条策略处于启用中的节点。
     * 不再有「停用/删除后回落到默认策略」这一类：未绑定或策略不可用的节点不受任何策略约束，
     * 也就不该被这次变更刷一遍指令。下发失败不回滚保存，交给定时轮询和心跳补推兜底。
     *
     * @param policyId 发生变更的策略主键
     * @return 成功下发数
     */
    private int syncPolicyToNodes(Long policyId) {
        int sent = 0;
        for (FrameNode node : frameNodeDao.listEnabled()) {
            if (!Objects.equals(node.getGuardPolicyId(), policyId)) {
                continue;
            }
            if (pushPolicy(node.getId())) {
                sent++;
            }
        }
        return sent;
    }

    /**
     * 组装 H1 报文
     * <p>
     * 字段名与《数据采集面》H1 一致：恢复阈值必须同时给出，
     * 否则执行端只知道什么时候熔断、不知道什么时候恢复，会一直停在熔断态。
     *
     * @param policy 生效策略
     * @return 报文
     */
    private Map<String, Object> buildOverloadBody(FrameNode node, NodeGuardPolicy policy) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("policyId", policy.getId());
        body.put("policyName", policy.getPolicyName());
        body.put("cpuWarn", policy.getCpuWarn());
        body.put("cpuFuse", policy.getCpuFuse());
        body.put("cpuRecover", policy.getCpuRecover());
        body.put("memWarn", policy.getMemWarn());
        body.put("memFuse", policy.getMemFuse());
        body.put("memRecover", policy.getMemRecover());
        body.put("continuousCount", policy.getContinuousCount());
        // 并发上限也走 H1：执行端的领取并发由控制面决定，节点登记里改完必须立刻生效
        body.put("maxConcurrency", effectiveConcurrency(node));
        return body;
    }

    /**
     * 策略指纹：只要这些值没变就不用重发
     *
     * @param policy 策略
     * @return 指纹串
     */
    private String policyFingerprint(FrameNode node, NodeGuardPolicy policy) {
        return policy.getId() + ":" + policy.getCpuWarn() + ":" + policy.getCpuFuse() + ":"
            + policy.getCpuRecover() + ":" + policy.getMemWarn() + ":" + policy.getMemFuse() + ":"
            + policy.getMemRecover() + ":" + policy.getContinuousCount() + ":"
            + effectiveConcurrency(node);
    }

    /**
     * 节点当前是否处于熔断态
     * <p>
     * 调度派任务前用它挡一道：熔断节点仍在心跳、看起来在线，但已经停止领取新任务。
     *
     * @param nodeId 节点主键
     * @return 是否熔断
     */
    @Override
    public boolean isFusable(Long nodeId) {
        FrameNode node = frameNodeDao.getById(nodeId);
        return node != null && NodeRunStatusEnum.FUSE.getCode().equals(node.getRunStatus());
    }

    /**
     * 计算节点最终生效的领取并发上限
     * <p>
     * 正常状态下就是节点登记的并发上限；处于恢复期时折半（至少保留 1）——
     * 刚解除熔断的节点如果立刻按原并发领任务，很容易被上一轮积压下来的一批任务再次压回去，
     * 折半是为了留出一轮观察窗口。这个值随 H1 指令一起下发，执行端按它控制领取速度。
     *
     * @param node 节点
     * @return 生效并发上限；节点为空或未配置时返回原值（可能为 null）
     */
    @Override
    public Integer effectiveConcurrency(FrameNode node) {
        if (node == null || node.getMaxConcurrency() == null) {
            return node == null ? null : node.getMaxConcurrency();
        }
        if (NodeRunStatusEnum.RECOVERING.getCode().equals(node.getRunStatus())) {
            // 恢复期折半，避免刚解熔断就被上一轮的积压冲回去
            int half = node.getMaxConcurrency() / NodeConstants.RECOVERING_CONCURRENCY_RATIO;
            return Math.max(1, half);
        }
        return node.getMaxConcurrency();
    }

    /**
     * 执行一轮过载判定（定时任务入口）
     * <p>
     * 逐个启用节点判断，分四种去向：
     * <ul>
     *   <li>心跳超时 → 失联，不再判过载；</li>
     *   <li>命中熔断级 → 连续命中计数 +1，达到策略要求的轮数才真正熔断，没到轮数先给告警；</li>
     *   <li>命中告警级 → 清零熔断计数并置告警（已在熔断或已在告警则不重复写）；</li>
     *   <li>两项指标都回落到恢复阈值以下 → 熔断态进恢复期，恢复期或告警态回正常。</li>
     * </ul>
     * 落在恢复阈值与告警阈值之间时保持现状：每次跨线都改一次状态，会在阈值附近反复抖动，
     * 节点页面看起来像被反复熔断。
     * <p>
     * 没有可用策略的节点直接跳过，不拿一套隐藏默认值去熔断别人的节点。
     *
     * @return 状态发生变化的节点数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int judge() {
        List<FrameNode> nodes = frameNodeDao.listEnabled();
        Date now = DateUtils.getNowDate();
        int changed = 0;
        for (FrameNode node : nodes) {
            if (isOffline(node, now)) {
                if (!NodeRunStatusEnum.OFFLINE.getCode().equals(node.getRunStatus())) {
                    applyStatus(node, NodeRunStatusEnum.OFFLINE, now, "节点超过 "
                        + NodeConstants.OFFLINE_THRESHOLD_SECONDS + " 秒没有心跳，判定为失联");
                    changed++;
                }
                continue;
            }
            NodeGuardPolicy policy = resolve(node.getId());
            if (policy == null) {
                // 1207 R3：没有绑定启用中的策略就不判定，不再用隐藏的内置阈值兜底
                log.warn("节点「{}」未绑定启用中的过载保护策略，本轮跳过判定", node.getNodeName());
                continue;
            }
            int hit = judgeLevel(node, policy);
            String current = node.getRunStatus();
            if (hit == HIT_FUSE) {
                int count = addFuseCount(node.getId());
                if (count >= (policy.getContinuousCount() == null ? 1 : policy.getContinuousCount())) {
                    if (!NodeRunStatusEnum.FUSE.getCode().equals(current)) {
                        applyStatus(node, NodeRunStatusEnum.FUSE, now, "连续 " + count + " 轮超过熔断阈值（CPU "
                            + node.getCpuUsage() + "% / 内存 " + node.getMemUsage() + "%），暂停领取新任务");
                        changed++;
                    }
                } else if (!NodeRunStatusEnum.FUSE.getCode().equals(current)) {
                    applyStatus(node, NodeRunStatusEnum.ALARM, now, "负载超过告警阈值（第 " + count
                        + " 轮，连续 " + policy.getContinuousCount() + " 轮触发熔断）");
                    changed++;
                }
            } else if (hit == HIT_WARN) {
                clearFuseCount(node.getId());
                if (!NodeRunStatusEnum.FUSE.getCode().equals(current)
                    && !NodeRunStatusEnum.ALARM.getCode().equals(current)) {
                    applyStatus(node, NodeRunStatusEnum.ALARM, now, "负载超过告警阈值（CPU "
                        + node.getCpuUsage() + "% / 内存 " + node.getMemUsage() + "%）");
                    changed++;
                }
            } else if (isRecovered(node, policy)) {
                clearFuseCount(node.getId());
                if (NodeRunStatusEnum.FUSE.getCode().equals(current)) {
                    applyStatus(node, NodeRunStatusEnum.RECOVERING, now, "CPU 与内存均已回落到恢复阈值以下，进入恢复期观察");
                    changed++;
                } else if (NodeRunStatusEnum.RECOVERING.getCode().equals(current)
                    || NodeRunStatusEnum.ALARM.getCode().equals(current)) {
                    applyStatus(node, NodeRunStatusEnum.NORMAL, now, "负载恢复正常，解除告警/熔断");
                    changed++;
                }
            }
            // 落在「恢复阈值 ~ 告警阈值」之间：保持现状，避免在阈值附近来回跳
        }
        if (changed > 0) {
            log.info("节点过载判定完成：{} 个节点状态变化", changed);
        }
        return changed;
    }

    // ===== 内部方法 =====

    /**
     * 取策略，取不到直接抛业务异常
     *
     * @param id 策略主键
     * @return 策略实体
     */
    private NodeGuardPolicy getRequired(Long id) {
        if (id == null) {
            throw ServiceException.of("策略ID不能为空");
        }
        NodeGuardPolicy policy = nodeGuardPolicyDao.getById(id);
        if (policy == null) {
            throw ServiceException.of("过载保护策略不存在或已被删除");
        }
        return policy;
    }

    /**
     * 校验三级阈值的先后关系
     * <p>
     * 两条硬约束：熔断阈值必须高于告警阈值（否则一越线就直接熔断，告警态永远不出现），
     * 恢复阈值必须低于告警阈值（否则一旦告警就再也回落不到恢复条件，告警永久挂住）。
     * 只校验用户填了的字段，未填的交给默认值。
     *
     * @param bo 策略表单
     */
    private void validateThreshold(NodeGuardPolicyBo bo) {
        if (bo.getCpuFuse() != null && bo.getCpuWarn() != null && bo.getCpuFuse() <= bo.getCpuWarn()) {
            throw ServiceException.of("CPU 熔断阈值必须大于 CPU 告警阈值，否则一超过告警就立刻熔断");
        }
        if (bo.getMemFuse() != null && bo.getMemWarn() != null && bo.getMemFuse() <= bo.getMemWarn()) {
            throw ServiceException.of("内存熔断阈值必须大于内存告警阈值，否则一超过告警就立刻熔断");
        }
        if (bo.getCpuRecover() != null && bo.getCpuWarn() != null && bo.getCpuRecover() >= bo.getCpuWarn()) {
            throw ServiceException.of("CPU 恢复阈值必须小于告警阈值，否则告警永远不会解除");
        }
        if (bo.getMemRecover() != null && bo.getMemWarn() != null && bo.getMemRecover() >= bo.getMemWarn()) {
            throw ServiceException.of("内存恢复阈值必须小于告警阈值，否则告警永远不会解除");
        }
    }

    /**
     * 策略名唯一：重名会让节点登记页的下拉无法区分
     *
     * @param policyName 策略名
     * @param excludeId  排除的策略ID（修改时传自身ID）
     */
    private void checkNameUnique(String policyName, Long excludeId) {
        if (StringUtils.isBlank(policyName)) {
            return;
        }
        PlusLambdaQuery<NodeGuardPolicy> lqw = PlusLambdaQuery.of();
        lqw.eq(NodeGuardPolicy::getPolicyName, StringUtils.trim(policyName));
        if (excludeId != null) {
            lqw.ne(NodeGuardPolicy::getId, excludeId);
        }
        if (nodeGuardPolicyDao.exists(lqw)) {
            throw ServiceException.of("已存在同名策略「" + policyName + "」，请换一个名称");
        }
    }

    /**
     * 补齐策略在页面上展示用的关联信息
     * <p>
     * 只统计「节点登记时明确选了这条策略」的节点，不包括因策略停用而回落到它的节点：
     * 页面这一列回答的是「谁在用这条策略」，回落的节点在页面上显示的是它们自己绑的策略。
     * 同时给出有没有节点正在熔断，便于判断此时改阈值的风险。
     *
     * @param vo 策略展示对象
     * @return 补完关联信息的对象
     */
    private NodeGuardPolicyVo fillDerived(NodeGuardPolicyVo vo) {
        if (vo == null) {
            return null;
        }
        Long hitCount = 0L;
        boolean hasFusing = false;
        Set<String> matchedNames = new LinkedHashSet<>();
        for (FrameNode node : frameNodeDao.list(PlusLambdaQuery.of())) {
            // 只有「节点登记时选的策略就是本条」才算关联，页面按它展示关联节点
            if (!Objects.equals(vo.getId(), node.getGuardPolicyId())) {
                continue;
            }
            hitCount++;
            if (NodeRunStatusEnum.FUSE.getCode().equals(node.getRunStatus())) {
                hasFusing = true;
            }
            matchedNames.add(node.getNodeName());
        }
        vo.setHitNodeCount(hitCount);
        vo.setHasFusingNode(hasFusing);
        vo.setBoundNodeNames(matchedNames.isEmpty() ? "—" : String.join("、", matchedNames));
        return vo;
    }

    /**
     * 判本轮命中级别
     * <p>
     * CPU 与内存只要有一项越线就算命中，取更高的一档：两项指标里任何一项打满，
     * 节点都已经拉不动流了，没必要要求两项同时越线才保护。
     *
     * @param node   节点
     * @param policy 生效策略
     * @return 2=熔断级 1=告警级 0=未命中
     */
    private int judgeLevel(FrameNode node, NodeGuardPolicy policy) {
        BigDecimal cpu = node.getCpuUsage();
        BigDecimal mem = node.getMemUsage();
        if (above(cpu, policy.getCpuFuse()) || above(mem, policy.getMemFuse())) {
            return HIT_FUSE;
        }
        if (above(cpu, policy.getCpuWarn()) || above(mem, policy.getMemWarn())) {
            return HIT_WARN;
        }
        return HIT_NONE;
    }

    /**
     * 是否已回到恢复阈值以下：CPU 与内存都要回落
     * <p>
     * 「两项都要回落」是解除熔断的唯一条件。只看一项会在「CPU 降下来了、内存还在涨」的时候解熔，
     * 节点刚领回任务又被打满，形成熔断—恢复—熔断的来回震荡。
     *
     * @param node   节点
     * @param policy 策略
     * @return true=可解除
     */
    private boolean isRecovered(FrameNode node, NodeGuardPolicy policy) {
        boolean cpuOk = belowOrEqual(node.getCpuUsage(), policy.getCpuRecover());
        boolean memOk = belowOrEqual(node.getMemUsage(), policy.getMemRecover());
        return cpuOk && memOk;
    }

    /**
     * 判断指标是否达到阈值（含等于）
     *
     * @param value 指标值
     * @param line  阈值
     * @return 是否达标
     */
    private boolean above(BigDecimal value, Integer line) {
        return value != null && line != null && value.compareTo(BigDecimal.valueOf(line)) >= 0;
    }

    /**
     * 判断指标是否已回落到阈值以下（含等于）
     * <p>
     * 取不到值时不认为「已恢复」，否则采集失败的节点会被误判成正常。
     *
     * @param value 指标值
     * @param line  阈值
     * @return 是否已回落
     */
    private boolean belowOrEqual(BigDecimal value, Integer line) {
        // 取不到值时不认为「已恢复」，否则采集失败的节点会被误判成正常
        return value != null && line != null && value.compareTo(BigDecimal.valueOf(line)) <= 0;
    }

    /**
     * 连续命中熔断阈值的计数 +1
     * <p>
     * 计数放 Redis 并设两轮判定周期的过期时间：节点重启或长时间没有心跳时计数自然归零，
     * 不会带着一份旧计数在很久以后突然凑满轮数直接熔断。
     *
     * @param nodeId 节点主键
     * @return 累加后的计数
     */
    private int addFuseCount(Long nodeId) {
        String key = NodeConstants.FUSE_COUNT_KEY_PREFIX + nodeId;
        Integer current = RedisUtils.getCacheObject(key);
        int next = current == null ? 1 : current + 1;
        RedisUtils.setCacheObject(key, next, Duration.ofSeconds(NodeConstants.GUARD_PERIOD_SECONDS * 2));
        return next;
    }

    /**
     * 清零连续命中计数
     * <p>
     * 指标回落到告警阈值以下时调用：连续命中必须是真的「连着一轮不落」，
     * 中途只要有一轮低于告警阈值就重新计数，否则偶发的几次尖峰会被误判成持续过载。
     *
     * @param nodeId 节点主键
     */
    private void clearFuseCount(Long nodeId) {
        RedisUtils.deleteObject(NodeConstants.FUSE_COUNT_KEY_PREFIX + nodeId);
    }

    /**
     * 落库新运行态并记一条节点事件
     * <p>
     * 状态与事件必须成对写：只改状态不留事件，事后就查不出「节点是在什么时候、因为什么变成熔断的」。
     * 同时按目标状态顺手维护熔断时间、恢复时间、失联时间三个时间戳。
     *
     * @param node    节点
     * @param status  目标运行态
     * @param now     当前时间
     * @param content 事件说明
     */
    private void applyStatus(FrameNode node, NodeRunStatusEnum status, Date now, String content) {
        FrameNode update = new FrameNode();
        update.setId(node.getId());
        update.setRunStatus(status.getCode());
        if (status == NodeRunStatusEnum.FUSE) {
            update.setFuseTime(now);
        } else if (status == NodeRunStatusEnum.RECOVERING) {
            update.setRecoverTime(now);
        } else if (status == NodeRunStatusEnum.OFFLINE) {
            update.setLastOfflineTime(now);
        }
        frameNodeDao.updateById(update);
        nodeEventWriter.recordSystem(node, eventTypeOf(status), levelOf(status), content);
    }

    /**
     * 运行态 → 事件类型
     *
     * @param status 运行态
     * @return 事件类型
     */
    private NodeEventTypeEnum eventTypeOf(NodeRunStatusEnum status) {
        return switch (status) {
            case ALARM -> NodeEventTypeEnum.WARN;
            case FUSE -> NodeEventTypeEnum.FUSE;
            case RECOVERING, NORMAL -> NodeEventTypeEnum.RECOVER;
            case OFFLINE -> NodeEventTypeEnum.OFFLINE;
        };
    }

    /**
     * 运行态 → 事件级别（1提示 2警告 3严重）
     *
     * @param status 运行态
     * @return 事件级别
     */
    private String levelOf(NodeRunStatusEnum status) {
        return switch (status) {
            case FUSE, OFFLINE -> "3";
            case ALARM -> "2";
            case RECOVERING, NORMAL -> "1";
        };
    }

    /**
     * 判断节点距上次心跳是否已超过失联阈值
     * <p>
     * 判定链路里失联优先于过载：一个连心跳都没有的节点，它上次上报的 CPU 内存早已过期，
     * 拿这份过期数据判熔断没有意义，只会让节点页一直停在「熔断」误导排查方向。
     *
     * @param node 节点
     * @param now  当前时间
     * @return 是否失联
     */
    private boolean isOffline(FrameNode node, Date now) {
        if (node.getLastHeartbeatTime() == null) {
            return true;
        }
        long silent = (now.getTime() - node.getLastHeartbeatTime().getTime()) / MILLIS_PER_SECOND;
        return silent > NodeConstants.OFFLINE_THRESHOLD_SECONDS;
    }
}
