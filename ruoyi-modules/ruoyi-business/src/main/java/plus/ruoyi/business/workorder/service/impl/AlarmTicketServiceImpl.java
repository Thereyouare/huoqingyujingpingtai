package plus.ruoyi.business.workorder.service.impl;

import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import plus.ruoyi.business.algorithmgateway.dao.IAiConfigDao;
import plus.ruoyi.business.algorithmgateway.domain.AiConfig;
import plus.ruoyi.business.algorithmgateway.enums.AlgoStatusEnum;
import plus.ruoyi.business.device.dao.IDeviceGroupDao;
import plus.ruoyi.business.device.dao.IDeviceInfoDao;
import plus.ruoyi.business.device.domain.DeviceGroup;
import plus.ruoyi.business.device.domain.DeviceInfo;
import plus.ruoyi.business.notify.service.INotifyDispatchService;
import plus.ruoyi.business.workorder.dao.IAlarmTicketDao;
import plus.ruoyi.business.workorder.domain.AlarmRule;
import plus.ruoyi.business.workorder.domain.AlarmTicket;
import plus.ruoyi.business.workorder.domain.bo.AlarmResultBo;
import plus.ruoyi.business.workorder.domain.bo.AlarmTicketBo;
import plus.ruoyi.business.workorder.domain.bo.RuleMatchContext;
import plus.ruoyi.business.workorder.domain.bo.TicketAuditBo;
import plus.ruoyi.business.workorder.domain.vo.AlarmConfirmDefaultVo;
import plus.ruoyi.business.workorder.domain.vo.AlarmReceiveResultVo;
import plus.ruoyi.business.workorder.domain.vo.AlarmTicketVo;
import plus.ruoyi.business.workorder.domain.vo.RuleMatchResultVo;
import plus.ruoyi.business.workorder.domain.vo.TicketStatisticsVo;
import plus.ruoyi.business.workorder.enums.AlarmLevelEnum;
import plus.ruoyi.business.workorder.enums.AlarmTicketStatusEnum;
import plus.ruoyi.business.workorder.enums.SuppressedFlagEnum;
import plus.ruoyi.business.workorder.service.IAlarmArchiveService;
import plus.ruoyi.business.workorder.service.IAlarmRouteService;
import plus.ruoyi.business.workorder.service.IAlarmRuleMatcher;
import plus.ruoyi.business.workorder.service.IAlarmTicketService;
import plus.ruoyi.business.workorder.service.IWorkOrderService;
import plus.ruoyi.common.core.dict.DictEnableStatus;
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
import plus.ruoyi.system.core.dao.ISysUserDao;
import plus.ruoyi.system.core.domain.SysUser;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 告警记录服务实现
 * <p>
 * 本类承担告警从「算法吐出结果」到「派人处置」这一段的全部业务：
 * <ol>
 *   <li><b>接收</b>：执行端识别出的每一条结果进来，先定位设备与分组，再按「算法 + 识别结果」找规则；</li>
 *   <li><b>过滤</b>：置信度不够或连续命中次数不够的落成抑制记录，不通知、不出现在任何列表；</li>
 *   <li><b>去重</b>：同一通道在去重窗口内已有活跃告警时直接合并，不重复生成；</li>
 *   <li><b>路由</b>：按设备分组负责人与当班值班人推给具体的人，推不到就进公共池；</li>
 *   <li><b>复核</b>：人工确认则生成工单派给处置人，人工判误报则直接归档。</li>
 * </ol>
 * <p>
 * 告警状态机：待复核 → 确认即派单 → 工单关闭后自动闭环；待复核 → 误报（终态）。
 * 状态单向流转，确认后不支持撤销。
 * <p>
 * 规则判定交给 {@link IAlarmRuleMatcher}；工单处置流程由 {@link WorkOrderServiceImpl} 负责；
 * 归档页数据由 {@link IAlarmArchiveService} 写入。
 *
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlarmTicketServiceImpl implements IAlarmTicketService {

    /**
     * 去重范围内参与判重的活跃状态（待复核 / 已派单）。
     * 已闭环的告警不再参与判重，同一个通道重新起火应该生成一条新告警。
     */
    private static final List<String> ACTIVE_STATUSES = List.of(
        AlarmTicketStatusEnum.PENDING_REVIEW.getCode(),
        AlarmTicketStatusEnum.CONFIRMED.getCode(),
        AlarmTicketStatusEnum.DISPATCHED.getCode());

    /**
     * 告警编号前缀
     */
    private static final String TICKET_NO_PREFIX = "ALM";

    /**
     * 确认意见最少字数：写清楚「画面里看到什么」，后续追责才有依据
     */
    private static final int MIN_AUDIT_OPINION_LENGTH = 5;

    /**
     * 图片以 BASE64 明文入库时补的 dataURL 前缀，让前端能直接当图片地址渲染
     */
    private static final String DATA_URL_PREFIX = "data:image/jpeg;base64,";

    /**
     * 可识别的图片地址前缀：命中这些前缀说明已经是 URL 或对象存储 key，不能再套 dataURL 头
     */
    private static final String[] IMAGE_URL_PREFIXES = {"data:", "http://", "https://", "oss:", "/"};

    /**
     * 图片文件扩展名：以这些结尾的一律按「对象存储 key」处理
     */
    private static final String[] IMAGE_FILE_SUFFIXES = {".jpg", ".jpeg", ".png", ".bmp", ".webp"};

    private final IAlarmTicketDao alarmTicketDao;
    private final IAiConfigDao aiConfigDao;
    private final IAlarmRuleMatcher alarmRuleMatcher;
    private final IWorkOrderService workOrderService;
    private final IAlarmRouteService alarmRouteService;
    private final INotifyDispatchService notifyDispatchService;
    private final IDeviceInfoDao deviceInfoDao;
    private final IDeviceGroupDao deviceGroupDao;
    private final ISysUserDao sysUserDao;
    private final IAlarmArchiveService alarmArchiveService;


    /**
     * 分页查询告警（实时告警页与全部状态查询共用）
     * <p>
     * 抑制记录不出现在任何列表里，这里统一过滤掉。
     * 排序按等级优先、同级按下告警时间倒序：高等级告警必须排在前面，否则会被大量低等级告警挤到后面。
     * 每行额外实时算出两个标记：是否公共池（没人认领且从未路由过）、分组负责人是否缺失——
     * 这两个判断依赖当前分组配置，存进表里会随配置变化而失真。
     *
     * @param bo        查询条件（含复核范围 mine/pool）
     * @param pageQuery 分页参数
     * @return 告警分页结果
     */
    @Override
    public PageResult<AlarmTicketVo> page(AlarmTicketBo bo, PageQuery pageQuery) {
        PlusLambdaQuery<AlarmTicket> wrapper = alarmTicketDao.buildQueryWrapper(bo);
        applyReviewScope(bo, wrapper);
        // 等级影响排序，等级高者优先；同级按告警时间倒序
        wrapper.orderByDesc(AlarmTicket::getLevel);
        wrapper.orderByDesc(AlarmTicket::getAlarmTime);
        PageResult<AlarmTicket> entityPage = alarmTicketDao.page(wrapper, pageQuery);
        PageResult<AlarmTicketVo> voPage = entityPage.convert(AlarmTicketVo.class);
        // 公共池标识与分组负责人缺失标识实时计算：没人认领且从未路由过 = 公共池
        for (AlarmTicketVo vo : voPage.getRecords()) {
            String status = vo.getStatus();
            boolean inPool = AlarmTicketStatusEnum.PENDING_REVIEW.getCode().equals(status)
                && vo.getClaimUserId() == null
                && vo.getRouteUserId() == null;
            vo.setPoolFlag(inPool ? 1 : 0);
            boolean missing = AlarmTicketStatusEnum.PENDING_REVIEW.getCode().equals(status) && !hasGroupOwner(vo.getGroupId());
            vo.setGroupOwnerMissingFlag(missing ? 1 : 0);
        }
        return voPage;
    }

    /**
     * 拼装复核范围条件
     * <p>
     * mine=我的待复核：认领给我的 或 路由给我的；
     * pool=公共池：未被认领 且 从未被路由过的待复核告警。
     * 同时把状态钉死在待复核：范围过滤只对待复核有意义，混进已派单的会让两个页签口径重叠。
     *
     * @param bo      查询条件
     * @param wrapper 查询包装器
     */
    private void applyReviewScope(AlarmTicketBo bo, PlusLambdaQuery<AlarmTicket> wrapper) {
        String scope = bo.getReviewScope();
        if (StringUtils.isBlank(scope)) {
            return;
        }
        Long userId = LoginHelper.getUserId();
        // 范围过滤仅针对待复核告警
        wrapper.eq(AlarmTicket::getStatus, AlarmTicketStatusEnum.PENDING_REVIEW.getCode());
        if ("mine".equals(scope)) {
            // SQL 中 AND 优先级高于 OR：认领给我的 或 路由给我的
            wrapper.and(w -> w.eq(AlarmTicket::getClaimUserId, userId)
                .or().eq(AlarmTicket::getRouteUserId, userId));
        } else if ("pool".equals(scope)) {
            wrapper.isNull(AlarmTicket::getClaimUserId)
                .isNull(AlarmTicket::getRouteUserId);
        }
    }

    /**
     * 根据ID查询告警详情
     *
     * @param id 告警主键
     * @return 告警展示对象，不存在返回 null
     */
    @Override
    public AlarmTicketVo get(Long id) {
        AlarmTicket entity = alarmTicketDao.getById(id);
        return MapstructUtils.convert(entity, AlarmTicketVo.class);
    }

    /**
     * 取「确认火情」弹窗的默认处置人（1207 告警管理 R2）
     * <p>
     * 只读、无副作用，也不抛业务异常：确认弹窗打开时就要把负责人带出来，
     * 这里报错会让用户连弹窗都打不开。分组缺失、未配负责人、负责人全部不可用三种情况
     * 都落在 tip 里提示，由用户在弹窗内手动指定。
     * <p>
     * 定位分组复用 confirmFire 的同一套逻辑（告警上的分组快照，缺失时按通道反查），
     * 保证「看到的默认值」与「真正派发时用的分组」是同一个。
     *
     * @param ticketId 告警ID
     * @return 默认值视图对象
     */
    @Override
    public AlarmConfirmDefaultVo getConfirmDefault(Long ticketId) {
        if (ticketId == null) {
            throw ServiceException.of("告警ID不能为空");
        }
        AlarmTicket ticket = alarmTicketDao.getById(ticketId);
        if (ticket == null) {
            throw ServiceException.of("告警不存在或已被删除");
        }
        AlarmConfirmDefaultVo vo = new AlarmConfirmDefaultVo();
        vo.setTicketId(ticketId);
        vo.setOwnerConfigured(false);
        vo.setOwnerCount(0);
        vo.setMultipleOwner(false);

        DeviceGroup group = resolveOwnerGroupQuietly(ticket);
        if (group == null) {
            vo.setTip("该告警的设备未归属任何设备分组，无法带出处置人，请手动指定");
            return vo;
        }
        vo.setGroupId(group.getId());
        vo.setGroupName(group.getGroupName());

        List<Long> ownerIds = parseOwnerIds(group.getOwnerUserIds());
        if (ownerIds.isEmpty()) {
            vo.setTip("设备分组[" + group.getGroupName() + "]未配置负责人，请手动指定处置人");
            return vo;
        }
        vo.setOwnerConfigured(true);
        vo.setOwnerCount(ownerIds.size());
        vo.setMultipleOwner(ownerIds.size() > 1);

        SysUser owner = firstAvailableOwner(ownerIds, group);
        if (owner == null) {
            vo.setTip("设备分组[" + group.getGroupName() + "]的负责人账号不存在或已停用，请手动指定处置人");
            return vo;
        }
        vo.setDefaultAssigneeUserId(owner.getUserId());
        vo.setDefaultAssigneeUserName(displayName(owner));
        vo.setTip(vo.getMultipleOwner()
            ? "该分组有 " + ownerIds.size() + " 位负责人，已默认带出第一位可用负责人「" + displayName(owner) + "」，可修改"
            : "已默认带出分组负责人「" + displayName(owner) + "」，可修改");
        return vo;
    }

    /**
     * 接收AI告警结果，自动生成告警记录
     * <p>
     * 处理流程：
     * <ol>
     *   <li>定位设备与分组（算法结果里已带设备信息，缺失时按通道ID回退查设备）；</li>
     *   <li>按「算法 + 识别结果」唯一匹配规则；没有规则关心这个识别结果就直接丢弃；</li>
     *   <li>去重：同通道、去重窗口内已有活跃告警则合并，返回已有告警编号；</li>
     *   <li>置信度、连续命中判定：达标 → 落正式告警待复核；未达标 → 落抑制记录，不通知、不出现在任何界面；</li>
     *   <li>正式告警按设备分组路由到人，并按其触达方式发通知。</li>
     * </ol>
     * 调用方只认返回体里的 isDuplicate 与 ticketId，不需要区分「被丢弃」「被抑制」「被合并」。
     *
     * @param bo 算法结果
     * @return 接收结果（重复时返回已有告警，丢弃或抑制时只有 isDuplicate=false）
     */
    @Override
    public AlarmReceiveResultVo receiveAlarm(AlarmResultBo bo) {
        if (bo == null || (bo.getAlgoId() == null && StringUtils.isBlank(bo.getAlgo()))
            || StringUtils.isBlank(bo.getAlarmType())) {
            throw ServiceException.of("识别算法与识别结果不能为空");
        }

        // 算法口径统一按 ID：优先用调用方传的 algoId，只带名称的老调用方按启用算法现查兜底
        AiConfig algoConfig = resolveAlgoConfig(bo);
        Long algoId = algoConfig != null ? algoConfig.getId() : bo.getAlgoId();
        String algoName = algoConfig != null ? algoConfig.getConfigName()
            : (StringUtils.isNotBlank(bo.getAlgo()) ? bo.getAlgo() : String.valueOf(bo.getAlgoId()));

        // 1. 定位设备与分组：算法结果已带 deviceId / groupId 时直接用，缺失时回退用通道ID查设备
        DeviceLocation location = resolveLocation(bo);

        // 2. 规则匹配 + 连续命中判定
        RuleMatchContext context = new RuleMatchContext();
        context.setAlgoId(algoId);
        context.setAlgoName(algoName);
        context.setAlarmType(bo.getAlarmType());
        context.setAlgoResultName(bo.getAlgoResultName());
        context.setConfidence(bo.getConfidence());
        context.setChannelId(bo.getChannelId());
        context.setDeviceId(location.deviceId);
        context.setGroupId(location.groupId);
        Date alarmTime = bo.getTimestamp() == null ? DateUtils.getNowDate() : bo.getTimestamp();
        context.setAlarmTimeMillis(alarmTime.getTime());
        context.setAllowedRuleIds(bo.getAllowedRuleIds());

        RuleMatchResultVo match = alarmRuleMatcher.match(context);
        if (match.getRule() == null) {
            // 没有对应规则，说明这个识别结果当前没有任何规则关心，直接丢弃
            log.info("识别结果无对应告警规则，丢弃：algo={} alarmType={} 原因={}",
                bo.getAlgo(), bo.getAlarmType(), match.getReason());
            AlarmReceiveResultVo vo = new AlarmReceiveResultVo();
            vo.setIsDuplicate(false);
            return vo;
        }

        // 3. 去重检查：同规则、同通道、去重窗口内已有正式告警则合并（抑制记录不参与去重）
        int effectiveDedupMinutes = resolveDedupWindowMinutes(match.getRule());
        AlarmTicket activeTicket = findActiveTicket(bo.getChannelId(), effectiveDedupMinutes);
        if (activeTicket != null) {
            log.info("重复告警被去重合并：channelId={} alarmType={} 主告警={} 窗口={}分钟",
                bo.getChannelId(), bo.getAlarmType(), activeTicket.getTicketNo(), effectiveDedupMinutes);
            AlarmReceiveResultVo vo = new AlarmReceiveResultVo();
            vo.setTicketId(activeTicket.getId());
            vo.setTicketNo(activeTicket.getTicketNo());
            vo.setStatus(activeTicket.getStatus());
            vo.setIsDuplicate(true);
            return vo;
        }

        // 4. 落库：达标的落正式告警，未达标的落抑制记录
        AlarmTicket ticket = buildTicket(bo, location, match, alarmTime, algoId, algoName);
        alarmTicketDao.insert(ticket);

        if (SuppressedFlagEnum.isSuppressed(ticket.getSuppressed())) {
            // 抑制记录只用于下次判定计数，不发通知、不做路由、不返回给前端
            log.info("连续命中未达阈值，记录抑制：algo={} result={} 命中={}/{} 规则={}",
                bo.getAlgo(), bo.getAlarmType(), match.getHitCount(), match.getRequiredHits(),
                match.getRule().getRuleName());
            AlarmReceiveResultVo vo = new AlarmReceiveResultVo();
            vo.setIsDuplicate(false);
            return vo;
        }

        // 5. 复核路由：按设备分组→值班区域→当前班次推人；失败仅日志，告警进公共池
        alarmRouteService.routeOnCreate(ticket);

        // 6. 通知分发：接收人由设备分组负责人决定，规则只决定走哪些触达方式
        notifyDispatchService.dispatchOnAlarmCreate(ticket);

        AlarmReceiveResultVo vo = new AlarmReceiveResultVo();
        vo.setTicketId(ticket.getId());
        vo.setTicketNo(ticket.getTicketNo());
        vo.setStatus(ticket.getStatus());
        vo.setIsDuplicate(false);
        return vo;
    }

    /**
     * 按必要参数直接接收告警并生成告警记录（供其他 Service 内部调用）
     * <p>
     * 不限定规则，所有已启用的规则都参与匹配。
     *
     * @param channelId   通道ID
     * @param channelCode 通道编码
     * @param algoId      识别算法ID
     * @param alarmType   识别结果
     * @param imageBase64 图片地址或 Base64 明文
     * @param confidence  置信度
     * @return 接收结果
     */
    @Override
    public AlarmReceiveResultVo receiveAlarm(Long channelId, String channelCode, Long algoId,
                                              String alarmType, String imageBase64, Double confidence) {
        return receiveAlarm(channelId, channelCode, algoId, alarmType, imageBase64, confidence, null);
    }

    /**
     * 按必要参数直接接收告警，并限制只能命中给定的告警规则（供抽帧任务调用）
     * <p>
     * 限定规则是因为一次抽帧任务只带了它自己的算法清单：任务只配了烟雾识别，
     * 就不该因为设备恰好挂在别的规则下而生成一条火焰告警。
     * 模型接收时间由服务端统一补充，不取调用方传入的时间，避免执行端时钟偏差影响去重窗口。
     *
     * @param channelId   通道ID
     * @param channelCode 通道编码
     * @param algoId      识别算法ID
     * @param alarmType   识别结果
     * @param imageBase64 图片地址或 Base64 明文
     * @param confidence  置信度
     * @param ruleIds     允许命中的规则ID，为空表示不限制
     * @return 接收结果
     */
    @Override
    public AlarmReceiveResultVo receiveAlarm(Long channelId, String channelCode, Long algoId,
                                              String alarmType, String imageBase64, Double confidence,
                                              List<Long> ruleIds) {
        if (channelId == null) {
            throw ServiceException.of("通道ID不能为空");
        }
        if (algoId == null) {
            throw ServiceException.of("识别算法不能为空");
        }
        if (StringUtils.isBlank(alarmType)) {
            throw ServiceException.of("识别结果不能为空");
        }
        AlarmResultBo bo = new AlarmResultBo();
        bo.setChannelId(channelId);
        bo.setChannelCode(channelCode);
        // 通道名称暂时取通道编码，保证告警列表上有可读的归属列
        bo.setChannelName(channelCode);
        bo.setAlgoId(algoId);
        bo.setAlarmType(alarmType);
        // 告警时间由服务端统一补充
        bo.setTimestamp(DateUtils.getNowDate());
        bo.setImageUrl(imageBase64);
        bo.setConfidence(confidence);
        bo.setAllowedRuleIds(ruleIds);
        return receiveAlarm(bo);
    }

    /**
     * 认领公共池告警，委托路由服务处理
     * <p>
     * 认领后告警归到当前登录人名下，其他人从公共池里看不到它。
     *
     * @param ticketId 告警主键
     * @return 影响行数
     */
    @Override
    public int claimFromPool(Long ticketId) {
        return alarmRouteService.claimFromPool(ticketId);
    }

    /**
     * 确认告警并直接派发工单
     * <p>
     * 校验顺序刻意放在前面：分组负责人是派发的前提，任何一步不满足就直接拦截，
     * 不生成一条无人认领的工单。
     * <p>
     * 依次完成：确定处置人（选了就用选的，没选回落到分组负责人）、确定审核人（必须明确指定且不能与处置人同一人）、
     * 生成工单、把告警状态改为已派单并写下复核信息。
     *
     * @param bo 复核参数
     * @return 生成的工单ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long confirmFire(TicketAuditBo bo) {
        if (bo.getTicketId() == null) {
            throw ServiceException.of("告警ID不能为空");
        }
        if (StringUtils.isBlank(bo.getAuditOpinion())
            || bo.getAuditOpinion().trim().length() < MIN_AUDIT_OPINION_LENGTH) {
            throw ServiceException.of("确认意见不能为空，且不少于" + MIN_AUDIT_OPINION_LENGTH + "个字");
        }

        AlarmTicket ticket = getTicketForUpdate(bo.getTicketId());
        if (!AlarmTicketStatusEnum.PENDING_REVIEW.getCode().equals(ticket.getStatus())) {
            throw ServiceException.of("告警不是待复核状态，无法确认");
        }

        // 1. 处置人：优先取前端指定的，未指定时回落到分组负责人
        DeviceGroup group = resolveOwnerGroup(ticket);
        SysUser owner = resolveOwnerUser(group);
        SysUser assignee = bo.getAssigneeUserId() == null ? owner
            : resolveSpecifiedUser(bo.getAssigneeUserId(), "处置人");
        String assigneeUserName = StringUtils.isNotBlank(bo.getAssigneeUserName())
            ? bo.getAssigneeUserName() : displayName(assignee);

        // 2. 审核人必须明确指定，且不能与处置人是同一人
        if (bo.getAuditorUserId() == null) {
            throw ServiceException.of("请指定审核人");
        }
        SysUser auditor = resolveSpecifiedUser(bo.getAuditorUserId(), "审核人");
        if (auditor.getUserId().equals(assignee.getUserId())) {
            throw ServiceException.of("审核人不能与处置人是同一人，请另选一位");
        }
        String auditorUserName = StringUtils.isNotBlank(bo.getAuditorUserName())
            ? bo.getAuditorUserName() : displayName(auditor);

        // 3. 生成工单并直接派给处置人，同时把审核人写到工单上
        Long workOrderId = workOrderService.createAlarmOrder(ticket,
            assignee.getUserId(), assigneeUserName,
            auditor.getUserId(), auditorUserName, null);

        // 4. 回写告警状态与派发信息
        Date now = DateUtils.getNowDate();
        ticket.setStatus(AlarmTicketStatusEnum.DISPATCHED.getCode());
        ticket.setAuditUserId(LoginHelper.getUserId());
        ticket.setAuditUserName(LoginHelper.getUserName());
        ticket.setAuditTime(now);
        ticket.setAuditOpinion(bo.getAuditOpinion());
        ticket.setWorkOrderId(workOrderId);
        ticket.setAssigneeUserId(assignee.getUserId());
        ticket.setAssigneeUserName(assigneeUserName);
        ticket.setAssignTime(now);
        alarmTicketDao.updateById(ticket);

        log.info("告警确认并派发：ticketNo={} 分组={} 处置人={} 审核人={} 工单ID={}",
            ticket.getTicketNo(), group.getGroupName(), assigneeUserName, auditorUserName, workOrderId);
        return workOrderId;
    }

    /**
     * 标记误报（误报原因必填，不派单，告警直接进入归档）
     * <p>
     * 误报是终态，同时写关闭时间：归档页只分「已闭环」和「误报」两类，
     * 误报不经过工单，所以不能等工单关闭来触发归档，这里当场归档。
     *
     * @param bo 复核参数（告警ID + 误报原因）
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int markFalse(TicketAuditBo bo) {
        if (bo.getTicketId() == null) {
            throw ServiceException.of("告警ID不能为空");
        }
        if (StringUtils.isBlank(bo.getFalseReason())) {
            throw ServiceException.of("误报原因不能为空");
        }
        AlarmTicket ticket = getTicketForUpdate(bo.getTicketId());
        if (!AlarmTicketStatusEnum.PENDING_REVIEW.getCode().equals(ticket.getStatus())) {
            throw ServiceException.of("告警不是待复核状态，无法标记误报");
        }
        Date now = DateUtils.getNowDate();
        ticket.setStatus(AlarmTicketStatusEnum.FALSE_ALARM.getCode());
        ticket.setAuditUserId(LoginHelper.getUserId());
        ticket.setAuditUserName(LoginHelper.getUserName());
        ticket.setAuditTime(now);
        ticket.setFalseReason(bo.getFalseReason());
        // 误报告警直接关闭
        ticket.setCloseTime(now);
        int rows = alarmTicketDao.updateById(ticket);
        // 误报即刻归档：归档页只有「已闭环」「误报」两类，误报不需要等工单
        alarmArchiveService.archiveFalse(ticket);
        return rows;
    }

    /**
     * 批量标记误报（仅处理待复核状态，其他状态跳过）
     * <p>
     * 逐条调用单条误报，单条失败不影响其余条目；但一条都没成功时整体报错，
     * 否则用户会看到「操作成功」却什么都没变。
     *
     * @param bo 复核参数（多个告警ID + 统一误报原因）
     * @return 实际处理条数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchMarkFalse(TicketAuditBo bo) {
        if (CollUtil.isEmpty(bo.getTicketIds())) {
            throw ServiceException.of("请选择需要标记误报的告警");
        }
        if (StringUtils.isBlank(bo.getFalseReason())) {
            throw ServiceException.of("误报原因不能为空");
        }
        int count = 0;
        for (Long ticketId : bo.getTicketIds()) {
            try {
                TicketAuditBo single = new TicketAuditBo();
                single.setTicketId(ticketId);
                single.setFalseReason(bo.getFalseReason());
                markFalse(single);
                count++;
            } catch (ServiceException e) {
                // 非待复核状态跳过，不影响其他告警处理；仍打出堆栈，避免把「框架异常」也当成状态不符静默吞掉
                log.info("批量误报跳过：ticketId={} 原因={}", ticketId, e.getMessage(), e);
            }
        }
        if (count == 0) {
            throw ServiceException.of("所选告警均不是待复核状态，未处理任何记录");
        }
        log.info("批量标记误报完成：选中{}条，成功{}条，操作人={}", bo.getTicketIds().size(), count, LoginHelper.getUserName());
        return count;
    }

    /**
     * 获取告警统计（告警页顶部卡片）
     * <p>
     * 只统计正式告警；闭环率与误报率的分母是「已复核」= 已闭环 + 误报，
     * 不含待复核与已派单（它们还没出结论，计入分母会把统计拉低）。
     * <p>
     * 待复核数不限今日：它反映的是实时积压，把历史积压藏掉会让值班看不出待办量。
     * 平均复核时长取「告警时间 → 复核时间」，平均处置时长取「派单时间 → 关闭时间」，
     * 两段口径分开算，混在一起看不出瓶颈在复核还是在处置。
     *
     * @return 统计结果
     */
    @Override
    public TicketStatisticsVo getStatistics() {
        TicketStatisticsVo vo = new TicketStatisticsVo();
        Date now = DateUtils.getNowDate();
        Date todayBegin = todayBegin(now);

        // 今日告警总数
        vo.setTodayTotal(countBy(wrapper -> wrapper.ge(AlarmTicket::getAlarmTime, todayBegin)
            .le(AlarmTicket::getAlarmTime, now)));
        // 待复核数（不限今日，反映实时积压）
        vo.setPendingCount(countBy(wrapper -> wrapper.eq(AlarmTicket::getStatus,
            AlarmTicketStatusEnum.PENDING_REVIEW.getCode())));
        // 今日确认数：已派单与已闭环都算确认成立
        vo.setTodayConfirmed(countBy(wrapper -> wrapper.in(AlarmTicket::getStatus,
                List.of(AlarmTicketStatusEnum.DISPATCHED.getCode(), AlarmTicketStatusEnum.CLOSED.getCode()))
            .ge(AlarmTicket::getAuditTime, todayBegin)));
        // 今日误报数
        vo.setTodayFalse(countBy(wrapper -> wrapper.eq(AlarmTicket::getStatus,
            AlarmTicketStatusEnum.FALSE_ALARM.getCode())
            .ge(AlarmTicket::getAuditTime, todayBegin)));

        // 确认率/误报率（分母只算已复核）
        long audited = vo.getTodayConfirmed() + vo.getTodayFalse();
        if (audited > 0) {
            vo.setConfirmRate(Math.round(vo.getTodayConfirmed() * 10000.0 / audited) / 100.0);
            vo.setFalseRate(Math.round(vo.getTodayFalse() * 10000.0 / audited) / 100.0);
        } else {
            vo.setConfirmRate(0.0);
            vo.setFalseRate(0.0);
        }

        // 平均复核时长（秒）：仅统计今日已复核（有复核时间）的告警
        PlusLambdaQuery<AlarmTicket> auditWrapper = PlusLambdaQuery.of();
        auditWrapper.select(AlarmTicket::getAlarmTime, AlarmTicket::getAuditTime);
        auditWrapper.isNotNull(AlarmTicket::getAuditTime);
        auditWrapper.ge(AlarmTicket::getAuditTime, todayBegin);
        List<AlarmTicket> auditedTickets = alarmTicketDao.list(auditWrapper);
        double avgAudit = auditedTickets.stream()
            .filter(t -> t.getAuditTime() != null && t.getAlarmTime() != null)
            .mapToLong(t -> (t.getAuditTime().getTime() - t.getAlarmTime().getTime()) / 1000)
            .average().orElse(0.0);
        vo.setAvgAuditTime(Math.round(avgAudit * 10.0) / 10.0);

        // 平均处置时长（分钟）：派单→关闭
        PlusLambdaQuery<AlarmTicket> disposalWrapper = PlusLambdaQuery.of();
        disposalWrapper.select(AlarmTicket::getAssignTime, AlarmTicket::getCloseTime);
        disposalWrapper.isNotNull(AlarmTicket::getAssignTime);
        disposalWrapper.isNotNull(AlarmTicket::getCloseTime);
        disposalWrapper.ge(AlarmTicket::getCloseTime, todayBegin);
        List<AlarmTicket> closedTickets = alarmTicketDao.list(disposalWrapper);
        double avgDisposal = closedTickets.stream()
            .filter(t -> t.getAssignTime() != null && t.getCloseTime() != null)
            .mapToLong(t -> (t.getCloseTime().getTime() - t.getAssignTime().getTime()) / 60000)
            .average().orElse(0.0);
        vo.setAvgDisposalTime(Math.round(avgDisposal * 10.0) / 10.0);
        return vo;
    }

    // =========== 私有方法 ==========

    /**
     * 组装告警记录实体
     * <p>
     * 把算法结果、设备定位结果、规则判定结果拼成一条待入库的告警。
     * 所有字段都是「快照」：分组名、规则名、等级、置信度一律当场复制一份，
     * 之后规则被改、分组被改名，这条告警展示的仍是当时判定的依据。
     * 新告警固定从待复核开始，抑制标记由规则判定结果决定。
     *
     * @param bo        算法结果
     * @param location  设备与分组定位结果
     * @param match     规则匹配结果
     * @param alarmTime 告警时间
     * @return 待入库的告警记录
     */
    private AlarmTicket buildTicket(AlarmResultBo bo, DeviceLocation location,
                                    RuleMatchResultVo match, Date alarmTime, Long algoId, String algoName) {
        AlarmTicket ticket = new AlarmTicket();
        ticket.setTicketNo(generateTicketNo());
        ticket.setChannelId(bo.getChannelId());
        ticket.setChannelCode(bo.getChannelCode());
        ticket.setChannelName(bo.getChannelName());
        ticket.setRegionName(bo.getRegionName());
        ticket.setAlarmTime(alarmTime);

        // 设备与分组快照：判定不看分组，但确认派发要找负责人、统计要按分组，所以必须落库
        ticket.setGroupId(location.groupId);
        ticket.setGroupName(location.groupName);

        // 算法与识别结果快照：ID 参与后续追溯，名称只作展示
        ticket.setAlgoId(algoId);
        ticket.setAlgo(algoName);
        ticket.setAlarmType(bo.getAlarmType());
        ticket.setAlgoResultName(StringUtils.isNotBlank(bo.getAlgoResultName())
            ? bo.getAlgoResultName() : bo.getAlarmType());

        // 命中帧信息：一条告警只对应一张帧
        ticket.setFrameNo(bo.getFrameNo());
        ticket.setFrameTime(bo.getFrameTime());
        ticket.setFramePath(bo.getFramePath());

        // 图片地址归一化：Base64 补 dataURL 头供前端直接渲染；已经是 URL 或对象存储 key 的保持原样
        ticket.setImageUrl(normalizeImageUrl(bo.getImageUrl()));
        ticket.setBbox(bo.getBboxJson());
        ticket.setAiConfidence(bo.getConfidence());
        ticket.setAiResponse(bo.getRawResponse());

        // 规则与判定快照
        AlarmRule rule = match.getRule();
        ticket.setMatchRuleId(rule.getId());
        ticket.setMatchRuleName(rule.getRuleName());
        ticket.setHitCount(match.getHitCount());
        ticket.setSuppressed(match.isSuppressed()
            ? SuppressedFlagEnum.SUPPRESSED.getCode() : SuppressedFlagEnum.NORMAL.getCode());

        ticket.setLevel(StringUtils.isNotBlank(rule.getLevel())
            ? rule.getLevel() : AlarmLevelEnum.NORMAL.getCode());
        ticket.setStatus(AlarmTicketStatusEnum.PENDING_REVIEW.getCode());
        return ticket;
    }

    /**
     * 图片地址归一化
     * <p>
     * 系统里同时存在两种图片形态：Base64 明文，和「对象存储 key / URL」。
     * 只给 Base64 补 dataURL 头，否则 key 会被拼成 {@code data:image/jpeg;base64,frame/2026/xxx.jpg}，
     * 前端拿到既不是合法 dataURL、也不是可访问地址，图直接白块。
     *
     * @param image 图片地址或 Base64 明文
     * @return 归一化后的地址
     */
    private String normalizeImageUrl(String image) {
        if (StringUtils.isBlank(image)) {
            return image;
        }
        for (String prefix : IMAGE_URL_PREFIXES) {
            if (image.startsWith(prefix)) {
                return image;
            }
        }
        String lower = image.toLowerCase();
        for (String suffix : IMAGE_FILE_SUFFIXES) {
            if (lower.endsWith(suffix)) {
                return image;
            }
        }
        return DATA_URL_PREFIX + image;
    }

    /**
     * 解析算法目录记录：优先按 algoId 直查；老调用方只带名称时按启用版本现查兜底
     * <p>
     * 兜底查不到（算法被删或未启用）时返回 null：匹配按「无算法ID」留痕处理，不中止收尾流程。
     *
     * @param bo 算法结果
     * @return 算法目录记录，取不到返回 null
     */
    private AiConfig resolveAlgoConfig(AlarmResultBo bo) {
        if (bo.getAlgoId() != null) {
            return aiConfigDao.getById(bo.getAlgoId());
        }
        PlusLambdaQuery<AiConfig> lqw = PlusLambdaQuery.of();
        lqw.eq(AiConfig::getConfigName, bo.getAlgo());
        lqw.eq(AiConfig::getStatus, AlgoStatusEnum.ENABLED.getCode());
        List<AiConfig> list = aiConfigDao.list(lqw);
        return CollUtil.isEmpty(list) ? null : list.get(0);
    }

    /**
     * 定位设备与分组
     * <p>
     * 算法结果里已带设备信息，优先用它；缺失时回退按通道ID查设备（抽帧策略里 channelId 就是设备ID）。
     * 设备不属于任何分组时不报错，告警照常产生，只在确认派发时拦。
     *
     * @param bo 算法结果
     * @return 设备与分组定位结果
     */
    private DeviceLocation resolveLocation(AlarmResultBo bo) {
        DeviceLocation location = new DeviceLocation();
        location.deviceId = bo.getDeviceId();
        location.groupId = bo.getGroupId();

        Long deviceId = location.deviceId == null ? bo.getChannelId() : location.deviceId;
        if (deviceId != null) {
            DeviceInfo device = deviceInfoDao.getById(deviceId);
            if (device != null) {
                location.deviceId = device.getId();
                if (location.groupId == null) {
                    location.groupId = device.getGroupId();
                }
            }
        }

        if (location.groupId != null) {
            DeviceGroup group = deviceGroupDao.getById(location.groupId);
            if (group != null) {
                location.groupName = group.getGroupName();
            }
        }
        return location;
    }

    /**
     * 取告警对应设备的分组，作为派单依据
     * <p>
     * 优先用告警上快照的分组；没有快照时用通道ID反查设备补出分组。
     * 两种方式都拿不到分组时直接报错：派单对象由分组负责人决定，没有分组就不知道该派给谁，
     * 让用户先去配好分组，比生成一张无人负责的工单更可控。
     *
     * @param ticket 告警
     * @return 设备分组，必然非空
     */
    private DeviceGroup resolveOwnerGroup(AlarmTicket ticket) {
        Long groupId = ticket.getGroupId();
        if (groupId == null) {
            // 告警上没快照分组时，用通道ID反查设备补出分组
            AlarmResultBo bo = new AlarmResultBo();
            bo.setChannelId(ticket.getChannelId());
            groupId = resolveLocation(bo).groupId;
        }
        if (groupId == null) {
            throw ServiceException.of("该告警的设备未归属任何设备分组，无法确定派发对象，"
                + "请先到「设备管理 > 设备分组」给设备配置分组与负责人");
        }
        DeviceGroup group = deviceGroupDao.getById(groupId);
        if (group == null) {
            throw ServiceException.of("该告警的设备分组已不存在，无法确定派发对象，请重新配置后再确认");
        }
        return group;
    }

    /**
     * 静默版的分组定位：定位不到时返回 null，不抛异常
     * <p>
     * 只给「带默认值」这类只读场景用。真正的派发仍走 resolveOwnerGroup，
     * 那里定位不到必须报错拦下来，避免生成无人负责的工单。
     *
     * @param ticket 告警
     * @return 设备分组，定位不到返回 null
     */
    private DeviceGroup resolveOwnerGroupQuietly(AlarmTicket ticket) {
        Long groupId = ticket.getGroupId();
        if (groupId == null) {
            AlarmResultBo bo = new AlarmResultBo();
            bo.setChannelId(ticket.getChannelId());
            groupId = resolveLocation(bo).groupId;
        }
        return groupId == null ? null : deviceGroupDao.getById(groupId);
    }

    /**
     * 从负责人ID串里取第一位「存在且启用」的用户
     * <p>
     * 与 resolveOwnerUser 的差别只有「取不到时返回 null 而不是抛异常」，
     * 判定口径完全一致（沿用 sys_enable_status 字典的启用判断）。
     *
     * @param ownerIds 负责人ID列表
     * @param group    设备分组，仅用于打日志
     * @return 第一个可用负责人，全部不可用返回 null
     */
    private SysUser firstAvailableOwner(List<Long> ownerIds, DeviceGroup group) {
        for (Long ownerId : ownerIds) {
            SysUser user = sysUserDao.getById(ownerId);
            if (user == null) {
                continue;
            }
            if (!DictEnableStatus.isEnabled(user.getStatus())) {
                log.warn("分组负责人账号已停用，带默认处置人时跳过：groupId={} userId={}", group.getId(), ownerId);
                continue;
            }
            return user;
        }
        return null;
    }

    /**
     * 取分组负责人，作为工单处置人
     * <p>
     * 逐个校验负责人账号是否存在且启用：派给一个已停用的账号等于没派。
     *
     * @param group 设备分组
     * @return 可用的负责人，必然非空
     */
    private SysUser resolveOwnerUser(DeviceGroup group) {
        List<Long> ownerIds = parseOwnerIds(group.getOwnerUserIds());
        if (ownerIds.isEmpty()) {
            throw ServiceException.of("设备分组[" + group.getGroupName()
                + "]未配置负责人，无法派发工单，请先到「设备管理 > 设备分组」配置负责人");
        }
        for (Long ownerId : ownerIds) {
            SysUser user = sysUserDao.getById(ownerId);
            if (user == null) {
                continue;
            }
            // 用户状态沿用框架 sys_enable_status 字典：1启用 0停用
            if (!DictEnableStatus.isEnabled(user.getStatus())) {
                log.warn("分组负责人账号已停用：groupId={} userId={}", group.getId(), ownerId);
                continue;
            }
            return user;
        }
        throw ServiceException.of("设备分组[" + group.getGroupName()
            + "]的负责人账号不存在或已停用，无法派发工单，请重新配置负责人");
    }

    /**
     * 校验并加载前端明确指定的用户（处置人 / 审核人）
     * <p>
     * 与分组负责人不同，这里指定的用户是操作者主动选的，一旦不存在或已停用必须直接报错，
     * 不能悄悄跳过——否则会出现「派给了不存在的账号」这种事后无法追溯的脏数据。
     *
     * @param userId 用户ID
     * @param roleLabel 角色标签，仅用于拼装提示语
     * @return 可用的用户，必然非空且已启用
     */
    private SysUser resolveSpecifiedUser(Long userId, String roleLabel) {
        SysUser user = sysUserDao.getById(userId);
        if (user == null) {
            throw ServiceException.of("指定的" + roleLabel + "不存在或已被删除，请重新选择");
        }
        if (!DictEnableStatus.isEnabled(user.getStatus())) {
            throw ServiceException.of("指定的" + roleLabel + "账号已停用，请重新选择");
        }
        return user;
    }

    /**
     * 取用户展示名：优先昵称，没有昵称时回落到登录账号
     *
     * @param user 用户
     * @return 展示名
     */
    private String displayName(SysUser user) {
        return StringUtils.isNotBlank(user.getNickName()) ? user.getNickName() : user.getUserName();
    }

    /**
     * 解析分组负责人用户ID串（逗号分隔），忽略空值与非法值
     *
     * @param ownerUserIds 负责人ID串
     * @return 用户ID列表
     */
    private List<Long> parseOwnerIds(String ownerUserIds) {
        List<Long> ids = new ArrayList<>();
        if (StringUtils.isBlank(ownerUserIds)) {
            return ids;
        }
        for (String part : ownerUserIds.split(",")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            try {
                ids.add(Long.valueOf(trimmed));
            } catch (NumberFormatException e) {
                log.warn("分组负责人ID非法，已忽略：{}", trimmed, e);
            }
        }
        return ids;
    }

    /**
     * 判断分组是否配置了可用负责人（列表中接口实时算标记用）
     *
     * @param groupId 分组ID
     * @return 配置了可用负责人返回 true
     */
    private boolean hasGroupOwner(Long groupId) {
        if (groupId == null) {
            return false;
        }
        DeviceGroup group = deviceGroupDao.getById(groupId);
        return group != null && !parseOwnerIds(group.getOwnerUserIds()).isEmpty();
    }

    /**
     * 查询去重窗口内同通道的活跃告警
     * <p>
     * 抑制记录不参与去重：它不是告警，只是计数用。
     *
     * @param channelId    通道ID
     * @param dedupMinutes 去重窗口（分钟）
     * @return 活跃告警（无则返回 null）
     */
    private AlarmTicket findActiveTicket(Long channelId, int dedupMinutes) {
        Date windowBegin = new Date(DateUtils.getNowDate().getTime() - dedupMinutes * 60L * 1000L);
        PlusLambdaQuery<AlarmTicket> wrapper = PlusLambdaQuery.of();
        wrapper.eq(AlarmTicket::getChannelId, channelId);
        wrapper.in(AlarmTicket::getStatus, ACTIVE_STATUSES);
        wrapper.ge(AlarmTicket::getAlarmTime, windowBegin);
        wrapper.orderByDesc(AlarmTicket::getId);
        wrapper.last("limit 1");
        List<AlarmTicket> tickets = alarmTicketDao.list(wrapper);
        return CollUtil.isEmpty(tickets) ? null : tickets.get(0);
    }

    /**
     * 解析生效的去重窗口：取匹配规则配置的值，未配置时不做去重
     * <p>
     * 规则没配去重窗口按「不做去重」处理，而不是套一个系统默认值：
     * 默认值会把用户明确不想要的合并行为强加上去，现场连着起的几把火会被并成一条。
     *
     * @param rule 命中的规则
     * @return 去重窗口（分钟），0 表示不合并
     */
    private int resolveDedupWindowMinutes(AlarmRule rule) {
        if (rule == null || rule.getDedupWindowMinutes() == null || rule.getDedupWindowMinutes() < 0) {
            return 0;
        }
        return rule.getDedupWindowMinutes();
    }

    /**
     * 生成告警编号：ALM + yyyyMMdd + 3位序号（全局唯一）
     * <p>
     * Redis 原子自增保证并发唯一；序号与库内已有编号冲突时继续自增重试，
     * 重试上限用完仍冲突说明序列被外部写坏，直接报错让人介入，不返回一个重复编号。
     *
     * @return 告警编号
     */
    private String generateTicketNo() {
        String datePart = DateUtils.parseDateToStr(DateTimeFormat.DATE, DateUtils.getNowDate()).replace("-", "");
        String prefix = TICKET_NO_PREFIX + datePart;
        String redisKey = "workorder:alarm:no:seq:" + datePart;
        for (int retry = 0; retry < 100; retry++) {
            long seq = RedisUtils.incrAtomicValue(redisKey);
            String ticketNo = prefix + String.format("%03d", seq);
            // 编号唯一校验，冲突则重试递增
            PlusLambdaQuery<AlarmTicket> existsWrapper = PlusLambdaQuery.of();
            existsWrapper.eq(AlarmTicket::getTicketNo, ticketNo);
            if (!alarmTicketDao.exists(existsWrapper)) {
                return ticketNo;
            }
        }
        throw ServiceException.of("告警编号生成失败，请重试");
    }

    /**
     * 根据ID获取告警（不存在则抛业务异常），用于状态流转前的加载
     * <p>
     * 状态流转前必须重新加载实体：前端传的是快照，期间可能已被别人复核过，
     * 用快照更新会把别人的操作覆盖掉。
     *
     * @param id 告警主键
     * @return 告警实体，必然非空
     */
    private AlarmTicket getTicketForUpdate(Long id) {
        if (id == null) {
            throw ServiceException.of("告警ID不能为空");
        }
        AlarmTicket ticket = alarmTicketDao.getById(id);
        if (ticket == null) {
            throw ServiceException.of("告警不存在");
        }
        return ticket;
    }

    /**
     * 按条件统计数量
     *
     * @param consumer 查询条件拼装
     * @return 记录数
     */
    private Long countBy(java.util.function.Consumer<PlusLambdaQuery<AlarmTicket>> consumer) {
        PlusLambdaQuery<AlarmTicket> wrapper = PlusLambdaQuery.of();
        consumer.accept(wrapper);
        return alarmTicketDao.count(wrapper);
    }

    /**
     * 获取今日零点时间
     * <p>
     * 「今日」按东八区自然日算，与页面上展示的日期保持一致。
     *
     * @param now 当前时间
     * @return 今日零点
     */
    private Date todayBegin(Date now) {
        String today = DateUtils.parseDateToStr(DateTimeFormat.DATE, now);
        return DateUtils.parseDate(today);
    }

    /**
     * 设备与分组定位结果，仅在本类内部传递
     */
    private static class DeviceLocation {

        /**
         * 设备ID
         */
        private Long deviceId;

        /**
         * 分组ID，为空表示设备未归属分组
         */
        private Long groupId;

        /**
         * 分组名称快照
         */
        private String groupName;
    }
}
