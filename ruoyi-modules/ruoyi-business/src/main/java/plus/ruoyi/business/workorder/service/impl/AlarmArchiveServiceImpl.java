package plus.ruoyi.business.workorder.service.impl;

import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.workorder.dao.IAlarmArchiveDao;
import plus.ruoyi.business.workorder.domain.AlarmArchive;
import plus.ruoyi.business.workorder.domain.AlarmTicket;
import plus.ruoyi.business.workorder.domain.WorkOrder;
import plus.ruoyi.business.workorder.domain.bo.AlarmArchiveBo;
import plus.ruoyi.business.workorder.domain.vo.AlarmArchiveVo;
import plus.ruoyi.business.workorder.enums.AlarmArchiveTypeEnum;
import plus.ruoyi.business.workorder.enums.AlarmTicketStatusEnum;
import plus.ruoyi.business.workorder.service.IAlarmArchiveService;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.DateUtils;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.ArrayList;
import java.util.List;

/**
 * 告警归档服务实现
 * <p>
 * 归档表是告警的「终局快照库」：只有走完复核结论的告警才会进来，一条告警最多一条归档，
 * 归档之后告警本身被删除也不影响归档内容。
 * <p>
 * 归档是「搬快照」而不是「改状态」：告警当时长什么样就存什么样，后续规则、分组、设备改名都不影响历史。
 * 归档幂等靠两层保证：这里的 {@link IAlarmArchiveDao#existsByTicketId(Long)} 预检查，
 * 以及数据库 uk_ticket_id 唯一索引兜底。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlarmArchiveServiceImpl implements IAlarmArchiveService {

    private final IAlarmArchiveDao alarmArchiveDao;

    /**
     * 分页查询归档记录
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    @Override
    public PageResult<AlarmArchiveVo> page(AlarmArchiveBo bo, PageQuery pageQuery) {
        PageResult<AlarmArchive> source = alarmArchiveDao.page(alarmArchiveDao.buildQueryWrapper(bo), pageQuery);
        return source.map(this::convert);
    }

    /**
     * 查询归档详情
     *
     * @param id 归档记录ID
     * @return 归档详情
     */
    @Override
    public AlarmArchiveVo get(Long id) {
        AlarmArchive archive = alarmArchiveDao.getById(id);
        if (archive == null) {
            throw ServiceException.of("归档记录不存在");
        }
        return convert(archive);
    }

    /**
     * 归档一张「已闭环」的告警
     * <p>
     * 只有状态为已闭环才归档，其他状态一律跳过并记 warn：归档是终局动作，
     * 状态判断放在服务层而不是信任调用方，避免复核流程之外的入口把中间态告警提前搬走。
     * 已存在同告警的归档记录时直接跳过，两条归档路径（闭环/误报）都不会产生重复行。
     *
     * @param ticket 告警（状态必须为已闭环）
     * @param order  触发归档的工单，用于把工单号一并存进归档；为空说明工单信息没取到
     */
    @Override
    public void archiveClosed(AlarmTicket ticket, WorkOrder order) {
        if (ticket == null || ticket.getId() == null) {
            return;
        }
        if (!AlarmTicketStatusEnum.CLOSED.getCode().equals(ticket.getStatus())) {
            log.warn("告警[{}]状态为[{}]，不是已闭环，跳过归档", ticket.getTicketNo(), ticket.getStatus());
            return;
        }
        if (alarmArchiveDao.existsByTicketId(ticket.getId())) {
            log.info("告警[{}]已归档，跳过重复归档", ticket.getTicketNo());
            return;
        }
        AlarmArchive archive = buildBase(ticket, AlarmArchiveTypeEnum.CLOSED);
        if (order != null) {
            archive.setWorkOrderId(order.getId());
            archive.setWorkOrderNo(order.getOrderNo());
        }
        save(archive);
    }

    /**
     * 归档一张「误报」的告警
     * <p>
     * 误报不经过工单，所以归档里没有工单号；其余字段与闭环归档完全一致，
     * 归档类型用 FALSE_ALARM 区分，归档页据此分「已闭环」和「误报」两类展示。
     *
     * @param ticket 告警（状态必须为误报）
     */
    @Override
    public void archiveFalse(AlarmTicket ticket) {
        if (ticket == null || ticket.getId() == null) {
            return;
        }
        if (!AlarmTicketStatusEnum.FALSE_ALARM.getCode().equals(ticket.getStatus())) {
            log.warn("告警[{}]状态为[{}]，不是误报，跳过归档", ticket.getTicketNo(), ticket.getStatus());
            return;
        }
        if (alarmArchiveDao.existsByTicketId(ticket.getId())) {
            log.info("告警[{}]已归档，跳过重复归档", ticket.getTicketNo());
            return;
        }
        save(buildBase(ticket, AlarmArchiveTypeEnum.FALSE_ALARM));
    }

    /**
     * 判断某张告警是否已归档
     *
     * @param ticketId 告警ID
     * @return 已归档返回 true
     */
    @Override
    public boolean isArchived(Long ticketId) {
        return alarmArchiveDao.existsByTicketId(ticketId);
    }

    /**
     * 导出归档记录（不分页）
     * <p>
     * 导出走独立查询而不是翻页循环：归档页的筛选条件必须与导出完全一致，
     * 否则用户导出的行数和页面显示的行数对不上。
     *
     * @param bo 查询条件
     * @return 全部匹配记录
     */
    @Override
    public List<AlarmArchiveVo> listForExport(AlarmArchiveBo bo) {
        List<AlarmArchive> list = alarmArchiveDao.list(alarmArchiveDao.buildQueryWrapper(bo));
        List<AlarmArchiveVo> result = new ArrayList<>();
        if (CollUtil.isEmpty(list)) {
            return result;
        }
        for (AlarmArchive archive : list) {
            result.add(convert(archive));
        }
        return result;
    }

    /**
     * 用告警快照构建归档记录
     * <p>
     * 逐字段复制而不用对象映射工具：归档表的列名与告警表并不一一对应
     * （如 alarmTypeName 取的是告警的 algoResultName），映射工具的字段名猜测在这里会静默丢字段。
     * 归档时间取服务端当前时间，与告警自身的时间一起构成「何时判、何时候归档」。
     *
     * @param ticket      告警
     * @param archiveType 归档类型
     * @return 归档实体
     */
    private AlarmArchive buildBase(AlarmTicket ticket, AlarmArchiveTypeEnum archiveType) {
        AlarmArchive archive = new AlarmArchive();
        archive.setTicketId(ticket.getId());
        archive.setTicketNo(ticket.getTicketNo());
        archive.setChannelId(ticket.getChannelId());
        archive.setChannelCode(ticket.getChannelCode());
        archive.setChannelName(ticket.getChannelName());
        archive.setGroupId(ticket.getGroupId());
        archive.setGroupName(ticket.getGroupName());
        archive.setRegionName(ticket.getRegionName());
        archive.setAlarmTime(ticket.getAlarmTime());
        archive.setAlgo(ticket.getAlgo());
        archive.setAlarmType(ticket.getAlarmType());
        archive.setAlarmTypeName(ticket.getAlgoResultName());
        archive.setLevel(ticket.getLevel());
        archive.setAiConfidence(ticket.getAiConfidence());
        archive.setImageUrl(ticket.getImageUrl());
        archive.setFrameNo(ticket.getFrameNo());
        archive.setFrameTime(ticket.getFrameTime());
        archive.setFramePath(ticket.getFramePath());
        archive.setBbox(ticket.getBbox());
        archive.setMatchRuleId(ticket.getMatchRuleId());
        archive.setMatchRuleName(ticket.getMatchRuleName());
        archive.setArchiveType(archiveType.getCode());
        archive.setArchiveTime(DateUtils.getNowDate());
        archive.setAuditUserId(ticket.getAuditUserId());
        archive.setAuditUserName(ticket.getAuditUserName());
        archive.setAuditOpinion(ticket.getAuditOpinion());
        archive.setFalseReason(ticket.getFalseReason());
        archive.setWorkOrderId(ticket.getWorkOrderId());
        return archive;
    }

    /**
     * 落库归档记录
     *
     * @param archive 归档实体
     */
    private void save(AlarmArchive archive) {
        alarmArchiveDao.insert(archive);
        log.info("告警[{}]已归档，归档类型[{}]", archive.getTicketNo(), archive.getArchiveType());
    }

    /**
     * 实体转视图对象
     *
     * @param archive 归档实体
     * @return 视图对象
     */
    private AlarmArchiveVo convert(AlarmArchive archive) {
        AlarmArchiveVo vo = new AlarmArchiveVo();
        vo.setId(archive.getId());
        vo.setTicketId(archive.getTicketId());
        vo.setTicketNo(archive.getTicketNo());
        vo.setChannelId(archive.getChannelId());
        vo.setChannelCode(archive.getChannelCode());
        vo.setChannelName(archive.getChannelName());
        vo.setGroupId(archive.getGroupId());
        vo.setGroupName(archive.getGroupName());
        vo.setRegionName(archive.getRegionName());
        vo.setAlarmTime(archive.getAlarmTime());
        vo.setAlgo(archive.getAlgo());
        vo.setAlarmType(archive.getAlarmType());
        vo.setAlarmTypeName(archive.getAlarmTypeName());
        vo.setLevel(archive.getLevel());
        vo.setAiConfidence(archive.getAiConfidence());
        vo.setImageUrl(archive.getImageUrl());
        vo.setFrameNo(archive.getFrameNo());
        vo.setFrameTime(archive.getFrameTime());
        vo.setFramePath(archive.getFramePath());
        vo.setBbox(archive.getBbox());
        vo.setMatchRuleId(archive.getMatchRuleId());
        vo.setMatchRuleName(archive.getMatchRuleName());
        vo.setArchiveType(archive.getArchiveType());
        vo.setArchiveTime(archive.getArchiveTime());
        vo.setAuditUserId(archive.getAuditUserId());
        vo.setAuditUserName(archive.getAuditUserName());
        vo.setAuditOpinion(archive.getAuditOpinion());
        vo.setFalseReason(archive.getFalseReason());
        vo.setWorkOrderId(archive.getWorkOrderId());
        vo.setWorkOrderNo(archive.getWorkOrderNo());
        return vo;
    }
}
