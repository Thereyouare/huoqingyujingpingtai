package plus.ruoyi.business.nodemanage.support;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import oshi.SystemInfo;
import oshi.hardware.CentralProcessor;
import oshi.hardware.HardwareAbstractionLayer;
import oshi.hardware.NetworkIF;
import oshi.software.os.OSFileStore;
import plus.ruoyi.business.nodemanage.domain.NodeMetric;
import plus.ruoyi.common.core.utils.DateUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 本机性能采集（OSHI）
 * <p>
 * 只采「本进程所在机器」，不做 SSH / SNMP / agent 跨机采集：
 * 节点就是我们自己部署的进程，跨机采集徒增失败点。
 * 首次调用 OSHI 约 200ms，之后走缓存；CPU 用两次采样的 tick 差值计算，避免累计值失真。
 *
 */
@Slf4j
@Component
public class NodeMetricCollector {

    /** OSHI 入口静态持有，避免每次 new（构造一次约 200ms） */
    private static final SystemInfo SYSTEM_INFO = new SystemInfo();

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    /** 上一次 CPU tick，用于算「两次采样之间」的使用率 */
    private long[] prevTicks = new long[CentralProcessor.TickType.values().length];

    /** 上一次网络采样字节数（入站 / 出站）与采样时间 */
    private long prevRxBytes = -1L;
    private long prevTxBytes = -1L;
    private long prevNetSampleTime = 0L;

    /**
     * 采集一次本机指标
     * <p>
     * 一次调用产出 CPU、内存、磁盘、网络四项占用。任何一项取不到都不抛异常，
     * 只把那一项留空：采集失败不应该拖垮节点调度，页面上显示「—」即可。
     * 因为 CPU 与网络靠「两次采样求差」计算，本方法有内部状态，须由同一实例串行调用。
     *
     * @param nodeId   节点ID（可空时只采不落库）
     * @param nodeCode 节点编码
     * @return 采样结果（指标可能为 null，表示该机器上取不到）
     */
    public NodeMetric sample(Long nodeId, String nodeCode) {
        NodeMetric metric = new NodeMetric();
        metric.setNodeId(nodeId);
        metric.setNodeCode(nodeCode);
        metric.setCollectTime(DateUtils.getNowDate());
        try {
            HardwareAbstractionLayer hardware = SYSTEM_INFO.getHardware();

            // CPU：两次采样的 tick 差值
            CentralProcessor processor = hardware.getProcessor();
            long[] ticks = processor.getSystemCpuLoadTicks();
            double cpuLoad = processor.getSystemCpuLoadBetweenTicks(prevTicks);
            prevTicks = ticks;
            metric.setCpuUsage(decimal(cpuLoad * 100));

            // 内存
            long totalMem = hardware.getMemory().getTotal();
            long availableMem = hardware.getMemory().getAvailable();
            if (totalMem > 0) {
                metric.setMemUsage(decimal((totalMem - availableMem) * 100.0 / totalMem));
            }

            // 磁盘：取所有文件存储的最大使用率（最能反映「快满」）
            double maxDisk = 0;
            List<OSFileStore> stores = SYSTEM_INFO.getOperatingSystem().getFileSystem().getFileStores();
            for (OSFileStore store : stores) {
                long total = store.getTotalSpace();
                if (total <= 0) {
                    continue;
                }
                double used = (total - store.getUsableSpace()) * 100.0 / total;
                if (used > maxDisk) {
                    maxDisk = used;
                }
            }
            metric.setDiskUsage(decimal(maxDisk));

            // 网络：两次采样的字节差 / 间隔（kbps）
            fillNet(metric, hardware);
        } catch (Exception e) {
            // 采不到不是业务错误：指标留空，页面显示「—」，不影响节点调度
            log.warn("本机性能采集失败（不影响节点运行）：node={}", nodeCode, e);
        }
        return metric;
    }

    /**
     * 算网络速率（Kbps）
     * <p>
     * 网卡上的收发字节是开机以来的累计值，单看它没有意义，
     * 必须和上一次采样做差再除以间隔。首次采样没有上一份数据，因此留空而不是写 0。
     *
     * @param metric   采样结果
     * @param hardware 硬件层
     */
    private void fillNet(NodeMetric metric, HardwareAbstractionLayer hardware) {
        long rx = 0L;
        long tx = 0L;
        for (NetworkIF networkIf : hardware.getNetworkIFs()) {
            rx += networkIf.getBytesRecv();
            tx += networkIf.getBytesSent();
        }
        long now = System.currentTimeMillis();
        if (prevNetSampleTime > 0 && prevRxBytes >= 0) {
            double seconds = (now - prevNetSampleTime) / 1000.0;
            if (seconds > 0) {
                metric.setNetInKbps(decimal((rx - prevRxBytes) * 8 / 1000.0 / seconds));
                metric.setNetOutKbps(decimal((tx - prevTxBytes) * 8 / 1000.0 / seconds));
            }
        }
        prevRxBytes = rx;
        prevTxBytes = tx;
        prevNetSampleTime = now;
    }

    /**
     * 数值统一保留两位小数
     * <p>
     * 采集结果偶尔会出现 NaN 或无穷大（网卡刚启动、计时差分母为 0），
     * 这类值一旦落库会让曲线整段画不出来，所以统一转成 null。
     *
     * @param value 原始值
     * @return 两位小数，非法值返回 null
     */
    private BigDecimal decimal(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return null;
        }
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 取系统里能采到的总内存（GB），供节点页展示与并发上限提示使用
     *
     * @return 总内存 GB，取不到返回 null
     */
    public BigDecimal totalMemoryGb() {
        try {
            long total = SYSTEM_INFO.getHardware().getMemory().getTotal();
            return BigDecimal.valueOf(total / 1024.0 / 1024 / 1024).setScale(1, RoundingMode.HALF_UP);
        } catch (Exception e) {
            // 取不到内存总量不是业务错误，但必须留痕：否则「内存显示 —」分不清是机器问题还是采集问题
            log.warn("读取本机内存总量失败", e);
            return null;
        }
    }

    /**
     * 取 CPU 逻辑核数，供「并发上限是否超过机器能力」的提示使用
     * <p>
     * 并发上限填得比核数还高，节点只会把机器压满、任务互相抢 CPU，这里给出核数让页面提示改小。
     *
     * @return 逻辑核数，取不到返回 null
     */
    public Integer logicalProcessorCount() {
        try {
            return SYSTEM_INFO.getHardware().getProcessor().getLogicalProcessorCount();
        } catch (Exception e) {
            // 同上：取不到核数只影响「并发上限提示」，但同样要能看出是采集环境问题
            log.warn("读取本机 CPU 逻辑核数失败", e);
            return null;
        }
    }
}
