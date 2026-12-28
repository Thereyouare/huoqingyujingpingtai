package plus.ruoyi.business.workorder.domain;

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
 * 工单处置记录对象 b_ticket_disposal
 * <p>
 * 每次提交处置写一条：退回后重做会有多条，形成完整处置过程。
 * 原字段 ticket_id 语义本来就是工单ID，已重命名为 work_order_id，避免与告警ID混淆。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_ticket_disposal")
public class TicketDisposal extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 工单ID（不是告警ID，注意区分）
     */
    private Long workOrderId;

    /**
     * 处置人ID
     */
    private Long handlerUserId;

    /**
     * 处置人名称
     */
    private String handlerUserName;

    /**
     * 处置时间
     */
    private Date handlerTime;

    /**
     * 处置结论：1已扑灭 2已控制 3需支援 4其他，见 DisposeResultEnum。
     * 原「2误报」已删除：误报在告警复核阶段就该拦截，进了工单说明已确认是真火情
     */
    private String disposeResult;

    /**
     * 火情现状：1已熄灭 2明火 3阴燃 4无火情，见 FireStatusEnum
     */
    private String fireStatus;

    /**
     * 过火面积（亩）
     */
    private BigDecimal burnedArea;

    /**
     * 处置措施：1直接扑打 2开设隔离带 3以水灭火 4机械灭火 5等待支援（逗号分隔多选）
     */
    private String disposalAction;

    /**
     * 是否需要增援：见 YesNoFlagEnum
     */
    private String needSupport;

    /**
     * 处置结果描述
     */
    private String handlerResult;

    /**
     * 处置后图片（逗号分隔多张，非必填）
     */
    private String handlerImages;

    /**
     * 处置耗时（分钟）
     */
    private Integer handlerCost;

    /**
     * 是否删除(0正常 1已删除)
     */
    @TableLogic
    private String isDeleted;
}
