package plus.ruoyi.business.workorder.domain.bo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 工单操作对象（接单 / 提交处置 / 关闭 / 转派，6.2/6.3）
 * <p>
 * 一个 BO 同时承载接单/处置/关闭/转派四种动作，字段大半为空，校验规则也无法按动作区分。
 * 现按动作拆为 WorkOrderAcceptBo、WorkOrderDisposalBo、
 * WorkOrderAuditBo、WorkOrderRejectBo、WorkOrderTransferBo、WorkOrderVoidBo。
 *
 * @deprecated 改用按动作拆分的六个 BO，本类不再被任何接口引用
 */
@Deprecated
@Data
public class WorkOrderOperateBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 工单ID
     */
    @NotNull(message = "工单ID不能为空")
    private Long workOrderId;

    /**
     * 新处置人ID（转派时必填）
     */
    private Long assigneeUserId;

    /**
     * 新处置人名称（转派时必填）
     */
    private String assigneeUserName;

    /**
     * 处置结果：1已扑灭 2误报 3需支援 4其他（提交处置时必填）
     */
    private String disposeResult;

    /**
     * 处置描述（提交处置时必填，不少于10字符）
     */
    @Size(max = 512, message = "处置描述长度不能超过512")
    private String handlerResult;

    /**
     * 现场照片（逗号分隔多张，提交处置时可选）
     */
    private String handlerImages;

    /**
     * 处置耗时（分钟，提交处置时可选）
     */
    private Integer handlerCost;
}
