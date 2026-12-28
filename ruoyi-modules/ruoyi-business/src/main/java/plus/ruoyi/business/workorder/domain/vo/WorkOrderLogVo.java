package plus.ruoyi.business.workorder.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import plus.ruoyi.business.workorder.domain.WorkOrderLog;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 工单留痕视图对象 b_work_order_log
 *
 */
@Data
@AutoMapper(target = WorkOrderLog.class)
public class WorkOrderLogVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    private Long id;

    /**
     * 工单ID
     */
    private Long workOrderId;

    /**
     * 工单编号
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
     * 变更前状态
     */
    private String beforeStatus;

    /**
     * 变更后状态
     */
    private String afterStatus;

    /**
     * 留痕内容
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

    /**
     * 发生时间
     */
    private Date createTime;
}
