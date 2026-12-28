package plus.ruoyi.business.workorder.service.impl;

import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import plus.ruoyi.business.workorder.dao.IAlarmTicketDao;
import plus.ruoyi.business.workorder.dao.IWorkOrderDao;
import plus.ruoyi.business.workorder.domain.AlarmTicket;
import plus.ruoyi.business.workorder.domain.WorkOrder;
import plus.ruoyi.business.workorder.domain.bo.TicketDisposalBo;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderAcceptBo;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderAuditBo;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderBo;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderDisposalBo;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderRejectBo;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderTransferBo;
import plus.ruoyi.business.workorder.domain.bo.WorkOrderVoidBo;
import plus.ruoyi.business.workorder.domain.vo.AlarmTicketVo;
import plus.ruoyi.business.workorder.domain.vo.WorkOrderDetailVo;
import plus.ruoyi.business.workorder.domain.vo.WorkOrderLogVo;
import plus.ruoyi.business.workorder.domain.vo.WorkOrderStatisticsVo;
import plus.ruoyi.business.workorder.domain.vo.WorkOrderVo;
import plus.ruoyi.business.workorder.enums.AlarmLevelEnum;
import plus.ruoyi.business.workorder.enums.AlarmTicketStatusEnum;
import plus.ruoyi.business.workorder.enums.CheckinStatusEnum;
import plus.ruoyi.business.workorder.enums.WorkOrderLogNodeEnum;
import plus.ruoyi.business.workorder.enums.WorkOrderSourceEnum;
import plus.ruoyi.business.workorder.enums.WorkOrderStatusEnum;
import plus.ruoyi.business.workorder.enums.YesNoFlagEnum;
import plus.ruoyi.business.workorder.service.IAlarmArchiveService;
import plus.ruoyi.business.workorder.service.ITicketDisposalService;
import plus.ruoyi.business.workorder.service.IWorkOrderLogService;
import plus.ruoyi.business.workorder.service.IWorkOrderService;
import plus.ruoyi.common.core.enums.DateTimeFormat;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.DateUtils;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;
import plus.ruoyi.common.redis.utils.RedisUtils;
import plus.ruoyi.common.satoken.utils.LoginHelper;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 工单服务实现
 * <p>
 * 工单是告警与设备异常落到「人」上的产物：一条告警确认后派给处置人，处置人接单、到场、提交处置，
 * 审核人通过后工单完成、告警闭环；设备侧异常（离线、遮挡等）也走同一套流转，只是没有关联告警。
 * <p>
 * 状态机：0待处理 → 1处理中 → 2待审核 → 3已完成；2 可退回为 4已退回，处置人改完后直接重新提交回 2；
 * 非终态可作废为 5已作废。完整、退回、作废都是终态。
 * <p>
 * 三条不变的约束：
 * <ol>
 *   <li>工单没有手工新建入口，只能由告警确认或设备异常自动生成；</li>
 *   <li>处置动作只能由处置人本人执行，审核动作只能由指定审核人执行，且审核人不能是处置人；</li>
 *   <li>只有审核通过才让告警闭环并归档，退回与作废都不算处置完成。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkOrderServiceImpl implements IWorkOrderService {

    /**
     * 工单编号前缀
     */
    private static final String ORDER_NO_PREFIX = "WO";

    /**
     * 告警确认后工单的来源说明：这类工单来自人工复核「确认火情」
     */
    private static final String ALARM_SOURCE_DETAIL = "识别结果一致，人工确认";

    /**
     * 生成工单的留痕文案
     */
    private static final String LOG_CREATE = "告警确认后自动生成工单";

    /**
     * 签到留痕的位置前缀
     */
    private static final String LOG_CHECKIN_LOCATION = "签到位置：";

    /**
     * 毫秒换算：一分钟
     */
    private static final long MILLIS_PER_MINUTE = 60L * 1000L;

    /**
     * 统计默认天数
     */
    private static final int DEFAULT_STAT_DAYS = 30;

    private final IWorkOrderDao workOrderDao;
    private final IAlarmTicketDao alarmTicketDao;
    private final ITicketDisposalService ticketDisposalService;
    private final IWorkOrderLogService workOrderLogService;
    private final IAlarmArchiveService alarmArchiveService;


    // ============================ 查询 ============================

    /**
     * 分页查询工单列表
     * <p>
     * 按派单时间倒序，新派出的单子排最前；每行都会补齐告警缩略图与当前用户可用的按钮，
     * 前端不再自己判断「这个按钮该不该亮」。
     *
     * @param bo        查询参数
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    @Override
    public PageResult<WorkOrderVo> page(WorkOrderBo bo, PageQuery pageQuery) {
        PlusLambdaQuery<WorkOrder> wrapper = workOrderDao.buildQueryWrapper(bo);
        wrapper.orderByDesc(WorkOrder::getDispatchTime);
        return pageAndFill(wrapper, pageQuery);
    }

    /**
     * 查询工单详情
     * <p>
     * 一次返回四块内容：工单主体、关联告警、处置记录、全环节留痕。设备类工单没有关联告警，
     * 告警部分为 null；告警的图片、识别结果、告警时间会覆盖到工单视图上，详情页不必再单独取一次告警。
     *
     * @param id 工单ID
     * @return 详情视图
     */
    @Override
    public WorkOrderDetailVo getDetail(Long id) {
        WorkOrder order = getOrderForUpdate(id);
        WorkOrderVo orderVo = MapstructUtils.convert(order, WorkOrderVo.class);
        fillActions(orderVo);

        WorkOrderDetailVo detail = new WorkOrderDetailVo();
        detail.setWorkOrder(orderVo);

        // 设备类工单没有关联告警，此处为 null，前端按空值处理
        AlarmTicket ticket = order.getAlarmTicketId() == null ? null : alarmTicketDao.getById(order.getAlarmTicketId());
        detail.setAlarmTicket(MapstructUtils.convert(ticket, AlarmTicketVo.class));
        if (ticket != null && orderVo != null) {
            orderVo.setAlgoResultName(ticket.getAlgoResultName());
            orderVo.setImageUrl(ticket.getImageUrl());
            orderVo.setAlarmTime(ticket.getAlarmTime());
        }

        detail.setDisposals(ticketDisposalService.listByWorkOrderId(order.getId()));
        detail.setLogs(workOrderLogService.listByWorkOrderId(order.getId()));
        return detail;
    }

    /**
     * 查询工单的全环节留痕
     *
     * @param workOrderId 工单ID
     * @return 留痕列表
     */
    @Override
    public List<WorkOrderLogVo> listLogs(Long workOrderId) {
        return workOrderLogService.listByWorkOrderId(workOrderId);
    }

    /**
     * 我的工单分页
     * <p>
     * 「我的待办」= 处置人是我、且还没走完的单子，包含已退回：被退回的单子要处置人重新做，
     * 对它来说仍是待办，漏掉这一状态会让退回的单子从处置人的视野里消失。
     * 处置人条件由服务端强制覆盖，不接受前端传入，防止越权看他人待办。
     *
     * @param bo        查询参数
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    @Override
    public PageResult<WorkOrderVo> pageMyTodo(WorkOrderBo bo, PageQuery pageQuery) {
        bo.setAssigneeUserId(LoginHelper.getUserId());
        PlusLambdaQuery<WorkOrder> wrapper = workOrderDao.buildQueryWrapper(bo);
        wrapper.in(WorkOrder::getStatus, List.of(
            WorkOrderStatusEnum.PENDING.getCode(),
            WorkOrderStatusEnum.PROCESSING.getCode(),
            WorkOrderStatusEnum.PENDING_AUDIT.getCode(),
            WorkOrderStatusEnum.REJECTED.getCode()));
        wrapper.orderByDesc(WorkOrder::getDispatchTime);
        return pageAndFill(wrapper, pageQuery);
    }

    /**
     * 我的已办工单分页
     * <p>
     * 已完成与已作废都算「已办」：作废虽然不算处置完成，但单子已经结束、不再需要处置人跟进，
     * 留在待办里没有意义。按提交处置时间倒序，最近提交的排前面。
     *
     * @param bo        查询参数
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    @Override
    public PageResult<WorkOrderVo> pageMyDone(WorkOrderBo bo, PageQuery pageQuery) {
        bo.setAssigneeUserId(LoginHelper.getUserId());
        PlusLambdaQuery<WorkOrder> wrapper = workOrderDao.buildQueryWrapper(bo);
        wrapper.in(WorkOrder::getStatus, List.of(
            WorkOrderStatusEnum.FINISHED.getCode(),
            WorkOrderStatusEnum.VOIDED.getCode()));
        wrapper.orderByDesc(WorkOrder::getFinishTime);
        return pageAndFill(wrapper, pageQuery);
    }

    /**
     * 待审核工单分页
     * <p>
     * 只给「指定审核人是我」且状态为待审核的单子。审核人同样由服务端覆盖：
     * 审核是责任动作，能看到的队列必须与实际能审核的范围一致。
     *
     * @param bo        查询参数
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    @Override
    public PageResult<WorkOrderVo> pagePendingAudit(WorkOrderBo bo, PageQuery pageQuery) {
        // 审核人由服务端强制覆盖：待审核列表只给"指定审核人是我"的工单
        bo.setAuditorUserId(LoginHelper.getUserId());
        PlusLambdaQuery<WorkOrder> wrapper = workOrderDao.buildQueryWrapper(bo);
        wrapper.eq(WorkOrder::getStatus, WorkOrderStatusEnum.PENDING_AUDIT.getCode());
        wrapper.orderByDesc(WorkOrder::getFinishTime);
        return pageAndFill(wrapper, pageQuery);
    }

    /**
     * 工单统计
     * <p>
     * 只统计派单时间在最近 N 天内的工单，按状态计数、按处置人统计完成量与平均时长。
     * 平均处置时长取「派单 → 审核通过」：派单到审核通过才是端到端耗时，
     * 只算接单到提交会漏掉排队与审核这两段。
     *
     * @param days 统计最近天数，空或非正数取默认 30 天
     * @return 统计视图
     */
    @Override
    public WorkOrderStatisticsVo getStatistics(Integer days) {
        int statDays = days == null || days <= 0 ? DEFAULT_STAT_DAYS : days;
        Date from = new Date(DateUtils.getNowDate().getTime() - (long) statDays * 24 * 60 * MILLIS_PER_MINUTE);
        PlusLambdaQuery<WorkOrder> lqw = PlusLambdaQuery.of();
        lqw.ge(WorkOrder::getDispatchTime, from);
        List<WorkOrder> all = workOrderDao.list(lqw);

        WorkOrderStatisticsVo vo = new WorkOrderStatisticsVo();
        vo.setStatusCounts(all.stream()
            .collect(Collectors.groupingBy(WorkOrder::getStatus, Collectors.counting())));

        List<WorkOrder> doneOrders = all.stream()
            .filter(o -> WorkOrderStatusEnum.FINISHED.getCode().equals(o.getStatus()))
            .toList();
        Map<String, List<WorkOrder>> byAssignee = doneOrders.stream()
            .filter(o -> StringUtils.isNotBlank(o.getAssigneeUserName()))
            .collect(Collectors.groupingBy(WorkOrder::getAssigneeUserName));
        vo.setAssigneeStats(byAssignee.entrySet().stream()
            .map(e -> {
                WorkOrderStatisticsVo.AssigneeStat s = new WorkOrderStatisticsVo.AssigneeStat();
                s.setAssigneeUserName(e.getKey());
                s.setTotalCount((long) e.getValue().size());
                s.setAvgDisposalMinutes(avgDisposalMinutes(e.getValue()));
                return s;
            })
            .sorted((a, b) -> Long.compare(b.getTotalCount(), a.getTotalCount()))
            .toList());
        vo.setAvgDisposalMinutes(avgDisposalMinutes(doneOrders));
        return vo;
    }

    // ============================ 系统生成 ============================

    /**
     * 告警确认后生成工单
     * <p>
     * 这是告警类工单的唯一入口，调用方是告警确认动作。工单里的通道、区域、分组、等级全部从告警抄一遍，
     * 之后告警改了、设备换了分组，工单仍是派单当时的现场信息。
     * <p>
     * 处置人与审核人都必须显式给出：工单要落到具体的人头上，缺一个都不允许生成，
     * 宁可让确认动作当场报错，也不要生成一张没人认领的单子。
     *
     * @param ticket           已确认的告警
     * @param assigneeUserId   处置人ID
     * @param assigneeUserName 处置人姓名
     * @param auditorUserId    指定审核人ID
     * @param auditorUserName  指定审核人姓名
     * @param dispatchRemark   派单说明
     * @return 工单ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createAlarmOrder(AlarmTicket ticket, Long assigneeUserId, String assigneeUserName,
                                 Long auditorUserId, String auditorUserName, String dispatchRemark) {
        if (assigneeUserId == null) {
            throw ServiceException.of("处置人不能为空");
        }
        if (auditorUserId == null) {
            throw ServiceException.of("审核人不能为空");
        }
        Date now = DateUtils.getNowDate();
        WorkOrder order = new WorkOrder();
        order.setOrderNo(generateOrderNo());
        order.setSourceType(WorkOrderSourceEnum.ALARM.getCode());
        order.setSourceDetail(ALARM_SOURCE_DETAIL);
        order.setAlarmTicketId(ticket.getId());
        order.setAlarmNo(ticket.getTicketNo());
        order.setChannelId(ticket.getChannelId());
        order.setChannelCode(ticket.getChannelCode());
        order.setChannelName(ticket.getChannelName());
        order.setRegionName(ticket.getRegionName());
        order.setGroupId(ticket.getGroupId());
        order.setGroupName(ticket.getGroupName());
        order.setLevel(ticket.getLevel());
        order.setAssigneeUserId(assigneeUserId);
        order.setAssigneeUserName(assigneeUserName);
        order.setAuditorUserId(auditorUserId);
        order.setAuditorUserName(auditorUserName);
        fillCreateBase(order, now);
        order.setDispatchRemark(dispatchRemark);
        workOrderDao.insert(order);
        workOrderLogService.recordSystem(order, WorkOrderLogNodeEnum.GENERATE,
            WorkOrderStatusEnum.PENDING.getCode(), LOG_CREATE);
        return order.getId();
    }

    /**
     * 设备侧异常生成工单
     * <p>
     * 设备离线、画面遮挡这类问题不需要走告警复核，由设备模块直接派单。与告警工单的区别只有两点：
     * 来源类型来自设备侧，且没有关联告警与紧急程度（列表里的等级列留空）。
     * <p>
     * 来源类型必须合法且不能是「火情告警」：告警工单只能经告警确认生成，
     * 否则会出现一张没有对应告警的「告警工单」，告警端的在途数与工单端的口径就对不上了。
     *
     * @param sourceType       来源类型
     * @param sourceDetail     来源说明
     * @param channelId        通道ID
     * @param channelCode      通道编码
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
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createDeviceOrder(String sourceType, String sourceDetail,
                                  Long channelId, String channelCode, String channelName, String regionName,
                                  Long groupId, String groupName,
                                  Long assigneeUserId, String assigneeUserName,
                                  Long auditorUserId, String auditorUserName) {
        if (WorkOrderSourceEnum.ALARM.getCode().equals(sourceType)) {
            throw ServiceException.of("设备类工单的来源不能是火情告警，告警工单由告警确认时生成");
        }
        if (!WorkOrderSourceEnum.isValid(sourceType)) {
            throw ServiceException.of("工单来源不合法：" + sourceType);
        }
        if (assigneeUserId == null) {
            throw ServiceException.of("处置人不能为空");
        }
        if (auditorUserId == null) {
            throw ServiceException.of("审核人不能为空");
        }
        Date now = DateUtils.getNowDate();
        WorkOrder order = new WorkOrder();
        order.setOrderNo(generateOrderNo());
        order.setSourceType(sourceType);
        order.setSourceDetail(sourceDetail);
        // 设备类工单没有告警、没有紧急程度，等级与告警关联都留空，详情页按「无关联告警」展示
        order.setAlarmTicketId(null);
        order.setChannelId(channelId);
        order.setChannelCode(channelCode);
        order.setChannelName(channelName);
        order.setRegionName(regionName);
        order.setGroupId(groupId);
        order.setGroupName(groupName);
        order.setAssigneeUserId(assigneeUserId);
        order.setAssigneeUserName(assigneeUserName);
        order.setAuditorUserId(auditorUserId);
        order.setAuditorUserName(auditorUserName);
        fillCreateBase(order, now);
        workOrderDao.insert(order);
        workOrderLogService.recordSystem(order, WorkOrderLogNodeEnum.GENERATE,
            WorkOrderStatusEnum.PENDING.getCode(), sourceDetail);
        return order.getId();
    }

    // ============================ 处置动作 ============================

    /**
     * 接单
     * <p>
     * 工单派出后的第一个动作，把「待处理」推进到「处理中」并记下接单时间。
     * 只有处置人本人能接：避免别人替处置人「签字」后，真正的处置人不知道这单已经开始了。
     *
     * @param bo 操作参数
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int accept(WorkOrderAcceptBo bo) {
        WorkOrder order = getOrderForUpdate(bo.getWorkOrderId());
        requireStatus(order, WorkOrderStatusEnum.PENDING, "仅待处理状态的工单可接单");
        requireAssignee(order);
        Date now = DateUtils.getNowDate();
        String before = order.getStatus();
        order.setStatus(WorkOrderStatusEnum.PROCESSING.getCode());
        order.setAcceptTime(now);
        int rows = workOrderDao.updateById(order);
        workOrderLogService.record(order, WorkOrderLogNodeEnum.ACCEPT, before, order.getStatus(), null);
        return rows;
    }

    /**
     * 到场签到（只记录，不校验位置、也不作为提交处置的前置条件）
     * <p>
     * 签到记的是「人到了现场」这件事以及到达时的经纬度，用于事后核查到场时间；
     * 不强绑提交处置，是因为现场常出现没信号、GPS 漂移，把签到设成必填会卡住真正干完活的处置人。
     * 重复签到直接拒绝，保留第一次到达的时间。
     *
     * @param bo 操作参数
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int checkin(WorkOrderAcceptBo bo) {
        WorkOrder order = getOrderForUpdate(bo.getWorkOrderId());
        requireStatus(order, WorkOrderStatusEnum.PROCESSING, "仅处理中状态的工单可签到");
        requireAssignee(order);
        if (CheckinStatusEnum.CHECKED.getCode().equals(order.getCheckinStatus())) {
            throw ServiceException.of("该工单已签到，请勿重复签到");
        }
        Date now = DateUtils.getNowDate();
        order.setCheckinStatus(CheckinStatusEnum.CHECKED.getCode());
        order.setCheckinTime(now);
        order.setCheckinLongitude(bo.getCheckinLongitude());
        order.setCheckinLatitude(bo.getCheckinLatitude());
        int rows = workOrderDao.updateById(order);
        workOrderLogService.record(order, WorkOrderLogNodeEnum.CHECKIN,
            order.getStatus(), order.getStatus(), LOG_CHECKIN_LOCATION + formatLocation(bo));
        return rows;
    }

    /**
     * 提交处置
     * <p>
     * 处置人把现场处置结果提交上去，工单进入待审核等待审核人判定。
     * 提交时做三件事：写一条处置记录（现场经过、烧毁面积、照片等）、把工单推进到待审核、
     * 把提交时间记进提交处置时间字段（「派单→审核通过」的时长统计与列表排序都用它）。
     * <p>
     * 只有处理中与已退回两种状态可提交：已退回直接重新提交即可，不另设「继续处理」接口，
     * 这样退回重做的过程在留痕里始终是一条连贯的处理链。
     *
     * @param bo 操作参数
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int submitDisposal(WorkOrderDisposalBo bo) {
        WorkOrder order = getOrderForUpdate(bo.getWorkOrderId());
        // 退回后允许直接重新提交，不另设「继续处理」接口
        if (!WorkOrderStatusEnum.PROCESSING.getCode().equals(order.getStatus())
            && !WorkOrderStatusEnum.REJECTED.getCode().equals(order.getStatus())) {
            throw ServiceException.of("仅处理中或已退回状态的工单可提交处置");
        }
        requireAssignee(order);

        TicketDisposalBo disposal = new TicketDisposalBo();
        disposal.setWorkOrderId(order.getId());
        disposal.setHandlerUserId(LoginHelper.getUserId());
        disposal.setHandlerUserName(LoginHelper.getUserName());
        disposal.setHandlerTime(DateUtils.getNowDate());
        disposal.setDisposeResult(bo.getDisposeResult());
        disposal.setFireStatus(bo.getFireStatus());
        disposal.setBurnedArea(bo.getBurnedArea());
        disposal.setDisposalAction(bo.getDisposalAction());
        disposal.setNeedSupport(bo.getNeedSupport());
        disposal.setHandlerResult(bo.getHandlerResult());
        disposal.setHandlerImages(bo.getHandlerImages());
        disposal.setHandlerCost(bo.getHandlerCost());
        ticketDisposalService.record(disposal);

        String before = order.getStatus();
        order.setStatus(WorkOrderStatusEnum.PENDING_AUDIT.getCode());
        // 记录每次提交的时间点，供"派单→审核通过"的时长统计与列表排序使用
        order.setFinishTime(DateUtils.getNowDate());
        int rows = workOrderDao.updateById(order);
        workOrderLogService.record(order, WorkOrderLogNodeEnum.SUBMIT, before, order.getStatus(),
            bo.getHandlerResult());
        return rows;
    }

    /**
     * 转派
     * <p>
     * 处置人把单子交给别人处理，状态保持处理中不变，只换处置人。
     * 转派前必须接单（处理中状态），转派必须有原因，转给同一个人没有意义、直接拒绝。
     * 留痕里同时记下转出方与转入方，时间线上能看出这单换过几次手。
     *
     * @param bo 操作参数
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int transfer(WorkOrderTransferBo bo) {
        WorkOrder order = getOrderForUpdate(bo.getWorkOrderId());
        requireStatus(order, WorkOrderStatusEnum.PROCESSING, "仅处理中状态的工单可转派");
        requireAssignee(order);
        if (bo.getAssigneeUserId().equals(order.getAssigneeUserId())) {
            throw ServiceException.of("新处置人不能与当前处置人相同");
        }
        String fromAssignee = order.getAssigneeUserName();
        order.setAssigneeUserId(bo.getAssigneeUserId());
        order.setAssigneeUserName(bo.getAssigneeUserName());
        int rows = workOrderDao.updateById(order);
        workOrderLogService.recordTransfer(order, fromAssignee, bo.getAssigneeUserName(), bo.getTransferReason());
        return rows;
    }

    /**
     * 审核通过（同事务联动告警闭环与归档）
     * <p>
     * 工单流转的终点，一次事务里完成三件事：工单置为已完成并记审核人、审核时间；
     * 关联告警置为已闭环并记关闭时间；把告警快照搬进归档表。
     * 三者必须同生共死：归档失败就整体回滚，否则会出现「工单已完成但归档缺失」的孤儿记录。
     * <p>
     * 只有审核通过才闭环告警，退回与作废都不动告警状态：处置没被认可，告警就不算处理完。
     *
     * @param bo 操作参数
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int auditPass(WorkOrderAuditBo bo) {
        WorkOrder order = getOrderForUpdate(bo.getWorkOrderId());
        requireStatus(order, WorkOrderStatusEnum.PENDING_AUDIT, "仅待审核状态的工单可审核");
        checkAuditor(order);
        Date now = DateUtils.getNowDate();
        String before = order.getStatus();
        order.setStatus(WorkOrderStatusEnum.FINISHED.getCode());
        order.setAuditUserId(LoginHelper.getUserId());
        order.setAuditUserName(LoginHelper.getUserName());
        order.setAuditTime(now);
        int rows = workOrderDao.updateById(order);
        workOrderLogService.record(order, WorkOrderLogNodeEnum.AUDIT_PASS, before, order.getStatus(),
            bo.getAuditOpinion());

        // 审核通过才闭环告警：退回不代表处置完成，不能提前归档
        AlarmTicket ticket = order.getAlarmTicketId() == null ? null : alarmTicketDao.getById(order.getAlarmTicketId());
        if (ticket != null) {
            ticket.setStatus(AlarmTicketStatusEnum.CLOSED.getCode());
            ticket.setCloseTime(now);
            alarmTicketDao.updateById(ticket);
            // 同事务写归档：归档失败则整个审核动作回滚，避免「工单已完成但归档缺失」
            alarmArchiveService.archiveClosed(ticket, order);
        }
        return rows;
    }

    /**
     * 审核退回
     * <p>
     * 审核人认为处置不合格，把单子退回给处置人重做，状态进入已退回并累加退回次数、记下退回原因。
     * 退回不动告警：告警仍挂在「已派单」上，等处置人改完重新提交、审核通过后才闭环。
     * 退回次数与最近一次退回原因要显式记录，处置人打开详情时能直接看到要改什么。
     *
     * @param bo 操作参数
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int auditReject(WorkOrderRejectBo bo) {
        WorkOrder order = getOrderForUpdate(bo.getWorkOrderId());
        requireStatus(order, WorkOrderStatusEnum.PENDING_AUDIT, "仅待审核状态的工单可退回");
        checkAuditor(order);
        Date now = DateUtils.getNowDate();
        String before = order.getStatus();
        order.setStatus(WorkOrderStatusEnum.REJECTED.getCode());
        order.setAuditUserId(LoginHelper.getUserId());
        order.setAuditUserName(LoginHelper.getUserName());
        order.setAuditTime(now);
        order.setRejectCount(order.getRejectCount() == null ? 1 : order.getRejectCount() + 1);
        order.setLastRejectReason(bo.getRejectReason());
        int rows = workOrderDao.updateById(order);
        workOrderLogService.record(order, WorkOrderLogNodeEnum.AUDIT_REJECT, before, order.getStatus(),
            bo.getRejectReason());
        // 退回不动告警：告警仍挂在已派单，等处置人重做后再次提交审核
        return rows;
    }

    /**
     * 作废工单
     * <p>
     * 用于「这一单不该存在」的情况（设备误报、重复派单等），任何未结束的工单都可作废，
     * 已结束的工单（已完成/已作废）不能再作废以免反复修改终态记录。
     * <p>
     * 作废后关联告警必须退回待复核并清空派单信息：否则告警永远挂在「已派单」，
     * 在途数只增不减，也没法重新派单。清空的是告警上的派单痕迹，工单本身的记录完整保留。
     *
     * @param bo 操作参数
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int voidOrder(WorkOrderVoidBo bo) {
        WorkOrder order = getOrderForUpdate(bo.getWorkOrderId());
        if (WorkOrderStatusEnum.isFinal(order.getStatus())) {
            throw ServiceException.of("工单已结束，不能作废");
        }
        Date now = DateUtils.getNowDate();
        String before = order.getStatus();
        order.setStatus(WorkOrderStatusEnum.VOIDED.getCode());
        order.setVoidUserId(LoginHelper.getUserId());
        order.setVoidUserName(LoginHelper.getUserName());
        order.setVoidTime(now);
        order.setVoidReason(bo.getVoidReason());
        int rows = workOrderDao.updateById(order);
        workOrderLogService.record(order, WorkOrderLogNodeEnum.VOID, before, order.getStatus(),
            bo.getVoidReason());

        // 告警退回待复核：否则告警永远挂在"已派单"，在途数只增不减，也无法重新派单
        // 只清派单相关字段，告警本身的识别结果、图片、规则快照都不动
        if (order.getAlarmTicketId() != null) {
            alarmTicketDao.lambdaUpdate()
                .set(AlarmTicket::getStatus, AlarmTicketStatusEnum.PENDING_REVIEW.getCode())
                .set(AlarmTicket::getWorkOrderId, null)
                .set(AlarmTicket::getAssigneeUserId, null)
                .set(AlarmTicket::getAssigneeUserName, null)
                .set(AlarmTicket::getAssignTime, null)
                .eq(AlarmTicket::getId, order.getAlarmTicketId())
                .update();
        }
        return rows;
    }

    // ============================ 私有方法 ============================

    /**
     * 分页并补充告警展示字段与按钮可用性
     * <p>
     * 列表页需要「图 + 能不能点按钮」两样东西，都在服务端一次补齐：
     * 告警信息按工单批量取（避免每行查一次告警），按钮可用性按当前登录人现算、不落库。
     *
     * @param wrapper   查询条件
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    private PageResult<WorkOrderVo> pageAndFill(PlusLambdaQuery<WorkOrder> wrapper, PageQuery pageQuery) {
        PageResult<WorkOrder> entityPage = workOrderDao.page(wrapper, pageQuery);
        PageResult<WorkOrderVo> voPage = entityPage.convert(WorkOrderVo.class);
        fillAlarmInfo(voPage.getRecords());
        voPage.getRecords().forEach(this::fillActions);
        return voPage;
    }

    /**
     * 填充新建工单的公共字段（状态、签到、计数、派单信息）
     * <p>
     * 新工单一律从「待处理、未签到、退回 0 次」开始，派单人与派单时间记录为当前操作者与当前时刻：
     * 派单时间同时是统计口径的起点和列表排序依据，必须在创建时一次性写定。
     *
     * @param order 待入库工单
     * @param now   当前时间
     */
    private void fillCreateBase(WorkOrder order, Date now) {
        order.setStatus(WorkOrderStatusEnum.PENDING.getCode());
        order.setCheckinStatus(CheckinStatusEnum.NOT_CHECKED.getCode());
        order.setRejectCount(0);
        order.setDispatchUserId(LoginHelper.getUserId());
        order.setDispatchUserName(LoginHelper.getUserName());
        order.setDispatchTime(now);
    }

    /**
     * 计算按钮可用性
     * <p>
     * 接单、处置、转派只对处置人本人开放；审核只对指定审核人开放且要求其不是处置人本人；
     * 作废只要工单未结束就允许。这些标记决定前端显示哪些按钮，
     * 服务端在真正的处置动作里还会再校验一次，页面标记不是权限边界。
     *
     * @param vo 工单视图
     */
    private void fillActions(WorkOrderVo vo) {
        Long currentUserId = LoginHelper.getUserId();
        String status = vo.getStatus();
        boolean isAssignee = currentUserId != null && currentUserId.equals(vo.getAssigneeUserId());
        boolean isAuditor = currentUserId != null && currentUserId.equals(vo.getAuditorUserId());
        vo.setCanAccept(WorkOrderStatusEnum.PENDING.getCode().equals(status) && isAssignee);
        vo.setCanDispose((WorkOrderStatusEnum.PROCESSING.getCode().equals(status)
            || WorkOrderStatusEnum.REJECTED.getCode().equals(status)) && isAssignee);
        // 审核人不能是处置人本人，这是审核独立性要求
        vo.setCanAudit(WorkOrderStatusEnum.PENDING_AUDIT.getCode().equals(status) && isAuditor && !isAssignee);
        vo.setCanTransfer(WorkOrderStatusEnum.PROCESSING.getCode().equals(status) && isAssignee);
        vo.setCanVoid(WorkOrderStatusEnum.canVoid(status));
    }

    /**
     * 批量补充关联告警展示字段
     * <p>
     * 列表页要显示告警的图片、识别结果与告警时间，一次按工单ID批量查告警再回填，
     * 避免每行查一次；设备类工单没有关联告警，保持字段为空由前端展示占位。
     *
     * @param records 工单视图列表
     */
    private void fillAlarmInfo(List<WorkOrderVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> ticketIds = records.stream()
            .map(WorkOrderVo::getAlarmTicketId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (CollUtil.isEmpty(ticketIds)) {
            return;
        }
        Map<Long, AlarmTicket> ticketMap = alarmTicketDao.listByIds(ticketIds).stream()
            .collect(Collectors.toMap(AlarmTicket::getId, t -> t));
        for (WorkOrderVo vo : records) {
            AlarmTicket ticket = ticketMap.get(vo.getAlarmTicketId());
            if (ticket != null) {
                vo.setImageUrl(ticket.getImageUrl());
                vo.setAlarmTime(ticket.getAlarmTime());
                vo.setAlgoResultName(ticket.getAlgoResultName());
            }
        }
    }

    /**
     * 校验工单状态
     * <p>
     * 每个流转动作都只接受一个合法起始状态，状态不符直接拒绝并说明该动作要求的状态，
     * 避免"点得动但没效果"（比如对已完成的工单再点接单）。
     *
     * @param order   工单
     * @param expect  期望状态
     * @param message 不满足时抛出的提示
     */
    private void requireStatus(WorkOrder order, WorkOrderStatusEnum expect, String message) {
        if (!expect.getCode().equals(order.getStatus())) {
            throw ServiceException.of(message);
        }
    }

    /**
     * 校验当前用户是该工单的处置人
     * <p>
     * 处置动作的责任边界：接单、签到、提交、转派都只能由被派单的人执行，
     * 别人代做会让留痕里的操作人与实际处置人对不上。
     *
     * @param order 工单
     */
    private void requireAssignee(WorkOrder order) {
        if (!LoginHelper.getUserId().equals(order.getAssigneeUserId())) {
            throw ServiceException.of("仅工单处置人本人可执行此操作");
        }
    }

    /**
     * 校验当前用户是该工单指定的审核人，且不是处置人本人
     * <p>
     * 三重校验依次给出三种提示：没指定审核人（配置问题）、不是指定审核人（权限问题）、
     * 自己审自己（独立性问题）。审核独立性是硬要求，处置人不能既干活又签字。
     *
     * @param order 工单
     */
    private void checkAuditor(WorkOrder order) {
        if (order.getAuditorUserId() == null) {
            throw ServiceException.of("该工单未指定审核人，请联系管理员补配");
        }
        if (!LoginHelper.getUserId().equals(order.getAuditorUserId())) {
            throw ServiceException.of("该工单的审核人是「" + order.getAuditorUserName() + "」，你不是指定审核人");
        }
        if (LoginHelper.getUserId().equals(order.getAssigneeUserId())) {
            throw ServiceException.of("不能审核自己处置的工单，请转交他人审核");
        }
    }

    /**
     * 格式化签到位置，供留痕展示
     *
     * @param bo 签到参数
     * @return 形如「120.1, 30.2」，缺经纬度时返回「未采集」
     */
    private String formatLocation(WorkOrderAcceptBo bo) {
        if (bo.getCheckinLongitude() == null || bo.getCheckinLatitude() == null) {
            return "未采集";
        }
        return bo.getCheckinLongitude() + ", " + bo.getCheckinLatitude();
    }

    /**
     * 计算平均处置时长（分钟，派单→审核通过），无有效数据返回 null
     * <p>
     * 缺派单时间或审核时间（未完成的单子）直接剔除，不拿 0 或不完整的一段去平均；
     * 保留一位小数，太精确的小数对管理者没有意义。
     *
     * @param orders 工单列表
     * @return 平均分钟数，无有效数据时返回 null
     */
    private Double avgDisposalMinutes(List<WorkOrder> orders) {
        List<Long> minutes = orders.stream()
            .filter(o -> o.getDispatchTime() != null && o.getAuditTime() != null)
            .map(o -> (o.getAuditTime().getTime() - o.getDispatchTime().getTime()) / MILLIS_PER_MINUTE)
            .toList();
        if (minutes.isEmpty()) {
            return null;
        }
        return Math.round(minutes.stream().mapToLong(Long::longValue).average().orElse(0) * 10.0) / 10.0;
    }

    /**
     * 生成工单编号：WO + yyyyMMdd + 3位序号
     * <p>
     * Redis 原子自增保证并发唯一，序号与库内冲突时继续自增重试；
     * 重试上限用完仍冲突说明序列被外部写坏，直接报错让人介入，不返回一个重复编号。
     *
     * @return 工单编号
     */
    private String generateOrderNo() {
        String datePart = DateUtils.parseDateToStr(DateTimeFormat.DATE, DateUtils.getNowDate()).replace("-", "");
        String prefix = ORDER_NO_PREFIX + datePart;
        String redisKey = "workorder:order:no:seq:" + datePart;
        for (int retry = 0; retry < 100; retry++) {
            long seq = RedisUtils.incrAtomicValue(redisKey);
            String orderNo = prefix + String.format("%03d", seq);
            PlusLambdaQuery<WorkOrder> existsWrapper = PlusLambdaQuery.of();
            existsWrapper.eq(WorkOrder::getOrderNo, orderNo);
            if (!workOrderDao.exists(existsWrapper)) {
                return orderNo;
            }
        }
        throw ServiceException.of("工单编号生成失败，请重试");
    }

    /**
     * 根据ID获取工单（不存在则抛异常）
     * <p>
     * 每个流转动作都从这里重新加载一次实体：前端传上来的是操作参数而不是工单本身，
     * 状态必须以库里当前值为准，否则两个人同时操作会互相覆盖。
     *
     * @param id 工单ID
     * @return 工单实体，必然非空
     */
    private WorkOrder getOrderForUpdate(Long id) {
        if (id == null) {
            throw ServiceException.of("工单ID不能为空");
        }
        WorkOrder order = workOrderDao.getById(id);
        if (order == null) {
            throw ServiceException.of("工单不存在");
        }
        return order;
    }
}
