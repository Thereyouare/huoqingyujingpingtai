package plus.ruoyi.business.duty.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import plus.ruoyi.business.duty.domain.bo.DutyShiftBo;
import plus.ruoyi.business.duty.domain.vo.DutyShiftVo;
import plus.ruoyi.business.duty.service.IDutyShiftService;
import plus.ruoyi.common.core.constant.I18nKeys;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import plus.ruoyi.common.idempotent.annotation.RepeatSubmit;
import plus.ruoyi.common.log.annotation.Log;

import java.util.List;

/**
 * 值班班次管理
 *
 * @author panchuang
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/duty/dutyShift")
public class DutyShiftController {

    private final IDutyShiftService dutyShiftService;

    /**
     * 查询全部班次（按显示排序升序）。
     *
     * @return 班次列表
     */
    @SaCheckPermission("duty:dutySchedule:query")
    @GetMapping("/listDutyShifts")
    public R<List<DutyShiftVo>> listDutyShifts() {
        return R.ok(dutyShiftService.list());
    }

    /**
     * 新增班次。
     *
     * @param bo 班次信息
     * @return 新增班次主键，名称重复时返回业务错误
     */
    @SaCheckPermission("duty:dutyShift:manage")
    @Log(title = "值班班次", operType = DictOperType.INSERT)
    @RepeatSubmit
    @PostMapping("/addDutyShift")
    public R<Long> addDutyShift(@Validated(AddGroup.class) @RequestBody DutyShiftBo bo) {
        return R.ok(dutyShiftService.add(bo));
    }

    /**
     * 修改班次。
     *
     * @param bo 班次信息，主键不能为空
     * @return 修改状态
     */
    @SaCheckPermission("duty:dutyShift:manage")
    @Log(title = "值班班次", operType = DictOperType.UPDATE)
    @RepeatSubmit
    @PutMapping("/updateDutyShift")
    public R<Void> updateDutyShift(@Validated(EditGroup.class) @RequestBody DutyShiftBo bo) {
        return R.status(dutyShiftService.update(bo) > 0);
    }

    /**
     * 批量删除班次，已有排班引用的班次不允许删除。
     *
     * @param ids 班次主键数组，不能为空
     * @return 删除状态
     */
    @SaCheckPermission("duty:dutyShift:manage")
    @Log(title = "值班班次", operType = DictOperType.DELETE)
    @DeleteMapping("/deleteDutyShifts/{ids}")
    public R<Void> deleteDutyShifts(@NotEmpty(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long[] ids) {
        return R.status(dutyShiftService.batchDelete(List.of(ids)) > 0);
    }
}
