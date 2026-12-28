package plus.ruoyi.business.workorder.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import plus.ruoyi.business.workorder.domain.bo.AlarmArchiveBo;
import plus.ruoyi.business.workorder.domain.vo.AlarmArchiveVo;
import plus.ruoyi.business.workorder.service.IAlarmArchiveService;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.excel.utils.ExcelUtil;
import plus.ruoyi.common.log.annotation.Log;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

/**
 * 告警归档控制器（火情告警 > 告警归档）
 * <p>
 * 只读接口：归档由「工单关闭」和「告警标记误报」两个业务动作产生，
 * 不允许手工新增或删除归档记录。
 *
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/workorder/alarmArchive")
public class AlarmArchiveController {

    private final IAlarmArchiveService alarmArchiveService;

    /**
     * 分页查询归档记录
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    @SaCheckPermission("workorder:alarmArchive:query")
    @GetMapping("/pageArchivedAlarmTickets")
    public R<PageResult<AlarmArchiveVo>> pageArchivedAlarmTickets(AlarmArchiveBo bo, PageQuery pageQuery) {
        return R.ok(alarmArchiveService.page(bo, pageQuery));
    }

    /**
     * 查询归档详情
     *
     * @param id 归档记录ID
     * @return 归档详情
     */
    @SaCheckPermission("workorder:alarmArchive:query")
    @GetMapping("/getArchivedAlarm/{id}")
    public R<AlarmArchiveVo> getArchivedAlarm(@PathVariable Long id) {
        return R.ok(alarmArchiveService.get(id));
    }

    /**
     * 导出归档记录
     *
     * @param bo       查询条件
     * @param response 响应对象
     */
    @SaCheckPermission("workorder:alarmArchive:export")
    @Log(title = "告警归档", operType = DictOperType.EXPORT)
    @PostMapping("/exportArchivedAlarmTickets")
    public void exportArchivedAlarmTickets(AlarmArchiveBo bo, HttpServletResponse response) {
        ExcelUtil.exportExcel(alarmArchiveService.listForExport(bo), "告警归档", AlarmArchiveVo.class, response);
    }
}
