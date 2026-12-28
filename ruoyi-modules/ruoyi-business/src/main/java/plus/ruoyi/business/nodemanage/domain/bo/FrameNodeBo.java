package plus.ruoyi.business.nodemanage.domain.bo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;
import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import plus.ruoyi.business.nodemanage.domain.FrameNode;

import java.util.List;

/**
 * 节点登记 BO（新增/修改/查询共用）
 * <p>
 * 查询条件：nodeName 模糊、groupIds 多选、enableStatus、runStatus、
 * searchValue 覆盖 nodeCode / nodeName / hostIp（searchValue 来自 BaseEntity）。
 * 说明：与 FrameNodeBo 字段完全重叠的 NodeQueryBo 曾单独存在，现已合并为一个类，
 * 避免两个类各改一半导致查询与保存口径漂移。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = FrameNode.class),
    @AutoMapper(target = plus.ruoyi.business.nodemanage.domain.vo.FrameNodeVo.class)
})
public class FrameNodeBo extends BaseEntity {

    /** 主键ID（修改必填） */
    @NotNull(message = "节点ID不能为空", groups = {EditGroup.class})
    private Long id;

    /** 节点编码：系统分配，新增时不传 */
    private String nodeCode;

    /** 节点名称 */
    @NotBlank(message = "节点名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 64, message = "节点名称不能超过 64 个字符")
    private String nodeName;

    /** IP/地址 */
    @NotBlank(message = "IP地址不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 64, message = "IP地址不能超过 64 个字符")
    @Pattern(regexp = "^[0-9a-zA-Z.:_-]+$", message = "IP地址只能包含字母、数字与 . : _ -")
    private String hostIp;

    /** 管理端口 */
    @Min(value = 1, message = "管理端口必须大于 0")
    @Max(value = 65535, message = "管理端口不能大于 65535")
    private Integer hostPort;

    /** 所属节点分组 */
    private Long groupId;

    /** 关联的过载保护策略，空=未绑定（不做 CPU / 内存过载判定） */
    private Long guardPolicyId;

    /** 仅查询用：只看未绑定过载保护策略的节点，与 guardPolicyId 同时传时以本字段为准 */
    @TableField(exist = false)
    private Boolean unboundOnly;

    /** 订阅 Topic，逗号分隔 */
    @Size(max = 512, message = "订阅 Topic 不能超过 512 个字符")
    private String subscribeTopics;

    /** 消费组名 */
    private String consumerGroup;

    /** 处理能力 */
    @NotNull(message = "处理能力不能为空", groups = {AddGroup.class, EditGroup.class})
    @Min(value = 1, message = "处理能力最小为 1")
    @Max(value = 512, message = "处理能力最大为 512")
    private Integer maxConcurrency;

    /** 采集项，逗号：1CPU 2内存 3磁盘 4网络 5运行任务数 */
    @Pattern(regexp = "^[1-5](,[1-5])*$", message = "采集项取值只能由 1~5 组成，逗号分隔")
    private String metricItems;

    /** 采集频率（秒） */
    @Min(value = 10, message = "采集频率最小为 10 秒")
    @Max(value = 300, message = "采集频率最大为 300 秒")
    private Integer metricInterval;

    /**
     * 磁盘可用率告警水位(%)，默认 15
     * <p>
     * 低于该值执行端停止领新任务。页面只读展示，新增节点时由后端按默认值落库，
     * 真正生效靠 H4 下发，所以这里不给前端改的口子。
     */
    @Min(value = 1, message = "磁盘水位最小为 1%")
    @Max(value = 99, message = "磁盘水位最大为 99%")
    private Integer diskWarnPercent;

    /** 性能数据保留天数 */
    @Min(value = 1, message = "性能数据保留天数最小为 1")
    @Max(value = 365, message = "性能数据保留天数最大为 365")
    private Integer metricKeepDays;

    /** 启用状态：1启用 0停用 */
    @Pattern(regexp = "^[01]$", message = "启用状态只能是 1启用 或 0停用")
    private String enableStatus;

    /** 运行状态（仅查询用） */
    private String runStatus;

    /** 分组多选（仅查询用） */
    private List<Long> groupIds;

    /** 备注 */
    @Size(max = 255, message = "备注不能超过 255 个字符")
    private String remark;
}
