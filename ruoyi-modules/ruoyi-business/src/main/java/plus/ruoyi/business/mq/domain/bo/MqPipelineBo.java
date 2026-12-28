package plus.ruoyi.business.mq.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.business.mq.domain.MqPipeline;
import plus.ruoyi.business.mq.domain.vo.MqPipelineVo;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

/**
 * 消息消费管道业务对象 b_mq_pipeline。
 * <p>
 * 页面只维护「名称 / 业务类型 / Topic / 启用状态 / 积压预警 / 备注」六项，
 * 消费组、重试次数与间隔、超限动作、补投批量、消息保留天数不再暴露给运维，
 * 由 Service 在创建时按内定口径补齐（见 MqPipelineServiceImpl#add），
 * 避免每个环境都要人工拍一遍这些「大多数场景不该动」的参数。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = MqPipeline.class),
    @AutoMapper(target = MqPipelineVo.class)
})
public class MqPipelineBo extends BaseEntity {

    /** 主键id（修改时必填） */
    @NotNull(groups = EditGroup.class, message = "主键不能为空")
    private Long id;

    /** 管道名称（唯一） */
    @NotBlank(groups = {AddGroup.class, EditGroup.class}, message = "管道名称不能为空")
    @Size(max = 100, groups = {AddGroup.class, EditGroup.class}, message = "管道名称长度不能超过100")
    private String pipelineName;

    /** 业务类型(字典 mq_biz_type) */
    @NotBlank(groups = {AddGroup.class, EditGroup.class}, message = "业务类型不能为空")
    @Pattern(regexp = "^[1-5]$", groups = {AddGroup.class, EditGroup.class}, message = "业务类型只能是1~5")
    private String bizType;

    /** Kafka Topic 短名 */
    @NotBlank(groups = {AddGroup.class, EditGroup.class}, message = "Topic 不能为空")
    @Size(max = 100, groups = {AddGroup.class, EditGroup.class}, message = "Topic 长度不能超过100")
    private String topicName;

    /** 消费者组；页面不再维护，留空时按「Topic + -group」自动生成 */
    @Size(max = 100, groups = {AddGroup.class, EditGroup.class}, message = "消费组长度不能超过100")
    private String consumerGroup;

    /** 消费节点分组ID集合，逗号分隔；页面不再维护，留空表示不限制节点 */
    @Size(max = 500, groups = {AddGroup.class, EditGroup.class}, message = "节点分组长度不能超过500")
    private String nodeGroupIds;

    /** 最大重试次数（0 表示不重试，首次失败即最终失败）；留空按 3 */
    @Min(value = 0, groups = {AddGroup.class, EditGroup.class}, message = "最大重试次数不能小于0")
    @Max(value = 10, groups = {AddGroup.class, EditGroup.class}, message = "最大重试次数不能大于10")
    private Integer retryMax;

    /** 重试间隔秒数；留空按 30 秒 */
    @Min(value = 5, groups = {AddGroup.class, EditGroup.class}, message = "重试间隔不能小于5秒")
    @Max(value = 3600, groups = {AddGroup.class, EditGroup.class}, message = "重试间隔不能大于3600秒")
    private Integer retryIntervalSeconds;

    /** 超限后处理动作(字典 mq_over_limit_action)；留空按 1（标记失败并告警） */
    @Pattern(regexp = "^[12]$", groups = {AddGroup.class, EditGroup.class}, message = "超限处理动作只能是1或2")
    private String overLimitAction;

    /** 积压预警阈值（待消费条数） */
    @NotNull(groups = {AddGroup.class, EditGroup.class}, message = "积压预警阈值不能为空")
    @Min(value = 1, groups = {AddGroup.class, EditGroup.class}, message = "积压预警阈值不能小于1")
    private Long lagWarnThreshold;

    /** 积压预警抑制间隔（分钟） */
    @NotNull(groups = {AddGroup.class, EditGroup.class}, message = "预警间隔不能为空")
    @Min(value = 1, groups = {AddGroup.class, EditGroup.class}, message = "预警间隔不能小于1分钟")
    @Max(value = 1440, groups = {AddGroup.class, EditGroup.class}, message = "预警间隔不能大于1440分钟")
    private Integer lagWarnIntervalMinutes;

    /** 预警接收人用户ID集合，逗号分隔 */
    @Size(max = 200, groups = {AddGroup.class, EditGroup.class}, message = "预警接收人长度不能超过200")
    private String warnReceiverIds;

    /** 补投批量大小（每轮每个管道最多补投/重投条数）；留空按 200 */
    @Min(value = 1, groups = {AddGroup.class, EditGroup.class}, message = "补投批量大小不能小于1")
    @Max(value = 2000, groups = {AddGroup.class, EditGroup.class}, message = "补投批量大小不能大于2000")
    private Integer dispatchBatchSize;

    /** 消息保留天数（终态消息超过该天数清理）；留空按 7 天 */
    @Min(value = 1, groups = {AddGroup.class, EditGroup.class}, message = "消息保留天数不能小于1")
    @Max(value = 90, groups = {AddGroup.class, EditGroup.class}, message = "消息保留天数不能大于90")
    private Integer messageKeepDays;

    /** 启用状态(字典 sys_enable_status) */
    @Pattern(regexp = "^[01]$", groups = {AddGroup.class, EditGroup.class}, message = "启用状态只能是0或1")
    private String status;

    /** 备注 */
    @Size(max = 255, groups = {AddGroup.class, EditGroup.class}, message = "备注长度不能超过255")
    private String remark;
}
