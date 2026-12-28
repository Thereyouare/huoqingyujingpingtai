package plus.ruoyi.business.workorder.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import plus.ruoyi.business.workorder.domain.bo.AlarmResultBo;
import plus.ruoyi.business.workorder.domain.bo.AlarmTicketBo;
import plus.ruoyi.business.workorder.domain.bo.TicketAuditBo;
import plus.ruoyi.business.workorder.domain.vo.AlarmConfirmDefaultVo;
import plus.ruoyi.business.workorder.domain.vo.AlarmReceiveResultVo;
import plus.ruoyi.business.workorder.domain.vo.AlarmTicketVo;
import plus.ruoyi.business.workorder.domain.vo.TicketStatisticsVo;
import plus.ruoyi.business.workorder.service.IAlarmTicketService;
import plus.ruoyi.common.core.constant.I18nKeys;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.common.excel.utils.ExcelUtil;
import plus.ruoyi.common.idempotent.annotation.RepeatSubmit;
import plus.ruoyi.common.log.annotation.Log;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.redis.utils.RedisUtils;

import java.util.Map;

/**
 * 告警记录管理（实时告警 / 人工复核 / 确认即派单 / 统计 / 告警接收）
 * 工单处置流程见 {@link WorkOrderController}
 *
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/workorder/alarmTicket")
public class AlarmTicketController {

    private final IAlarmTicketService alarmTicketService;

    /**
     * 分页查询告警列表（实时告警：按 status 筛选待复核/误报/已派单/已闭环）
     */
    @SaCheckPermission("workorder:alarmTicket:query")
    @GetMapping("/pageAlarmTickets")
    public R<PageResult<AlarmTicketVo>> pageAlarmTickets(AlarmTicketBo bo, PageQuery pageQuery) {
        return R.ok(alarmTicketService.page(bo, pageQuery));
    }

    /**
     * 获取告警详细信息
     *
     * @param id 主键
     */
    @SaCheckPermission("workorder:alarmTicket:query")
    @GetMapping("/getAlarmTicket/{id}")
    public R<AlarmTicketVo> getAlarmTicket(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.ok(alarmTicketService.get(id));
    }

    /**
     * 取「确认火情」弹窗的默认处置人（1207 告警管理 R2）
     * <p>
     * 只读接口：按告警所在设备分组返回第一位「存在且启用」的负责人，
     * 分组缺失 / 未配负责人 / 负责人全部不可用时返回带提示语的空默认值，不报错。
     * 权限沿用查询权限：能看告警的人就能看到默认处置人，真正的派发仍要 audit 权限。
     *
     * @param ticketId 告警ID
     */
    @SaCheckPermission("workorder:alarmTicket:query")
    @GetMapping("/getConfirmDefault/{ticketId}")
    public R<AlarmConfirmDefaultVo> getConfirmDefault(
        @NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long ticketId) {
        return R.ok(alarmTicketService.getConfirmDefault(ticketId));
    }

    /**
     * 接收AI告警结果并生成告警记录（供 AI 识别服务调用，不做权限校验）
     * <p>
     * 内部完成「算法 + 识别结果」规则匹配、连续命中判定、去重，生成告警状态为"待复核"，
     * 不直接派单。连续命中未达阈值的中间命中落抑制记录，接口不返回任何抑制信息。
     *
     * @param bo AI告警结果（必须带 algo 与 alarmType）
     * @return 告警生成结果（重复告警返回主告警信息；无规则或抑制时为空对象）
     */
    @PostMapping("/receiveAlarmResult")
    public R<AlarmReceiveResultVo> receiveAlarmResult(@Validated @RequestBody AlarmResultBo bo) {
        return R.ok(alarmTicketService.receiveAlarm(bo));
    }

    /**
     * 确认告警并直接派发工单
     * <p>
     * 确认意见必填（不少于 5 个字）；派发对象由告警所在设备分组的负责人决定，
     * 设备未分组或分组未配置负责人时直接拦截，不生成工单。
     *
     * @param bo 复核操作（ticketId、auditOpinion）
     * @return data 为生成的工单ID，前端可据此跳转工单详情
     */
    @SaCheckPermission("workorder:alarmTicket:audit")
    @Log(title = "告警-确认并派发", operType = DictOperType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/confirmAlarmTicket")
    public R<Long> confirmAlarmTicket(@Validated @RequestBody TicketAuditBo bo) {
        return R.ok(alarmTicketService.confirmFire(bo));
    }

    /**
     * 标记误报（误报原因必填，不派单，告警直接进入归档）
     *
     * @param bo 复核操作
     */
    @SaCheckPermission("workorder:alarmTicket:audit")
    @Log(title = "告警-标记误报", operType = DictOperType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/markFalseAlarmTicket")
    public R<Void> markFalseAlarmTicket(@Validated @RequestBody TicketAuditBo bo) {
        return R.status(alarmTicketService.markFalse(bo));
    }

    /**
     * 批量标记误报（对多条待复核告警批量标记误报，非待复核状态跳过）
     *
     * @param bo 批量操作（ticketIds 与误报原因必填）
     * @return data 为实际标记误报的条数
     */
    @SaCheckPermission("workorder:alarmTicket:audit")
    @Log(title = "告警-批量标记误报", operType = DictOperType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/batchMarkFalseAlarmTicket")
    public R<Integer> batchMarkFalseAlarmTicket(@Validated @RequestBody TicketAuditBo bo) {
        return R.ok(alarmTicketService.batchMarkFalse(bo));
    }

    /**
     * 认领公共池告警（复核超时转公共池后，任何在岗值班人员可认领并复核）
     *
     * @param ticketId 告警主键
     */
    @SaCheckPermission("workorder:alarmTicket:audit")
    @Log(title = "告警-认领公共池", operType = DictOperType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/claimPoolAlarmTicket/{ticketId}")
    public R<Void> claimPoolAlarmTicket(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long ticketId) {
        return R.status(alarmTicketService.claimFromPool(ticketId) > 0);
    }

    /**
     * 获取告警/工单统计（供大屏 / 管理端展示）
     */
    @SaCheckPermission("workorder:alarmTicket:query")
    @GetMapping("/getTicketStatistics")
    public R<TicketStatisticsVo> getTicketStatistics() {
        return R.ok(alarmTicketService.getStatistics());
    }

    /**
     * 导出告警列表
     */
    @SaCheckPermission("workorder:alarmTicket:export")
    @Log(title = "告警记录", operType = DictOperType.EXPORT)
    @PostMapping("/exportAlarmTickets")
    public void exportAlarmTickets(AlarmTicketBo bo, PageQuery pageQuery, HttpServletResponse response) {
        PageResult<AlarmTicketVo> pageResult = alarmTicketService.page(bo, pageQuery);
        ExcelUtil.exportExcel(pageResult.getRecords(), "告警记录", AlarmTicketVo.class, response);
    }

    /**
     * 大屏轮询：获取最新告警（从 Redis 缓存读取，30秒过期）
     * <p>
     * 供大屏页面定时轮询调用，无需额外权限（登录即可访问）。
     * 返回最近一次 AI 识别到的告警信息；缓存过期后返回 null。
     *
     * @return 最新告警信息，无告警时 data 为 null
     */
    @GetMapping("/latestAlarm")
    public R<Map<String, Object>> latestAlarm() {
        Map<String, Object> alarm = RedisUtils.getCacheObject("fire:screen:latestAlarm");
        return R.ok(alarm);
    }
}
