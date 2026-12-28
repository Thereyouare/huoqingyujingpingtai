package plus.ruoyi.business.nodemanage.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 节点心跳上报 BO（节点进程调用，不走登录态）
 * <p>
 * 编码为空时按名称匹配，用于「首次注册」场景：节点启动时还不知道自己被分配了什么编码。
 *
 */
@Data
public class NodeHeartbeatBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 节点编码（已注册节点填它） */
    private String nodeCode;

    /** 节点名称（首次注册必填） */
    @NotBlank(message = "节点名称不能为空")
    @Size(max = 64, message = "节点名称不能超过 64 个字符")
    private String nodeName;

    /** IP/地址 */
    @Size(max = 64, message = "IP地址不能超过 64 个字符")
    private String hostIp;

    /** 执行端服务端口：控制面下发指令时的目标端口，缺了它就没法下发 */
    private Integer hostPort;

    /** CPU 核数，页面显示「几核/占用多少」用 */
    private Integer cpuCores;

    /** 物理内存总量(MB) */
    private Long memTotalMb;

    /** 磁盘剩余(GB)：执行端自己按水位阈值判断，控制面只展示与留档 */
    private BigDecimal diskFreeGb;

    /** 执行端版本号 */
    @Size(max = 32, message = "版本号不能超过 32 个字符")
    private String version;

    /** 图片本地根目录（页面展示用，真值以 H4 下发为准） */
    @Size(max = 512, message = "图片根目录不能超过 512 个字符")
    private String imageRootDir;

    /** 本节点当前实际生效的订阅清单，逗号分隔：与期望清单不一致时控制面补发指令 */
    @Size(max = 512, message = "实际订阅清单不能超过 512 个字符")
    private String subscribedTopics;

    /** 消费组名（消费位点接入后由心跳上报） */
    @Size(max = 128, message = "消费组名不能超过 128 个字符")
    private String consumerGroup;

    /** 订阅 Topic，逗号分隔 */
    @Size(max = 512, message = "订阅 Topic 不能超过 512 个字符")
    private String subscribeTopics;

    /** 当前运行任务数 */
    private Integer runningTasks;

    /** CPU 使用率(%) */
    private BigDecimal cpuUsage;

    /** 内存使用率(%) */
    private BigDecimal memUsage;

    /** 磁盘使用率(%) */
    private BigDecimal diskUsage;

    /** 入站流量(kbps) */
    private BigDecimal netInKbps;

    /** 出站流量(kbps) */
    private BigDecimal netOutKbps;

    /** 上报时间（节点侧时间，仅用于排查；落库以服务端时间为准） */
    private Date heartbeatTime;
}
