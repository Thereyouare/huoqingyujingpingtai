package plus.ruoyi.business.nodemanage.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.nodemanage.constant.NodeConstants;
import plus.ruoyi.business.nodemanage.dao.IFrameNodeDao;
import plus.ruoyi.business.nodemanage.dao.INodeMetricDao;
import plus.ruoyi.business.nodemanage.domain.FrameNode;
import plus.ruoyi.business.nodemanage.domain.NodeGuardPolicy;
import plus.ruoyi.business.nodemanage.domain.NodeMetric;
import plus.ruoyi.business.nodemanage.domain.vo.NodeMetricVo;
import plus.ruoyi.business.nodemanage.enums.NodeMetricItemEnum;
import plus.ruoyi.business.nodemanage.service.INodeGuardService;
import plus.ruoyi.business.nodemanage.service.INodeMetricService;
import plus.ruoyi.business.nodemanage.support.NodeMetricCollector;
import plus.ruoyi.common.core.utils.DateUtils;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Date;
import java.util.List;

/**
 * 节点性能采集服务实现
 * <p>
 * 负责把节点机器的 CPU、内存、磁盘、网络、在途任务数按节点配置的频率采下来落库，
 * 并维护采样数据的生命周期：按节点配置的分采样、按节点配置的保留天数清理。
 * <p>
 * 采集对象只有「本进程所在机器」：每个节点进程跑自己的采集，
 * 中心服不替别人采，避免引入 SSH / agent 这类跨机通道。
 * <p>
 * 采到的最近一次指标会同时回写节点表，节点列表与顶部统计卡直接读节点表，
 * 不用为了显示一个当前占用率去扫整张采样表。
 *
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NodeMetricServiceImpl implements INodeMetricService {

    private final INodeMetricDao nodeMetricDao;
    private final IFrameNodeDao frameNodeDao;
    private final INodeGuardService nodeGuardService;
    private final NodeMetricCollector nodeMetricCollector;

    private static final int DEFAULT_HOURS = 24;
    /** 采样表格单页最多条数：PageQuery 不传 pageSize 时默认查全部，这里必须兜住 */
    private static final int MAX_PAGE_SIZE = 200;
    private static final long HOUR_MILLIS = 3600L * 1000L;
    private static final long DAY_MILLIS = 24L * HOUR_MILLIS;

    /**
     * 分页查询某个节点的性能采样（节点详情里的曲线与表格）
     * <p>
     * 时间窗口按小时限制，避免一上来把整段历史全拉出来；单页条数另有上限，
     * 因为分页参数不传 pageSize 时框架默认查全部。
     * 每行都带上该节点当前生效策略的告警线与熔断线，前端只管画线，不自己判断哪条是告警线——
     * 阈值会随策略变化，前端自己算很容易和实际判定对不上。
     *
     * @param nodeId    节点主键
     * @param hours     回看小时数，≤0 时按 24 小时
     * @param pageQuery 分页参数
     * @return 采样分页结果
     */
    @Override
    public PageResult<NodeMetricVo> pageMetrics(Long nodeId, int hours, PageQuery pageQuery) {
        if (nodeId == null) {
            return PageResult.of();
        }
        int actualHours = hours <= 0 ? DEFAULT_HOURS : hours;
        Date begin = new Date(DateUtils.getNowDate().getTime() - actualHours * HOUR_MILLIS);
        PageQuery actualQuery = new PageQuery(Math.min(pageQuery.getPageSize() == null
            ? PageQuery.DEFAULT_PAGE_SIZE : pageQuery.getPageSize(), MAX_PAGE_SIZE),
            pageQuery.getPageNum() == null ? PageQuery.DEFAULT_PAGE_NUM : pageQuery.getPageNum());
        PageResult<NodeMetric> page = nodeMetricDao.pageByNode(nodeId, begin, actualQuery);
        // 阈值线跟着策略走：前端不自己判断「哪条是告警线」
        NodeGuardPolicy policy = nodeGuardService.resolve(nodeId);
        List<NodeMetricVo> rows = page.getRecords().stream().map(item -> {
            NodeMetricVo vo = MapstructUtils.convert(item, NodeMetricVo.class);
            if (vo != null && policy != null) {
                vo.setCpuWarnLine(policy.getCpuWarn());
                vo.setCpuFuseLine(policy.getCpuFuse());
                vo.setMemWarnLine(policy.getMemWarn());
                vo.setMemFuseLine(policy.getMemFuse());
            }
            return vo;
        }).toList();
        return new PageResult<>(rows, page.getTotal(), page.getCurrent(), page.getSize(), page.isLast());
    }

    /**
     * 执行一轮采集（定时任务入口）
     * <p>
     * 一轮里先确认「本进程对应哪台节点」，再按节点的采集频率判断这一轮该不该采，
     * 采完落一条采样记录并回写节点表的当前占用率。
     * 采集项里没勾选的指标写空值而不是写 0：写 0 会在曲线上画出一条恒为 0 的假线，
     * 让人误以为机器空着。
     *
     * @return 本轮写入的采样条数（0 表示这轮没采）
     */
    @Override
    public int collect() {
        FrameNode self = resolveSelfNode();
        if (self == null) {
            log.debug("未找到对应的节点记录，跳过本轮性能采集（单机环境请先生成心跳或登记节点）");
            return 0;
        }
        if (!isCollectDue(self)) {
            return 0;
        }
        NodeMetric metric = nodeMetricCollector.sample(self.getId(), self.getNodeCode());
        // 采集项里没有的指标置空，避免曲线里出现「没采却有值」的假点
        if (!NodeMetricItemEnum.containsCode(self.getMetricItems(), NodeMetricItemEnum.CPU.getCode())) {
            metric.setCpuUsage(null);
        }
        if (!NodeMetricItemEnum.containsCode(self.getMetricItems(), NodeMetricItemEnum.MEM.getCode())) {
            metric.setMemUsage(null);
        }
        if (!NodeMetricItemEnum.containsCode(self.getMetricItems(), NodeMetricItemEnum.DISK.getCode())) {
            metric.setDiskUsage(null);
        }
        if (!NodeMetricItemEnum.containsCode(self.getMetricItems(), NodeMetricItemEnum.NET.getCode())) {
            metric.setNetInKbps(null);
            metric.setNetOutKbps(null);
        }
        if (!NodeMetricItemEnum.containsCode(self.getMetricItems(), NodeMetricItemEnum.TASKS.getCode())) {
            metric.setRunningTasks(null);
        }
        nodeMetricDao.insert(metric);

        // 同时把最近一次指标写回节点，列表页与顶牌不依赖性能表
        FrameNode update = new FrameNode();
        update.setId(self.getId());
        update.setCpuUsage(metric.getCpuUsage());
        update.setMemUsage(metric.getMemUsage());
        update.setDiskUsage(metric.getDiskUsage());
        frameNodeDao.updateById(update);
        return 1;
    }

    /**
     * 清理超出保留天数的性能采样
     * <p>
     * 每个节点按自己配置的保留天数清理，配置为空或 ≤0 的节点跳过（表示不自动清理，
     * 由运维自己处理）。只删采样表，不动节点表与任务数据。
     *
     * @return 删除的采样条数
     */
    @Override
    public int cleanExpired() {
        List<FrameNode> nodes = frameNodeDao.list(PlusLambdaQuery.of());
        int total = 0;
        for (FrameNode node : nodes) {
            Integer keepDays = node.getMetricKeepDays();
            if (keepDays == null || keepDays <= 0) {
                continue;
            }
            Date before = new Date(DateUtils.getNowDate().getTime() - keepDays * DAY_MILLIS);
            PlusLambdaQuery<NodeMetric> lqw = PlusLambdaQuery.of();
            lqw.eq(NodeMetric::getNodeId, node.getId());
            lqw.lt(NodeMetric::getCollectTime, before);
            total += nodeMetricDao.delete(lqw);
        }
        if (total > 0) {
            log.info("节点性能数据清理完成：删除 {} 条超出保留天数的采样", total);
        }
        return total;
    }

    /**
     * 找到「本进程」对应的节点记录
     * <p>
     * 优先用启动参数/环境变量显式声明（多机部署必须声明），
     * 单机环境退化为「库里只有一个启用节点就用它」。
     *
     * @return 节点或 null
     */
    private FrameNode resolveSelfNode() {
        String declaredCode = StringUtils.blankToDefault(System.getProperty("node.code"),
            System.getenv("NODE_CODE"));
        if (StringUtils.isNotBlank(declaredCode)) {
            FrameNode node = frameNodeDao.getByCode(declaredCode);
            if (node != null) {
                return node;
            }
            log.warn("启动参数声明的节点编码 {} 在库中不存在，改为按单节点兜底", declaredCode);
        }
        List<FrameNode> enabled = frameNodeDao.listEnabled();
        if (enabled.size() == 1) {
            // 单机部署：库里只有一个节点，就是自己
            return enabled.get(0);
        }
        if (enabled.isEmpty()) {
            return null;
        }
        log.warn("多节点部署但未声明 node.code，无法确定本进程是哪个节点，本轮不采集");
        return null;
    }

    /**
     * 判断本轮是否到了该采集的时间
     * <p>
     * 上次采样时间距今不足节点配置的采集间隔就跳过。定时任务按固定周期跑，
     * 而每个节点的采集频率可以不同，这里按节点各自的频率折算，避免高频定时配合低频配置白跑。
     *
     * @param node 节点
     * @return 是否该采
     */
    private boolean isCollectDue(FrameNode node) {
        Integer interval = node.getMetricInterval();
        if (interval == null || node.getLastHeartbeatTime() == null) {
            return true;
        }
        NodeMetric latest = nodeMetricDao.getLatest(node.getId());
        if (latest == null || latest.getCollectTime() == null) {
            return true;
        }
        long gap = (DateUtils.getNowDate().getTime() - latest.getCollectTime().getTime()) / 1000L;
        return gap >= interval;
    }

    /**
     * 供体温与心跳使用：本进程节点编码（多机部署需声明 node.code）
     *
     * @return 节点编码或 null
     */
    public String selfNodeCode() {
        FrameNode self = resolveSelfNode();
        return self == null ? null : self.getNodeCode();
    }

    /**
     * 本进程登记的节点ID（心跳首次注册后由服务端返回）
     *
     * @return 节点ID 或 null
     */
    public Long selfNodeId() {
        FrameNode self = resolveSelfNode();
        return self == null ? null : self.getId();
    }

    /**
     * 心跳周期常量（节点进程自调度时用，避免每个节点各写一个数字）
     *
     * @return 秒
     */
    public int heartbeatIntervalSeconds() {
        return NodeConstants.HEARTBEAT_INTERVAL_SECONDS;
    }
}
