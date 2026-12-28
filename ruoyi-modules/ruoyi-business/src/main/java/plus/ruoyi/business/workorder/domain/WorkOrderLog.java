package plus.ruoyi.business.workorder.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 工单留痕对象 b_work_order_log
 * <p>
 * 工单的全环节留痕：生成 / 接单 / 签到 / 转派 / 提交处置 / 审核通过 / 审核退回 / 作废。
 * 一条记录对应一次操作，不可编辑不可删除，工单详情页的时间轴直接由本表按时间正序渲染。
 * <p>
 * 不复用 b_ticket_disposal 做留痕：处置记录只在「提交处置」时写一条，
 * 结构与本表完全不同，硬塞进一张表会产生大量 NULL 列。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_work_order_log")
public class WorkOrderLog extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 工单ID
     */
    private Long workOrderId;

    /**
     * 工单编号（冗余，便于导出）
     */
    private String workOrderNo;

    /**
     * 环节编码：见 WorkOrderLogNodeEnum
     */
    private String nodeType;

    /**
     * 环节名称（中文，直接展示）
     */
    private String nodeName;

    /**
     * 操作人ID，系统动作为空
     */
    private Long operatorId;

    /**
     * 操作人姓名，系统动作为「系统」
     */
    private String operatorName;

    /**
     * 变更前状态：见 WorkOrderStatusEnum
     */
    private String beforeStatus;

    /**
     * 变更后状态：见 WorkOrderStatusEnum
     */
    private String afterStatus;

    /**
     * 留痕内容（派单说明 / 处置说明 / 审核意见 / 退回原因 / 转派原因）
     */
    private String logContent;

    /**
     * 转派前处置人
     */
    private String fromAssignee;

    /**
     * 转派后处置人
     */
    private String toAssignee;
}
