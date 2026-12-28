package plus.ruoyi.business.duty.controller;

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
import org.springframework.web.bind.annotation.RestController;
import plus.ruoyi.business.duty.domain.bo.DutyHandoverBo;
import plus.ruoyi.business.duty.domain.bo.DutyRecordBo;
import plus.ruoyi.business.duty.domain.vo.DutyRecordVo;
import plus.ruoyi.business.duty.service.IDutyRecordService;
import plus.ruoyi.common.core.constant.I18nKeys;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.common.excel.utils.ExcelUtil;
import plus.ruoyi.common.idempotent.annotation.RepeatSubmit;
import plus.ruoyi.common.log.annotation.Log;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.List;

/**
 * 值班记录管理
 *
 * @author panchuang
 * @date 2026-09-14
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/duty/dutyRecord")
public class DutyRecordController {

    private final IDutyRecordService dutyRecordService;

    /**
     * 分页查询值班记录（按日期倒序，含复核统计与交接次数）
     */
    @SaCheckPermission("duty:dutyRecord:query")
    @GetMapping("/pageDutyRecords")
    public R<PageResult<DutyRecordVo>> pageDutyRecords(DutyRecordBo bo, PageQuery pageQuery) {
        return R.ok(dutyRecordService.page(bo, pageQuery));
    }

    /**
     * 获取值班记录详情（含交接班记录列表）
     *
     * @param scheduleId 排班id
     */
    @SaCheckPermission("duty:dutyRecord:query")
    @GetMapping("/getDutyRecord/{scheduleId}")
    public R<DutyRecordVo> getDutyRecord(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long scheduleId) {
        return R.ok(dutyRecordService.get(scheduleId));
    }

    /**
     * 导出值班记录（按查询条件导出，不分页）
     */
    @SaCheckPermission("duty:dutyRecord:export")
    @Log(title = "值班记录", operType = DictOperType.EXPORT)
    @PostMapping("/exportDutyRecords")
    public void exportDutyRecords(DutyRecordBo bo, HttpServletResponse response) {
        List<DutyRecordVo> list = dutyRecordService.listForExport(bo);
        ExcelUtil.exportExcel(list, "值班记录", DutyRecordVo.class, response);
    }

    /**
     * 登记交接班
     *
     * @param bo 交接班数据
     */
    @SaCheckPermission("duty:dutyRecord:handover")
    @Log(title = "值班记录-交接班登记", operType = DictOperType.INSERT)
    @RepeatSubmit()
    @PostMapping("/addDutyHandover")
    public R<Long> addDutyHandover(@Validated @RequestBody DutyHandoverBo bo) {
        return R.ok(dutyRecordService.addHandover(bo));
    }
}
