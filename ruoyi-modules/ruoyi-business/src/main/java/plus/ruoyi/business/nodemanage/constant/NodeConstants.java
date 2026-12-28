package plus.ruoyi.business.nodemanage.constant;

/**
 * 节点管理技术常量
 * <p>
 * 只放「判定口径」类常量（心跳周期、失联阈值、比较结果三态）；
 * <b>业务默认值一律不进这里</b>——阈值与频率是节点页上的字段，可由运维按机器配置，
 * 写死在代码里会让页面上的配置失效。
 *
 */
public final class NodeConstants {

    private NodeConstants() {
    }

    /** 心跳周期（秒）：节点进程每 30 秒上报一次 */
    public static final int HEARTBEAT_INTERVAL_SECONDS = 30;

    /** 失联判定：超过 3 个心跳周期没有上报 */
    public static final int OFFLINE_THRESHOLD_SECONDS = HEARTBEAT_INTERVAL_SECONDS * 3;

    /** Redis 心跳键前缀（TTL = 失联阈值） */
    public static final String HEARTBEAT_KEY_PREFIX = "node:heartbeat:";

    /** Redis 熔断标记前缀（TTL = 一轮判定周期） */
    public static final String FUSE_KEY_PREFIX = "node:fuse:";

    /** Redis 连续命中计数器前缀（避免为计数加库字段） */
    public static final String FUSE_COUNT_KEY_PREFIX = "node:fuse:count:";

    /**
     * 节点巡检周期（秒）：{@code NodeOfflineJob} 每分钟一轮，负责判失联、判恢复、补发订阅清单、补推过载阈值。
     * <p>
     * 过载判定本身由执行端按 H1 下发的阈值自行判断，所以这里只表示巡检节奏，不表示熔断判定周期。
     */
    public static final long GUARD_PERIOD_SECONDS = 60L;

    /** 指标比较结果：未命中 */
    public static final int HIT_NONE = 0;

    /** 指标比较结果：命中告警阈值 */
    public static final int HIT_WARN = 1;

    /** 指标比较结果：命中熔断阈值 */
    public static final int HIT_FUSE = 2;

    /** 恢复中限流比例：恢复期并发按 1/N 生效 */
    public static final int RECOVERING_CONCURRENCY_RATIO = 2;

    /** 节点编码起始编号：N001 */
    public static final String NODE_CODE_PREFIX = "N";

    /** 节点编码序号补零位数 */
    public static final int NODE_CODE_SEQ_WIDTH = 3;

    /** 系统操作人名称（后台事件填它） */
    public static final String SYSTEM_OPERATOR_NAME = "系统";

    /** 采集项全开（注册默认） */
    public static final String ALL_METRIC_ITEMS = "1,2,3,4,5";
}
