package plus.ruoyi.business.notify.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import plus.ruoyi.business.notify.domain.bo.NotifyRecordBo;
import plus.ruoyi.business.notify.domain.vo.NotifyRecordVo;
import plus.ruoyi.business.notify.service.INotifyRecordService;
import plus.ruoyi.common.core.constant.I18nKeys;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.excel.utils.ExcelUtil;
import plus.ruoyi.common.log.annotation.Log;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

/**
 * 通知发送记录管理
 *
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/notify/notifyRecord")
public class NotifyRecordController {

    private final INotifyRecordService notifyRecordService;

    /**
     * 分页查询发送记录。
     *
     * @param bo        查询条件，字段均可为空
     * @param pageQuery 分页和排序参数
     * @return 记录分页数据
     */
    @SaCheckPermission("notify:record:query")
    @GetMapping("/pageNotifyRecords")
    public R<PageResult<NotifyRecordVo>> pageNotifyRecords(NotifyRecordBo bo, PageQuery pageQuery) {
        return R.ok(notifyRecordService.page(bo, pageQuery));
    }

    /**
     * 获取发送记录详细信息。
     *
     * @param id 记录主键，不能为空
     * @return 记录详情
     */
    @SaCheckPermission("notify:record:query")
    @GetMapping("/getNotifyRecord/{id}")
    public R<NotifyRecordVo> getNotifyRecord(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.ok(notifyRecordService.get(id));
    }

    /**
     * 手动重发通知（绕过去重窗口，更新原记录）。
     *
     * @param id 记录主键，不能为空
     * @return 重发结果说明
     */
    @SaCheckPermission("notify:record:resend")
    @Log(title = "通知手动重发", operType = DictOperType.OTHER)
    @PostMapping("/resendNotifyRecord/{id}")
    public R<String> resendNotifyRecord(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.ok("重发完成", notifyRecordService.resend(id));
    }

    /**
     * 导出通知记录。
     * <p>
     * 只导火情告警事件，服务端强制 {@code eventType=ALARM}。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数（导出全部由前端传最大页长）
     * @param response  响应
     */
    @SaCheckPermission("notify:record:export")
    @Log(title = "通知记录", operType = DictOperType.EXPORT)
    @PostMapping("/exportNotifyRecords")
    public void exportNotifyRecords(NotifyRecordBo bo, PageQuery pageQuery, HttpServletResponse response) {
        ExcelUtil.exportExcel(notifyRecordService.listForExport(bo), "通知记录", NotifyRecordVo.class, response);
    }
}
