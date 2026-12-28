package plus.ruoyi.business.mq.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import plus.ruoyi.business.mq.domain.bo.MqMessageActionBo;
import plus.ruoyi.business.mq.domain.bo.MqMessageBo;
import plus.ruoyi.business.mq.domain.vo.MqActionLogVo;
import plus.ruoyi.business.mq.domain.vo.MqMessageDetailVo;
import plus.ruoyi.business.mq.domain.vo.MqMessageVo;
import plus.ruoyi.business.mq.service.IMqActionLogService;
import plus.ruoyi.business.mq.service.IMqMessageService;
import plus.ruoyi.common.core.constant.I18nKeys;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.excel.utils.ExcelUtil;
import plus.ruoyi.common.log.annotation.Log;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

/**
 * 消息明细与处置控制器。
 * <p>
 * 处置只有「单条重投」「取消」两个动作，且都不立即投递：
 * 页面点完之后状态变了，但真正投递发生在下一轮调度，这一点在接口注释里也要写清，
 * 否则前端会以为点了就一定到队列。
 *
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/mq/message")
public class MqMessageController {

    private final IMqMessageService mqMessageService;
    private final IMqActionLogService mqActionLogService;

    /**
     * 分页查询消息明细（必须带生产时间范围，跨度不超过 7 天）。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 分页数据（不含完整报文）
     */
    @SaCheckPermission("mq:message:query")
    @GetMapping("/pageMqMessages")
    public R<PageResult<MqMessageVo>> pageMqMessages(MqMessageBo bo, PageQuery pageQuery) {
        return R.ok(mqMessageService.page(bo, pageQuery));
    }

    /**
     * 消息详情：完整报文 + 处置留痕。
     *
     * @param id 消息ID
     * @return 详情
     */
    @SaCheckPermission("mq:message:query")
    @GetMapping("/getMqMessage/{id}")
    public R<MqMessageDetailVo> getMqMessage(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.ok(mqMessageService.getDetail(id));
    }

    /**
     * 单条重投：仅「最终失败」可用，改回待消费后等下一轮调度投递。
     *
     * @param bo 消息ID + 处置原因
     * @return 操作结果
     */
    @SaCheckPermission("mq:message:replay")
    @Log(title = "消息单条重投", operType = DictOperType.OTHER)
    @PostMapping("/replayMqMessage")
    public R<Void> replayMqMessage(@Validated @RequestBody MqMessageActionBo bo) {
        return mqMessageService.replay(bo.getMsgId(), bo.getReason()) > 0 ? R.ok() : R.fail();
    }

    /**
     * 分页查询处置留痕。
     *
     * @param msgId     消息ID，为空时查不出结果（留痕没有全表浏览的业务场景）
     * @param pageQuery 分页参数
     * @return 留痕分页数据
     */
    @SaCheckPermission("mq:message:query")
    @GetMapping("/pageMqActionLogs")
    public R<PageResult<MqActionLogVo>> pageMqActionLogs(@RequestParam(required = false) Long msgId,
        PageQuery pageQuery) {
        return R.ok(mqActionLogService.page(msgId, pageQuery));
    }

    /**
     * 导出消息明细（与列表同口径，不含完整报文）。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数（导出按条件全量，不接受分页）
     * @param response  响应
     */
    @SaCheckPermission("mq:message:export")
    @Log(title = "消息明细", operType = DictOperType.EXPORT)
    @PostMapping("/exportMqMessages")
    public void exportMqMessages(MqMessageBo bo, PageQuery pageQuery, HttpServletResponse response) {
        ExcelUtil.exportExcel(mqMessageService.listForExport(bo), "消息明细", MqMessageVo.class, response);
    }
}
