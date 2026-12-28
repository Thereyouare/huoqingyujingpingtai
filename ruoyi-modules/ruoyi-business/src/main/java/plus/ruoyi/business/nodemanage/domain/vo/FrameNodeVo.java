package plus.ruoyi.business.nodemanage.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import lombok.Data;
import plus.ruoyi.business.nodemanage.domain.FrameNode;
import plus.ruoyi.business.nodemanage.domain.bo.FrameNodeBo;
import plus.ruoyi.common.excel.annotation.ExcelDictFormat;
import plus.ruoyi.common.excel.convert.ExcelDictConvert;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 节点 VO（列表与导出）
 * <p>
 * canDisable 由后端算好：前端不猜「能不能点」，避免出现「按钮亮着点了报错」。
 *
 */
@Data
@ExcelIgnoreUnannotated
@AutoMappers({
    @AutoMapper(target = FrameNode.class, reverseConvertGenerate = false),
    @AutoMapper(target = FrameNodeBo.class)
})
public class FrameNodeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @ExcelProperty("节点ID")
    private Long id;

    /** 节点编码 */
    @ExcelProperty("节点编码")
    private String nodeCode;

    /** 节点名称 */
    @ExcelProperty("节点名称")
    private String nodeName;

    /** IP/地址 */
    @ExcelProperty("IP地址")
    private String hostIp;

    /** 管理端口 */
    @ExcelProperty("管理端口")
    private Integer hostPort;

    /** 所属分组ID */
    private Long groupId;

    /** 所属分组名称 */
    @ExcelProperty("节点分组")
    private String groupName;

    /** 关联的过载保护策略ID */
    private Long guardPolicyId;

    /** 关联的过载保护策略名称（空=默认策略） */
    @ExcelProperty("过载保护策略")
    private String guardPolicyName;

    /** 订阅 Topic 逗号串 */
    private String subscribeTopics;

    /** 订阅 Topic 中文名（给页面看，导出不重复） */
    private String subscribeTopicsName;

    /** 消费组名 */
    @ExcelProperty("消费组")
    private String consumerGroup;

    /** 处理能力 */
    @ExcelProperty("处理能力")
    private Integer maxConcurrency;

    /** 采集频率（秒） */
    @ExcelProperty("采集频率(秒)")
    private Integer metricInterval;

    /** 采集项 */
    private String metricItems;

    /** 采集项中文名 */
    private String metricItemsName;

    /** 性能数据保留天数 */
    private Integer metricKeepDays;

    /** 启用状态：1启用 0停用 */
    @ExcelProperty(value = "启用状态", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "sys_enable_status")
    private String enableStatus;

    /** 运行状态：1正常 2告警 3熔断 4失联 5恢复中 */
    @ExcelProperty(value = "运行状态", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "node_run_status")
    private String runStatus;

    /** 当前运行任务数 */
    @ExcelProperty("运行任务数")
    private Integer runningTasks;

    /** CPU 使用率(%) */
    @ExcelProperty("CPU使用率(%)")
    private BigDecimal cpuUsage;

    /** 内存使用率(%) */
    @ExcelProperty("内存使用率(%)")
    private BigDecimal memUsage;

    /** 磁盘使用率(%) */
    @ExcelProperty("磁盘使用率(%)")
    private BigDecimal diskUsage;

    /** 最后一次心跳时间 */
    @ExcelProperty("最后心跳时间")
    private Date lastHeartbeatTime;

    /** 距上次心跳多少秒（前端据此显示「3 分钟前」） */
    private Long offlineSeconds;

    /** CPU 核数（执行端心跳上报） */
    private Integer cpuCores;

    /** 内存总量(MB) */
    private Long memTotal;

    /** 磁盘剩余(GB)：低于水位执行端会自己拒收新任务 */
    private BigDecimal diskFree;

    /** 执行端版本号 */
    private String agentVersion;

    /** 图片本地根目录 */
    private String imageRootDir;

    /** 磁盘可用率告警水位(%)：低于该值执行端停止领新任务，由 H4 下发 */
    private Integer diskWarnPercent;

    /** 执行端实际生效的订阅清单，与 subscribeTopics 不一致时页面显示「待对齐」 */
    private String actualTopics;

    /** 能否停用：无未完成任务 */
    private Boolean canDisable;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    @ExcelProperty("创建时间")
    private Date createTime;
}
