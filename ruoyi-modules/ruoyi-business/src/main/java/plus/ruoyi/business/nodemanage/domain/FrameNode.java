package plus.ruoyi.business.nodemanage.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 抽帧执行节点 b_frame_node
 * <p>
 * 一个节点 = 一个抽帧执行器进程实例（不是 Kafka broker、不是宿主机）。
 * 在线判定只读 lastHeartbeatTime；enableStatus 是「人让不让它干活」，两者不能混用。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_frame_node")
public class FrameNode extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 节点编码：N001 起，注册后不再变（机器用） */
    private String nodeCode;

    /** 节点名称（人用），同组内不重名 */
    private String nodeName;

    /** IP/地址，不可达即判失联 */
    private String hostIp;

    /** 管理端口 */
    private Integer hostPort;

    /** 所属节点分组 b_node_group.id，空=默认分组 */
    private Long groupId;

    /** 分组名称冗余 */
    private String groupName;

    /** 关联的过载保护策略 b_node_guard_policy.id，空=使用默认策略 */
    private Long guardPolicyId;

    /** 订阅 Topic，逗号分隔（配置项，运行态在 b_node_topic_sub） */
    private String subscribeTopics;

    /** 消费组名（节点上报） */
    private String consumerGroup;

    /** 处理能力：最多同时处理多少任务 1~512 */
    private Integer maxConcurrency;

    /** 采集项，逗号：1CPU 2内存 3磁盘 4网络 5运行任务数 */
    private String metricItems;

    /** 采集频率（秒） */
    private Integer metricInterval;

    /** 性能数据保留天数 */
    private Integer metricKeepDays;

    /** 启用状态：1启用 0停用（停用前必须先迁移任务） */
    private String enableStatus;

    /** 运行状态：1正常 2告警 3熔断 4失联 5恢复中 */
    private String runStatus;

    /** 当前运行任务数（心跳上报） */
    private Integer runningTasks;

    /** 最近一次 CPU 使用率(%) */
    private BigDecimal cpuUsage;

    /** 最近一次内存使用率(%) */
    private BigDecimal memUsage;

    /** 最近一次磁盘使用率(%) */
    private BigDecimal diskUsage;

    /** 最后一次心跳时间（超 90 秒判失联） */
    private Date lastHeartbeatTime;

    /** 最后一次掉线时间 */
    private Date lastOfflineTime;

    /** 进入熔断的时间 */
    private Date fuseTime;

    /** 进入恢复中的时间 */
    private Date recoverTime;

    /** 首次注册时间 */
    private Date registerTime;

    /** CPU 核数：执行端首次心跳写库带上，节点页据此算「几核几分之几」 */
    private Integer cpuCores;

    /** 物理内存总量(MB) */
    private Long memTotal;

    /** 磁盘剩余(GB)，磁盘水位低于阈值时执行端拒收新任务 */
    private BigDecimal diskFree;

    /** 执行端版本号，排查「某个节点行为跟别人不一样」时靠它 */
    private String agentVersion;

    /** 图片本地根目录，页面展示用（真值以下发指令为准） */
    private String imageRootDir;

    /**
     * 磁盘可用率告警水位(%)，默认 15
     * <p>
     * 低于该水位执行端停止领新任务，属于节点级强制保护，所以存在节点行上而不是抽帧策略里
     * （同一个策略可能覆盖很多台机器，但每台机器的磁盘大小差别很大）。
     * 真值由 H4 下发，这里存一份用于页面回显与重复下发前的比对。
     */
    private Integer diskWarnPercent;

    /** 执行端回带的实际生效订阅清单，与 subscribe_topics 不一致时补发指令 */
    private String actualTopics;

    /** 最近一次下发指令的时间，用于 60 秒防抖 */
    private Date lastCommandTime;

    /** 备注 */
    private String remark;

    /** 是否删除 */
    @TableLogic
    private String isDeleted;
}
