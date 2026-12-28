package plus.ruoyi.business.workorder.service;

import plus.ruoyi.business.workorder.domain.AlarmTicket;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderAcceptBo;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderAuditBo;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderBo;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderDisposalBo;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderRejectBo;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderTransferBo;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderVoidBo;
import plus.ruoyi.business.workorder.domain.vo.WorkOrderDetailVo;
import plus.ruoyi.business.workorder.domain.vo.WorkOrderLogVo;
import plus.ruoyi.business.workorder.domain.vo.WorkOrderStatisticsVo;
import plus.ruoyi.business.workorder.domain.vo.WorkOrderVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.List;

/**
 * 工单服务接口
 * <p>
 * 工单把告警（或设备异常）落到具体的人：派单 → 接单 → 到场签到 → 提交处置 → 审核。
 * 对外的方法分两组：查询（列表、详情、留痕、统计）与流转动作（接单、签到、提交、转派、审核通过/退回、作废）。
 * <p>
 * 状态机：0待处理 → 1处理中 → 2待审核 → 3已完成，2 可退回为 4已退回后重新提交，非终态可作废为 5已作废。
 * 工单没有手工新建入口，唯一来源是「告警确认后自动生成」与「设备侧异常自动生成」。
 * <p>
 * 所有流转动作都要求操作者在岗且身份匹配：处置动作只认处置人，审核动作只认指定审核人。
 */
public interface IWorkOrderService {

    // ============================ 查询 ============================

    /**
     * 分页查询工单列表（全状态，工单列表页）
     *
     * @param bo        查询参数
     * @param pageQuery 分页参数
     * @return 分页结果（紧急程度高优先，同级按派单时间倒序）
     */
    PageResult<WorkOrderVo> page(WorkOrderBo bo, PageQuery pageQuery);

    /**
     * 查询工单详情（工单信息 + 关联告警 + 处置记录 + 全环节留痕）
     * <p>
     * 详情页需要的四块内容一次取齐，并附上当前用户可执行的动作标记。
     *
     * @param id 工单ID
     * @return 详情视图，设备类工单的关联告警为 null
     */
    WorkOrderDetailVo getDetail(Long id);

    /**
     * 查询工单的全环节留痕
     *
     * @param workOrderId 工单ID
     * @return 留痕列表，按时间正序
     */
    List<WorkOrderLogVo> listLogs(Long workOrderId);

    /**
     * 我的工单分页（待处理/处理中/待审核/已退回，处置人=当前用户）
     * <p>
     * 已退回也计入待办：被退回的单子要处置人重做，对处置人来说仍是待办。
     *
     * @param bo        查询参数（处置人由服务端强制覆盖）
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    PageResult<WorkOrderVo> pageMyTodo(WorkOrderBo bo, PageQuery pageQuery);

    /**
     * 我的已办工单分页（已完成/已作废，处置人=当前用户）
     *
     * @param bo        查询参数（处置人由服务端强制覆盖）
     * @param pageQuery 分页参数
     * @return 分页结果（按完成时间倒序）
     */
    PageResult<WorkOrderVo> pageMyDone(WorkOrderBo bo, PageQuery pageQuery);

    /**
     * 待审核工单分页（状态=待审核，指定审核人=当前用户）
     * <p>
     * 审核人由服务端强制覆盖为当前登录人，审核队列与实际可审核范围保持一致。
     *
     * @param bo        查询参数（审核人由服务端强制覆盖）
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    PageResult<WorkOrderVo> pagePendingAudit(WorkOrderBo bo, PageQuery pageQuery);

    /**
     * 工单统计（按状态计数、按处置人计数、平均处置时长、超时数）
     *
     * @param days 统计最近天数，为空时取默认 30 天
     * @return 统计视图
     */
    WorkOrderStatisticsVo getStatistics(Integer days);

    // ============================ 系统生成（无手工入口）============================

    /**
     * 告警确认后生成工单
     * <p>
     * 告警类工单的唯一生成入口，由告警确认动作调用；处置人与审核人都必须显式指定。
     *
     * @param ticket           已确认的告警记录
     * @param assigneeUserId   处置人ID
     * @param assigneeUserName 处置人姓名
     * @param auditorUserId    指定审核人ID
     * @param auditorUserName  指定审核人姓名
     * @param dispatchRemark   派单说明，可为空
     * @return 工单ID
     */
    Long createAlarmOrder(AlarmTicket ticket, Long assigneeUserId, String assigneeUserName,
                          Long auditorUserId, String auditorUserName, String dispatchRemark);

    /**
     * 设备侧异常生成工单
     * <p>
     * 设备离线、画面遮挡这类不需要人工复核的异常由设备模块直接派单，没有关联告警与紧急等级。
     *
     * @param sourceType       来源类型，见 WorkOrderSourceEnum，只接受非 ALARM 的三种
     * @param sourceDetail     来源说明（如「离线超过 30 分钟」）
     * @param channelId        通道ID，可为空
     * @param channelCode      通道编码，可为空
     * @param channelName      通道/设备名称
     * @param regionName       所属区域
     * @param groupId          设备分组ID
     * @param groupName        设备分组名称
     * @param assigneeUserId   处置人ID
     * @param assigneeUserName 处置人姓名
     * @param auditorUserId    指定审核人ID
     * @param auditorUserName  指定审核人姓名
     * @return 工单ID
     */
    Long createDeviceOrder(String sourceType, String sourceDetail,
                           Long channelId, String channelCode, String channelName, String regionName,
                           Long groupId, String groupName,
                           Long assigneeUserId, String assigneeUserName,
                           Long auditorUserId, String auditorUserName);

    // ============================ 处置动作 ============================

    /**
     * 接单（0待处理 → 1处理中），仅处置人本人可操作
     *
     * @param bo 操作参数
     * @return 影响行数
     */
    int accept(WorkOrderAcceptBo bo);

    /**
     * 到场签到（不改状态，仅记录时间与位置）
     *
     * @param bo 操作参数（经纬度可选）
     * @return 影响行数
     */
    int checkin(WorkOrderAcceptBo bo);

    /**
     * 提交处置（1处理中/4已退回 → 2待审核），同一事务写处置记录
     *
     * @param bo 操作参数
     * @return 影响行数
     */
    int submitDisposal(WorkOrderDisposalBo bo);

    /**
     * 转派（仅处理中且处置人本人可操作，转派后状态不变）
     *
     * @param bo 操作参数
     * @return 影响行数
     */
    int transfer(WorkOrderTransferBo bo);

    /**
     * 审核通过（2待审核 → 3已完成），同事务联动告警闭环与归档
     *
     * @param bo 操作参数
     * @return 影响行数
     */
    int auditPass(WorkOrderAuditBo bo);

    /**
     * 审核退回（2待审核 → 4已退回），不改告警状态
     *
     * @param bo 操作参数
     * @return 影响行数
     */
    int auditReject(WorkOrderRejectBo bo);

    /**
     * 作废工单（非终态 → 5已作废），关联告警退回待复核
     *
     * @param bo 操作参数
     * @return 影响行数
     */
    int voidOrder(WorkOrderVoidBo bo);
}
