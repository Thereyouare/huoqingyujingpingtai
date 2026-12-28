package plus.ruoyi.business.nodemanage.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import plus.ruoyi.business.framestrategy.dao.IFrameTaskDao;
import plus.ruoyi.business.nodemanage.constant.NodeConstants;
import plus.ruoyi.business.nodemanage.dao.IFrameNodeDao;
import plus.ruoyi.business.nodemanage.dao.INodeEventDao;
import plus.ruoyi.business.nodemanage.dao.INodeGroupDao;
import plus.ruoyi.business.nodemanage.domain.FrameNode;
import plus.ruoyi.business.nodemanage.domain.NodeGroup;
import plus.ruoyi.business.nodemanage.domain.bo.FrameNodeBo;
import plus.ruoyi.business.nodemanage.domain.bo.NodeGroupBo;
import plus.ruoyi.business.nodemanage.domain.bo.NodeHeartbeatBo;
import plus.ruoyi.business.nodemanage.domain.vo.FrameNodeVo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeDetailVo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeEventVo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeGroupVo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeGuardPolicyVo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeHeartbeatResultVo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeMetricVo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeStatVo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeTopicSubVo;
import plus.ruoyi.business.nodemanage.enums.NodeEventTypeEnum;
import plus.ruoyi.business.nodemanage.enums.NodeMetricItemEnum;
import plus.ruoyi.business.nodemanage.enums.NodeRunStatusEnum;
import plus.ruoyi.business.nodemanage.service.IFrameNodeService;
import plus.ruoyi.business.nodemanage.service.INodeGuardService;
import plus.ruoyi.business.nodemanage.service.INodeMetricService;
import plus.ruoyi.business.nodemanage.service.INodeTopicSubService;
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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 抽帧节点服务实现
 * <p>
 * 控制面对执行端节点的登记与运维入口。节点是「拉流抽帧实际发生在哪台机器」这件事的载体：
 * 控制面只决定给哪个节点派任务、给节点下发哪些订阅主题，真正拉流的动作发生在节点上。
 * <p>
 * 本类负责四件事：
 * <ol>
 *   <li><b>登记与台账</b>：手工登记 / 心跳自动注册，维护节点名称、分组、地址、硬件规格；</li>
 *   <li><b>启停</b>：停用后调度不再给该节点派任务，停用与删除前都要确认没有在途任务；</li>
 *   <li><b>在线判定</b>：心跳超时判失联、心跳恢复判上线，运行态由定时任务和心跳共同推进；</li>
 *   <li><b>订阅下发</b>：期望订阅清单与实际订阅清单不一致时，按防抖窗口向节点下发 switchTopic 指令。</li>
 * </ol>
 * 节点编码（node_code）是心跳与任务回调的机器标识，登记后不允许修改。
 *
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FrameNodeServiceImpl implements IFrameNodeService {

    private final IFrameNodeDao frameNodeDao;
    private final INodeGroupDao nodeGroupDao;
    private final INodeEventDao nodeEventDao;
    private final NodeEventWriter nodeEventWriter;
    private final INodeMetricService nodeMetricService;
    private final IFrameTaskDao frameTaskDao;
    private final INodeTopicSubService nodeTopicSubService;
    private final INodeGuardService nodeGuardService;
    private final NodeControlClient nodeControlClient;

    /** 订阅清单补发指令的防抖窗口：同节点 60 秒内最多下发一次 */
    private static final long COMMAND_DEBOUNCE_MILLIS = 60L * 1000L;

    private static final long MILLIS_PER_SECOND = 1000L;
    private static final int DEFAULT_DETAIL_HOURS = 24;
    private static final int DETAIL_EVENT_LIMIT = 20;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    /**
     * 分页查询节点台账
     * <p>
     * 分页条件交给 DAO 的查询构造器，取回后逐行补算展示用的派生字段（在线判定、运行态名称等），
     * 这些字段不落库，只用于页面显示。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 节点分页结果
     */
    @Override
    public PageResult<FrameNodeVo> page(FrameNodeBo bo, PageQuery pageQuery) {
        PageResult<FrameNodeVo> result = frameNodeDao.page(frameNodeDao.buildQueryWrapper(bo), pageQuery)
            .convert(FrameNodeVo.class);
        result.getRecords().forEach(this::fillDerived);
        return result;
    }

    /**
     * 查询单个节点台账
     *
     * @param id 节点主键
     * @return 节点详情（含派生字段），节点不存在时抛出业务异常
     */
    @Override
    public FrameNodeVo get(Long id) {
        return fillDerived(MapstructUtils.convert(getRequired(id), FrameNodeVo.class));
    }

    /**
     * 查询节点运行详情（节点页「详情」抽屉）
     * <p>
     * 把排查一个节点要用到的四块信息一次拼齐：节点本身、实际订阅的主题、最近的节点事件、
     * 当前生效的自保策略与最终并发上限。性能采样点不在这里返回，由指标分页接口单独取，
     * 避免详情接口拖动整段历史指标。
     *
     * @param id 节点主键
     * @return 节点运行详情
     */
    @Override
    public NodeDetailVo getDetail(Long id) {
        FrameNode node = getRequired(id);
        NodeDetailVo detail = new NodeDetailVo();
        detail.setNode(fillDerived(MapstructUtils.convert(node, FrameNodeVo.class)));
        detail.setTopics(nodeTopicSubService.listByNode(id));
        detail.setEvents(listEvents(id));
        NodeGuardPolicyVo policyVo = MapstructUtils.convert(nodeGuardService.resolve(id), NodeGuardPolicyVo.class);
        detail.setPolicy(policyVo);
        detail.setEffectiveConcurrency(nodeGuardService.effectiveConcurrency(node));
        return detail;
    }

    /**
     * 手工登记节点
     * <p>
     * 用于部署前预先把节点录进台账。登记只写「已登记 + 启停状态」，运行态固定为离线、
     * 在途任务清零：节点还没发过心跳，控制面不知道它是否真的起来了，
     * 等第一次心跳进来才判为上线并补齐地址与硬件规格。
     *
     * @param bo 节点表单
     * @return 新节点主键
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(FrameNodeBo bo) {
        checkNameUnique(bo.getGroupId(), bo.getNodeName(), null);
        // 1207 R2：绑定的策略必须存在且启用，否则这台节点登记完就是「以为有保护其实没有」
        nodeGuardService.checkAssignable(bo.getGuardPolicyId());
        FrameNode node = MapstructUtils.convert(bo, FrameNode.class);
        node.setNodeCode(generateNodeCode());
        node.setEnableStatus(StringUtils.blankToDefault(bo.getEnableStatus(), DictEnableStatus.ENABLE.getValue()));
        // 手工登记只是「已登记」，等第一次心跳才算运行中
        node.setRunStatus(NodeRunStatusEnum.OFFLINE.getCode());
        node.setRunningTasks(0);
        node.setRegisterTime(DateUtils.getNowDate());
        node.setGroupName(resolveGroupName(node.getGroupId()));
        applyDefaults(node);
        frameNodeDao.insert(node);
        nodeEventWriter.record(node, NodeEventTypeEnum.REGISTER, "1", "登记节点「" + node.getNodeName() + "」，编码 " + node.getNodeCode());
        return node.getId();
    }

    /**
     * 修改节点台账
     * <p>
     * 只允许改人工维护的字段（名称、分组、启停、备注等）。节点编码与运行态由系统维护，
     * 编码即使传进来也会被还原成库里的值：编码是心跳与回调认机器的依据，改了就对不上。
     *
     * @param bo 节点表单
     * @return 影响行数
     */
    @Override
    public int update(FrameNodeBo bo) {
        FrameNode old = getRequired(bo.getId());
        checkNameUnique(bo.getGroupId(), bo.getNodeName(), bo.getId());
        // 1207 R2：改绑的策略同样要可用；未传策略（null）表示维持不变，不做拦截
        nodeGuardService.checkAssignable(bo.getGuardPolicyId());
        FrameNode node = MapstructUtils.convert(bo, FrameNode.class);
        // 编码是机器用的标识，登记后不允许改，避免心跳对不上
        node.setNodeCode(old.getNodeCode());
        node.setGroupName(resolveGroupName(node.getGroupId()));
        applyDefaults(node);
        if (StringUtils.isBlank(node.getEnableStatus())) {
            node.setEnableStatus(old.getEnableStatus());
        }
        return frameNodeDao.updateById(node);
    }

    /**
     * 批量删除节点
     * <p>
     * 先整批校验再整批删除：只要有一个节点还有在途任务就整批拒绝，
     * 否则删到一半失败会留下「部分删掉」的台账，排查时很难判断到底删到哪了。
     *
     * @param ids 节点主键集合
     * @return 删除行数
     */
    @Override
    public int batchDelete(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw ServiceException.of("请选择要删除的节点");
        }
        for (Long id : ids) {
            FrameNode node = frameNodeDao.getById(id);
            if (node == null) {
                continue;
            }
            long unfinished = frameTaskDao.countUnfinishedByNode(node.getId());
            if (unfinished > 0) {
                throw ServiceException.of("节点「" + node.getNodeName() + "」还有 " + unfinished
                    + " 个在途任务，请等任务结束后再删除");
            }
        }
        return frameNodeDao.deleteByIds(ids);
    }

    /**
     * 启用或停用节点
     * <p>
     * 停用只是让调度不再给该节点派新任务，正在跑的任务不受影响，所以停用前要拦在途任务：
     * 带着任务停用会让调度与执行端对「这台节点还能不能干活」的判断打架。
     * 停用不清运行态，心跳照常接收，重新启用后直接延续原有状态。
     *
     * @param id           节点主键
     * @param enableStatus 目标状态（0停用 / 1启用）
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int changeStatus(Long id, String enableStatus) {
        FrameNode node = getRequired(id);
        if (!"0".equals(enableStatus) && !"1".equals(enableStatus)) {
            throw ServiceException.of("启用状态取值只能是 0停用 1启用");
        }
        if ("0".equals(enableStatus)) {
            long unfinished = frameTaskDao.countUnfinishedByNode(node.getId());
            if (unfinished > 0) {
                throw ServiceException.of("节点「" + node.getNodeName() + "」还有 " + unfinished
                    + " 个在途任务，请等任务结束后再停用");
            }
        }
        FrameNode update = new FrameNode();
        update.setId(id);
        update.setEnableStatus(enableStatus);
        int rows = frameNodeDao.updateById(update);
        nodeEventWriter.record(node,
            "1".equals(enableStatus) ? NodeEventTypeEnum.ENABLE : NodeEventTypeEnum.DISABLE,
            "1", ("1".equals(enableStatus) ? "启用节点「" : "停用节点「") + node.getNodeName() + "」");
        return rows;
    }

    /**
     * 节点总览统计（节点页顶部的汇总卡片）
     * <p>
     * 一次性遍历全部节点算出：总数、在线与失联数、告警与熔断数、在途任务总数、
     * 平均 CPU 与平均内存占用。在线与否按「最后心跳时间是否超过阈值」实时判定，
     * 不看库里的运行态：定时任务判失联是分钟级的，页面上的数字不能跟着滞后。
     * 平均值为空的节点不计入分母，否则新节点还没上报硬件时会拉低平均值。
     *
     * @return 节点统计
     */
    @Override
    public NodeStatVo getStatistics() {
        List<FrameNode> nodes = frameNodeDao.list(PlusLambdaQuery.of());
        NodeStatVo vo = new NodeStatVo();
        vo.setTotalCount((long) nodes.size());
        Date now = DateUtils.getNowDate();
        long online = 0;
        long offline = 0;
        long alarm = 0;
        long fuse = 0;
        long runningTasks = 0;
        BigDecimal cpuSum = BigDecimal.ZERO;
        BigDecimal memSum = BigDecimal.ZERO;
        long cpuCount = 0;
        long memCount = 0;
        for (FrameNode node : nodes) {
            boolean isOffline = isOffline(node, now);
            if (isOffline) {
                offline++;
            } else {
                online++;
            }
            if (NodeRunStatusEnum.ALARM.getCode().equals(node.getRunStatus())) {
                alarm++;
            }
            if (NodeRunStatusEnum.FUSE.getCode().equals(node.getRunStatus())) {
                fuse++;
            }
            if (node.getRunningTasks() != null) {
                runningTasks += node.getRunningTasks();
            }
            if (node.getCpuUsage() != null) {
                cpuSum = cpuSum.add(node.getCpuUsage());
                cpuCount++;
            }
            if (node.getMemUsage() != null) {
                memSum = memSum.add(node.getMemUsage());
                memCount++;
            }
        }
        vo.setOnlineCount(online);
        vo.setOfflineCount(offline);
        vo.setAlarmCount(alarm);
        vo.setFuseCount(fuse);
        vo.setTotalRunningTasks(runningTasks);
        vo.setAvgCpuUsage(divide(cpuSum, cpuCount));
        vo.setAvgMemUsage(divide(memSum, memCount));
        return vo;
    }

    /**
     * 接收节点心跳（执行端定时上报的入口）
     * <p>
     * 一个接口承担三件事，按节点在不在台账里分支：
     * <ol>
     *   <li>台账里没有 → 首次上报即注册：分配节点编码、写入地址与硬件规格、记一条注册上线事件；</li>
     *   <li>台账里有 → 刷新心跳时间、在途任务数、资源占用；若此前判为失联，这里顺手判回正常并记恢复事件；</li>
     *   <li>无论哪条分支，只要节点刚注册或换了地址，都立刻把订阅清单推过去。</li>
     * </ol>
     * 地址必须由心跳带上来再落库：执行端自己不知道自己从哪块网卡对外，控制面没有地址就推不了指令、
     * 也取不到图。返回体里带回采集项、采集间隔与并发上限，节点据此调整下一轮的行为。
     *
     * @param bo 心跳上报内容
     * @return 心跳应答（节点编码、采集配置、并发上限、是否熔断）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public NodeHeartbeatResultVo heartbeat(NodeHeartbeatBo bo) {
        Date now = DateUtils.getNowDate();
        FrameNode node = StringUtils.isNotBlank(bo.getNodeCode())
            ? frameNodeDao.getByCode(bo.getNodeCode())
            : frameNodeDao.getByName(bo.getNodeName());
        boolean registered = false;
        boolean addressChanged = false;
        if (node == null) {
            // 首次上报即注册：节点启动时还不知道自己叫什么编码
            checkNameUnique(null, bo.getNodeName(), null);
            node = new FrameNode();
            node.setNodeCode(generateNodeCode());
            node.setNodeName(bo.getNodeName());
            node.setHostIp(bo.getHostIp());
            node.setEnableStatus(DictEnableStatus.ENABLE.getValue());
            node.setRunStatus(NodeRunStatusEnum.NORMAL.getCode());
            node.setRegisterTime(now);
            node.setRunningTasks(bo.getRunningTasks());
            applyDefaults(node);
            node.setLastHeartbeatTime(now);
            node.setCpuUsage(bo.getCpuUsage());
            node.setMemUsage(bo.getMemUsage());
            node.setDiskUsage(bo.getDiskUsage());
            node.setConsumerGroup(bo.getConsumerGroup());
            node.setSubscribeTopics(bo.getSubscribeTopics());
            // 地址与硬件规格只有首次上报时才拿得到：执行端只在这时知道自己从哪块网卡对外
            applyHardware(node, bo);
            frameNodeDao.insert(node);
            // 采集项、频率、并发上限走建表默认值，重新读一次才能把生效配置回给节点
            node = frameNodeDao.getById(node.getId());
            registered = true;
        } else {
            boolean wasOffline = isOffline(node, now);
            // 地址变了说明节点换了机器或重新部署，之前那条订阅指令等于没发过，要重推一次
            addressChanged = !StringUtils.equals(node.getHostIp(), bo.getHostIp())
                || !Objects.equals(node.getHostPort(), bo.getHostPort());
            FrameNode update = new FrameNode();
            update.setId(node.getId());
            update.setNodeName(bo.getNodeName());
            update.setHostIp(bo.getHostIp());
            update.setLastHeartbeatTime(now);
            update.setRunningTasks(bo.getRunningTasks());
            update.setCpuUsage(bo.getCpuUsage());
            update.setMemUsage(bo.getMemUsage());
            update.setDiskUsage(bo.getDiskUsage());
            update.setConsumerGroup(bo.getConsumerGroup());
            if (StringUtils.isNotBlank(bo.getSubscribeTopics())) {
                update.setSubscribeTopics(bo.getSubscribeTopics());
            }
            // 地址与硬件规格每轮都刷新：换网卡、加内存之后控制面要能看见
            applyHardware(update, bo);
            // 失联节点重新上报即视为恢复；熔断 / 恢复中的状态由过载判定继续维持
            if (wasOffline) {
                update.setRunStatus(NodeRunStatusEnum.NORMAL.getCode());
            }
            frameNodeDao.updateById(update);
            node = frameNodeDao.getById(node.getId());
            if (wasOffline) {
                nodeEventWriter.recordSystem(node, NodeEventTypeEnum.ONLINE, "1",
                    "节点「" + node.getNodeName() + "」心跳恢复");
            }
        }
        if (registered) {
            nodeEventWriter.recordSystem(node, NodeEventTypeEnum.ONLINE, "1",
                "节点「" + node.getNodeName() + "」首次注册并上线，编码 " + node.getNodeCode());
        }
        // 首次注册（或换了地址）要立刻把订阅清单推过去：执行端在收到指令前不启消费者，
        // 不推它就永远收不到任务，看起来像「节点在线但什么都不干」
        pushSubscribeIfNeeded(node, now, registered || addressChanged);
        NodeHeartbeatResultVo result = new NodeHeartbeatResultVo();
        result.setNodeId(node.getId());
        result.setNodeCode(node.getNodeCode());
        result.setMetricItems(node.getMetricItems());
        result.setMetricInterval(node.getMetricInterval());
        result.setMaxConcurrency(nodeGuardService.effectiveConcurrency(node));
        result.setFused(NodeRunStatusEnum.FUSE.getCode().equals(node.getRunStatus()));
        return result;
    }

    /**
     * 把心跳里的硬件与地址写进节点行
     * <p>
     * 这些列是控制面发指令的前提：没有 hostIp + hostPort 就不知道往哪推，
     * 没有 imageRootDir 就不知道该去哪台机器取图。执行端不直接写这些列（心跳走库的写列白名单里没有它们），
     * 所以只能由控制面接住再落库。
     *
     * @param target 待写入的节点对象（新建或更新用的临时对象）
     * @param bo     心跳入参
     */
    private void applyHardware(FrameNode target, NodeHeartbeatBo bo) {
        if (StringUtils.isNotBlank(bo.getHostIp())) {
            target.setHostIp(bo.getHostIp());
        }
        if (bo.getHostPort() != null) {
            target.setHostPort(bo.getHostPort());
        }
        if (bo.getCpuCores() != null) {
            target.setCpuCores(bo.getCpuCores());
        }
        if (bo.getMemTotalMb() != null) {
            target.setMemTotal(bo.getMemTotalMb());
        }
        if (bo.getDiskFreeGb() != null) {
            target.setDiskFree(bo.getDiskFreeGb());
        }
        if (StringUtils.isNotBlank(bo.getVersion())) {
            target.setAgentVersion(bo.getVersion());
        }
        if (StringUtils.isNotBlank(bo.getImageRootDir())) {
            target.setImageRootDir(bo.getImageRootDir());
        }
        if (StringUtils.isNotBlank(bo.getSubscribedTopics())) {
            target.setActualTopics(bo.getSubscribedTopics());
        }
    }

    /**
     * 订阅清单不一致或有强制标记时下发 switchTopic
     *
     * @param node    节点（已落库，带 id 与地址）
     * @param now     当前时间
     * @param force   是否强制下发（首次注册、地址变化时为 true）
     */
    private void pushSubscribeIfNeeded(FrameNode node, Date now, boolean force) {
        String expected = StringUtils.trimToEmpty(node.getSubscribeTopics());
        String actual = StringUtils.trimToEmpty(node.getActualTopics());
        if (!force && (expected.isEmpty() || expected.equals(actual))) {
            return;
        }
        if (!force && node.getLastCommandTime() != null
            && now.getTime() - node.getLastCommandTime().getTime() < COMMAND_DEBOUNCE_MILLIS) {
            return;
        }
        if (nodeControlClient.switchTopic(node, node.getConsumerGroup())) {
            FrameNode update = new FrameNode();
            update.setId(node.getId());
            update.setLastCommandTime(now);
            frameNodeDao.updateById(update);
            node.setLastCommandTime(now);
            nodeEventWriter.recordSystem(node, NodeEventTypeEnum.COMMAND, "1",
                "已下发订阅指令：" + expected);
        } else {
            nodeEventWriter.recordSystem(node, NodeEventTypeEnum.COMMAND_FAIL, "2",
                "下发订阅指令失败：" + nodeControlClient.lastError());
        }
    }

    /**
     * 判定失联：把心跳超时的启用节点置为失联并记事件
     * <p>
     * 由定时任务调用。已经是失联态的节点直接跳过，避免每轮都重复写一遍库、刷一条事件。
     * 阈值来自 {@link NodeConstants#OFFLINE_THRESHOLD_SECONDS}，
     * 判定依据是最后心跳时间而不是运行态，因此熔断中的节点只要还在心跳就仍然算在线。
     *
     * @return 本次被判定为失联的节点数
     */
    @Override
    public int judgeOffline() {
        Date now = DateUtils.getNowDate();
        int changed = 0;
        for (FrameNode node : frameNodeDao.listEnabled()) {
            if (!isOffline(node, now) || NodeRunStatusEnum.OFFLINE.getCode().equals(node.getRunStatus())) {
                continue;
            }
            FrameNode update = new FrameNode();
            update.setId(node.getId());
            update.setRunStatus(NodeRunStatusEnum.OFFLINE.getCode());
            update.setLastOfflineTime(now);
            frameNodeDao.updateById(update);
            nodeEventWriter.recordSystem(node, NodeEventTypeEnum.OFFLINE, "2",
                "节点「" + node.getNodeName() + "」超过 " + NodeConstants.OFFLINE_THRESHOLD_SECONDS
                    + " 秒没有心跳，判定为失联");
            changed++;
        }
        return changed;
    }

    /**
     * 判定恢复：把重新有心跳的失联节点判回正常
     * <p>
     * 只处理「当前是失联态且心跳已经回来」的节点。熔断与恢复中的状态归过载自保判定，
     * 这里不碰：在控制面把一个熔断节点判成正常，等于替执行端解除了保护。
     *
     * @return 本次恢复正常的节点数
     */
    @Override
    public int judgeRecover() {
        Date now = DateUtils.getNowDate();
        int changed = 0;
        for (FrameNode node : frameNodeDao.listEnabled()) {
            if (!NodeRunStatusEnum.OFFLINE.getCode().equals(node.getRunStatus()) || isOffline(node, now)) {
                continue;
            }
            // 只把「失联」判回正常：熔断态与恢复中由过载自保自己维护（执行端按下发阈值自判），
            // 这里插手会把执行端的熔断判成恢复，等于把保护关了
            FrameNode update = new FrameNode();
            update.setId(node.getId());
            update.setRunStatus(NodeRunStatusEnum.NORMAL.getCode());
            update.setRecoverTime(now);
            frameNodeDao.updateById(update);
            nodeEventWriter.recordSystem(node, NodeEventTypeEnum.ONLINE, "1",
                "节点「" + node.getNodeName() + "」心跳恢复");
            changed++;
        }
        return changed;
    }

    /**
     * 巡检并补发订阅清单
     * <p>
     * 期望清单（控制面维护）与实际清单（节点心跳上报）不一致就下发一次 switchTopic。
     * 两种不一致都要处理：控制面改了清单但节点还没收到，以及节点重启后实际订阅被重置。
     * 失联节点跳过，指令发过去必然超时；同一节点在防抖窗口内不重复下发，
     * 因为「实际清单」要等下一轮心跳才会更新，不加防抖会每轮都发一次。
     *
     * @return 本次成功下发的指令数
     */
    @Override
    public int syncSubscribeTopics() {
        Date now = DateUtils.getNowDate();
        int sent = 0;
        for (FrameNode node : frameNodeDao.listEnabled()) {
            if (isOffline(node, now)) {
                // 失联节点下发指令必然失败，等它心跳回来再说
                continue;
            }
            String expected = StringUtils.trimToEmpty(node.getSubscribeTopics());
            String actual = StringUtils.trimToEmpty(node.getActualTopics());
            if (expected.equals(actual)) {
                continue;
            }
            if (node.getLastCommandTime() != null
                && now.getTime() - node.getLastCommandTime().getTime() < COMMAND_DEBOUNCE_MILLIS) {
                // 防抖：两边配置都没问题时靠「实际清单」对齐需要几轮心跳，60 秒内不重复下发
                continue;
            }
            if (nodeControlClient.switchTopic(node, node.getConsumerGroup())) {
                FrameNode update = new FrameNode();
                update.setId(node.getId());
                update.setLastCommandTime(now);
                frameNodeDao.updateById(update);
                nodeEventWriter.recordSystem(node, NodeEventTypeEnum.COMMAND, "1",
                    "订阅清单不一致，已下发 switchTopic：" + expected);
                sent++;
            } else {
                nodeEventWriter.recordSystem(node, NodeEventTypeEnum.COMMAND_FAIL, "2",
                    "下发 switchTopic 失败：" + nodeControlClient.lastError());
            }
        }
        return sent;
    }

    /**
     * 手工下发订阅清单（运维直接操作某台节点时使用）
     * <p>
     * 先把期望清单写回台账再下发指令，顺序不能反：不先落库的话，下一轮巡检读到的还是旧值，
     * 会再发一遍同样的指令，页面上的「实际清单」也会永远对不上表。
     * 传空清单表示让节点停止订阅。下发结果无论成败都记一条节点事件，便于事后核对是谁在什么时候改的。
     *
     * @param nodeId 节点主键
     * @param topics 期望订阅的主题清单（逗号分隔，可为空表示停止订阅）
     * @param reason 操作原因（只写进事件记录，便于追溯）
     * @return 下发是否成功；节点不存在时返回 false
     */
    @Override
    public boolean pushSubscribe(Long nodeId, String topics, String reason) {
        FrameNode node = frameNodeDao.getById(nodeId);
        if (node == null) {
            return false;
        }
        String normalized = StringUtils.trimToEmpty(topics);
        // 先把期望值写回表：不写的话下一轮巡检看到表里还是旧值，会再发一遍同样的指令，
        // 而且「实际清单」永远对不上表，节点页的对账列会一直显示「待对齐」
        FrameNode update = new FrameNode();
        update.setId(node.getId());
        update.setSubscribeTopics(normalized);
        frameNodeDao.updateById(update);
        node.setSubscribeTopics(normalized);

        Date now = DateUtils.getNowDate();
        boolean ok = nodeControlClient.switchTopic(node, node.getConsumerGroup());
        String detail = ok
            ? "手动下发订阅清单：" + (normalized.isEmpty() ? "停止订阅" : normalized)
                + (StringUtils.isBlank(reason) ? "" : "（原因：" + reason + "）")
            : "手动下发订阅清单失败：" + nodeControlClient.lastError();
        nodeEventWriter.recordSystem(node, ok ? NodeEventTypeEnum.COMMAND : NodeEventTypeEnum.COMMAND_FAIL,
            ok ? "1" : "2", detail);
        if (ok) {
            FrameNode touch = new FrameNode();
            touch.setId(node.getId());
            touch.setLastCommandTime(now);
            frameNodeDao.updateById(touch);
        }
        return ok;
    }

    /**
     * 查询节点分组树
     * <p>
     * 分组是两级结构（顶级 + 子级），返回时按两级组装，并把每组的节点数一并算出来给页面展示。
     *
     * @return 顶级分组列表（子级挂在 children 上）
     */
    @Override
    public List<NodeGroupVo> listGroups() {
        List<NodeGroup> groups = nodeGroupDao.listAll();
        List<NodeGroupVo> vos = new ArrayList<>();
        for (NodeGroup group : groups) {
            NodeGroupVo vo = MapstructUtils.convert(group, NodeGroupVo.class);
            vo.setNodeCount(frameNodeDao.countByGroup(group.getId()));
            vos.add(vo);
        }
        // 两级结构：parentId 为空的是顶级
        List<NodeGroupVo> roots = new ArrayList<>();
        for (NodeGroupVo vo : vos) {
            if (vo.getParentId() == null) {
                vo.setChildren(vos.stream().filter(child -> vo.getId().equals(child.getParentId())).toList());
                roots.add(vo);
            }
        }
        return roots;
    }

    /**
     * 新增节点分组
     * <p>
     * 同一父级下分组名不能重复，跨父级可以同名——分组常按机房或区域命名，不同父级下重名是正常需求。
     *
     * @param bo 分组表单
     * @return 新分组主键
     */
    @Override
    public Long addGroup(NodeGroupBo bo) {
        checkGroupNameUnique(bo.getParentId(), bo.getGroupName(), null);
        NodeGroup group = MapstructUtils.convert(bo, NodeGroup.class);
        nodeGroupDao.insert(group);
        return group.getId();
    }

    /**
     * 修改节点分组
     *
     * @param bo 分组表单
     * @return 影响行数
     */
    @Override
    public int updateGroup(NodeGroupBo bo) {
        checkGroupNameUnique(bo.getParentId(), bo.getGroupName(), bo.getId());
        NodeGroup group = MapstructUtils.convert(bo, NodeGroup.class);
        return nodeGroupDao.updateById(group);
    }

    /**
     * 批量删除节点分组
     * <p>
     * 组下还有节点时拒绝删除：删了分组，组里的节点就变成没有归属，节点页按分组筛选会直接看不到它们。
     * 必须先让用户把节点移到其它分组。
     *
     * @param ids 分组主键集合
     * @return 删除行数
     */
    @Override
    public int batchDeleteGroup(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw ServiceException.of("请选择要删除的节点分组");
        }
        for (Long id : ids) {
            NodeGroup group = nodeGroupDao.getById(id);
            if (group == null) {
                continue;
            }
            Long nodeCount = frameNodeDao.countByGroup(id);
            if (nodeCount != null && nodeCount > 0) {
                throw ServiceException.of("分组「" + group.getGroupName() + "」下还有 " + nodeCount
                    + " 个节点，请先把节点移到其它分组");
            }
        }
        return nodeGroupDao.deleteByIds(ids);
    }

    // ===== 内部方法 =====

    /**
     * 取节点，取不到直接抛业务异常
     *
     * @param id 节点主键
     * @return 节点实体
     */
    private FrameNode getRequired(Long id) {
        if (id == null) {
            throw ServiceException.of("节点ID不能为空");
        }
        FrameNode node = frameNodeDao.getById(id);
        if (node == null) {
            throw ServiceException.of("节点不存在或已被删除");
        }
        return node;
    }

    /**
     * 取节点最近的事件记录，供详情页展示
     * <p>
     * 只取最近若干条而不是全量：事件只用于排查「这台节点最近发生了什么」，
     * 全量拉取会让详情接口随着运行时间越来越慢。
     *
     * @param nodeId 节点主键
     * @return 按时间倒序的事件列表
     */
    private List<NodeEventVo> listEvents(Long nodeId) {
        return nodeEventDao.listLatest(nodeId, DETAIL_EVENT_LIMIT).stream()
            .map(item -> MapstructUtils.convert(item, NodeEventVo.class))
            .toList();
    }

    /**
     * 补齐节点页面展示用的派生字段
     * <p>
     * 这些值都是即时算出来的、不落库：采集项与订阅清单的中文展示、
     * 距上次心跳过了多少秒、当前能不能停用（有在途任务时不允许停）。
     * 页面据此决定按钮是否可点，避免用户点了才弹出报错。
     *
     * @param vo 节点展示对象
     * @return 补完派生字段的对象
     */
    private FrameNodeVo fillDerived(FrameNodeVo vo) {
        if (vo == null) {
            return null;
        }
        vo.setMetricItemsName(String.join("/", NodeMetricItemEnum.labelListOf(vo.getMetricItems())));
        vo.setSubscribeTopicsName(StringUtils.isBlank(vo.getSubscribeTopics())
            ? "—" : vo.getSubscribeTopics());
        Date now = DateUtils.getNowDate();
        if (vo.getLastHeartbeatTime() == null) {
            vo.setOfflineSeconds(null);
        } else {
            vo.setOfflineSeconds((now.getTime() - vo.getLastHeartbeatTime().getTime()) / MILLIS_PER_SECOND);
        }
        long unfinished = frameTaskDao.countUnfinishedByNode(vo.getId());
        vo.setCanDisable(unfinished <= 0);
        return vo;
    }

    /**
     * 判断节点当前是否处于失联
     * <p>
     * 两个条件同时成立才算失联：节点是启用状态，且最后心跳距今超过阈值。
     * 已停用或从未心跳过的节点按在线处理，理由是它们本来就不该产生活动，
     * 把它们算成失联会在节点页堆一堆「离线」的红点，掩盖真正掉线的节点。
     *
     * @param node 节点
     * @param now  当前时间
     * @return 是否失联
     */
    private boolean isOffline(FrameNode node, Date now) {
        if (!DictEnableStatus.ENABLE.getValue().equals(node.getEnableStatus())) {
            return false;
        }
        if (node.getLastHeartbeatTime() == null) {
            return true;
        }
        long silent = (now.getTime() - node.getLastHeartbeatTime().getTime()) / MILLIS_PER_SECOND;
        return silent > NodeConstants.OFFLINE_THRESHOLD_SECONDS;
    }

    /**
     * 生成新的节点编码
     * <p>
     * 以「当前节点总数 + 1」作为起点向后找第一个没被占用的编码。
     * 不能用「最大编码 + 1」：节点被删除后总数会减少，编号随之回退，容易撞上仍在使用中的编码，
     * 所以这里逐个探测直到找到空位。
     *
     * @return 未被占用的节点编码
     */
    private String generateNodeCode() {
        Long total = frameNodeDao.count(PlusLambdaQuery.of());
        long seq = (total == null ? 0L : total) + 1;
        String code = formatNodeCode(seq);
        // 编号不复用：删过节点后计数可能撞上已有编码，向后找一个空的
        while (frameNodeDao.getByCode(code) != null) {
            seq++;
            code = formatNodeCode(seq);
        }
        return code;
    }

    /**
     * 节点编码 = N + 三位序号（N001、N002…）
     *
     * @param seq 序号
     * @return 节点编码
     */
    private String formatNodeCode(long seq) {
        String pattern = "%0" + NodeConstants.NODE_CODE_SEQ_WIDTH + "d";
        return NodeConstants.NODE_CODE_PREFIX + String.format(pattern, seq);
    }

    /**
     * 校验同分组内节点名称是否重复
     * <p>
     * 名称按分组判重而不是全局唯一：不同机房把节点都叫「节点1」是常态，
     * 全局唯一会逼用户起一堆「A 机房节点1」这种冗余名字。
     *
     * @param groupId   所属分组
     * @param nodeName  节点名称
     * @param excludeId 修改时排除自身
     */
    private void checkNameUnique(Long groupId, String nodeName, Long excludeId) {
        PlusLambdaQuery<FrameNode> lqw = PlusLambdaQuery.of();
        lqw.eq(FrameNode::getNodeName, nodeName);
        if (groupId != null) {
            lqw.eq(FrameNode::getGroupId, groupId);
        }
        if (excludeId != null) {
            lqw.ne(FrameNode::getId, excludeId);
        }
        if (frameNodeDao.exists(lqw)) {
            throw ServiceException.of("分组内已存在节点「" + nodeName + "」，请换一个名称");
        }
    }

    /**
     * 校验同一父级下分组名称是否重复
     *
     * @param parentId  父级分组（顶级传 null）
     * @param groupName 分组名称
     * @param excludeId 修改时排除自身
     */
    private void checkGroupNameUnique(Long parentId, String groupName, Long excludeId) {
        PlusLambdaQuery<NodeGroup> lqw = PlusLambdaQuery.of();
        lqw.eq(NodeGroup::getGroupName, groupName);
        if (parentId != null) {
            lqw.eq(NodeGroup::getParentId, parentId);
        }
        if (excludeId != null) {
            lqw.ne(NodeGroup::getId, excludeId);
        }
        if (nodeGroupDao.exists(lqw)) {
            throw ServiceException.of("同级下已存在分组「" + groupName + "」，请换一个名称");
        }
    }

    /**
     * 按分组主键取分组名，用于在节点行上冗余一份可读的分组名
     * <p>
     * 分组被删或传入不存在的分组时直接报错，而不是留空：
     * 节点落在一个查不到的分组里，页面上就只剩一个孤零零的数字主键。
     *
     * @param groupId 分组主键，可为 null 表示不分组
     * @return 分组名称
     */
    private String resolveGroupName(Long groupId) {
        if (groupId == null) {
            return null;
        }
        NodeGroup group = nodeGroupDao.getById(groupId);
        if (group == null) {
            throw ServiceException.of("所选节点分组不存在，请刷新后重选");
        }
        return group.getGroupName();
    }

    /**
     * 补最小必要值：在途任务数默认 0、启停状态默认启用
     * <p>
     * 其余可调参数（采集项、采集频率、指标保留天数、并发上限）一律交给建表默认值，
     * 代码里不再重复一份：同一参数有两处默认值，改了一处忘了另一处就会出现「看着配了却没生效」。
     *
     * @param node 节点
     */
    private void applyDefaults(FrameNode node) {
        if (node.getRunningTasks() == null) {
            node.setRunningTasks(0);
        }
        if (StringUtils.isBlank(node.getEnableStatus())) {
            node.setEnableStatus(DictEnableStatus.ENABLE.getValue());
        }
    }

    /**
     * 求平均值，保留两位小数
     * <p>
     * 分母为 0 时返回 null 而不是 0：没有任何节点上报过该指标与「占用率确实是 0」是两回事，
     * 页面显示 null 为「—」，不会误导成「节点很空闲」。
     *
     * @param sum   合计
     * @param count 参与统计的节点数
     * @return 平均值
     */
    private BigDecimal divide(BigDecimal sum, long count) {
        if (count <= 0) {
            return null;
        }
        return sum.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
    }
}
