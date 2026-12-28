package plus.ruoyi.business.duty.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import plus.ruoyi.business.duty.domain.bo.DutyScheduleBatchBo;
import plus.ruoyi.business.duty.domain.bo.DutyScheduleBo;
import plus.ruoyi.business.duty.domain.bo.DutyScheduleCopyBo;
import plus.ruoyi.business.duty.domain.vo.CurrentDutyVo;
import plus.ruoyi.business.duty.domain.vo.DutyScheduleVo;
import plus.ruoyi.business.duty.service.IDutyScheduleService;
import plus.ruoyi.common.core.constant.I18nKeys;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import plus.ruoyi.common.idempotent.annotation.RepeatSubmit;
import plus.ruoyi.common.log.annotation.Log;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.time.LocalDate;
import java.util.List;

/**
 * 值班排班管理
 *
 * @author panchuang
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/duty/dutySchedule")
public class DutyScheduleController {

    private final IDutyScheduleService dutyScheduleService;

    /**
     * 分页查询排班。
     *
     * @param bo        查询条件，字段均可为空
     * @param pageQuery 分页和排序参数
     * @return 排班分页数据，含区域/班次/人员名称
     */
    @SaCheckPermission("duty:dutySchedule:query")
    @GetMapping("/pageDutySchedules")
    public R<PageResult<DutyScheduleVo>> pageDutySchedules(DutyScheduleBo bo, PageQuery pageQuery) {
        return R.ok(dutyScheduleService.page(bo, pageQuery));
    }

    /**
     * 查询日期范围内的排班（日历视图用）。
     *
     * @param startDate 开始日期(含)，格式 yyyy-MM-dd，不能为空
     * @param endDate   结束日期(含)，格式 yyyy-MM-dd，不能为空
     * @param areaId    值班区域id，允许为空表示全部区域
     * @return 排班列表
     */
    @SaCheckPermission("duty:dutySchedule:query")
    @GetMapping("/listDutySchedules")
    public R<List<DutyScheduleVo>> listDutySchedules(
        @NotNull(message = "开始日期不能为空")
        @DateTimeFormat(pattern = "yyyy-MM-dd") @RequestParam LocalDate startDate,
        @NotNull(message = "结束日期不能为空")
        @DateTimeFormat(pattern = "yyyy-MM-dd") @RequestParam LocalDate endDate,
        @RequestParam(required = false) Long areaId) {
        return R.ok(dutyScheduleService.listByDateRange(startDate, endDate, areaId));
    }

    /**
     * 获取排班详细信息。
     *
     * @param id 排班主键，不能为空
     * @return 排班详情，不存在时数据为null
     */
    @SaCheckPermission("duty:dutySchedule:query")
    @GetMapping("/getDutySchedule/{id}")
    public R<DutyScheduleVo> getDutySchedule(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.ok(dutyScheduleService.get(id));
    }

    /**
     * 新增排班，主备人员至少一人，进行跨区域时间冲突检测。
     *
     * @param bo 排班信息
     * @return 新增排班主键
     */
    @SaCheckPermission("duty:dutySchedule:add")
    @Log(title = "值班排班", operType = DictOperType.INSERT)
    @RepeatSubmit
    @PostMapping("/addDutySchedule")
    public R<Long> addDutySchedule(@Validated(AddGroup.class) @RequestBody DutyScheduleBo bo) {
        return R.ok(dutyScheduleService.add(bo));
    }

    /**
     * 修改排班，进行跨区域时间冲突检测。
     *
     * @param bo 排班信息，主键不能为空
     * @return 修改状态
     */
    @SaCheckPermission("duty:dutySchedule:update")
    @Log(title = "值班排班", operType = DictOperType.UPDATE)
    @RepeatSubmit
    @PutMapping("/updateDutySchedule")
    public R<Void> updateDutySchedule(@Validated(EditGroup.class) @RequestBody DutyScheduleBo bo) {
        return R.status(dutyScheduleService.update(bo) > 0);
    }

    /**
     * 批量删除排班。
     *
     * @param ids 排班主键数组，不能为空
     * @return 删除状态
     */
    @SaCheckPermission("duty:dutySchedule:delete")
    @Log(title = "值班排班", operType = DictOperType.DELETE)
    @DeleteMapping("/deleteDutySchedules/{ids}")
    public R<Void> deleteDutySchedules(@NotEmpty(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long[] ids) {
        return R.status(dutyScheduleService.batchDelete(List.of(ids)) > 0);
    }

    /**
     * 批量排班：日期范围内按星期过滤逐日生成/覆盖排班。
     *
     * @param bo 区域、班次、主备人员、日期范围、星期过滤
     * @return 实际生成的排班天数
     */
    @SaCheckPermission("duty:dutySchedule:add")
    @Log(title = "值班排班", operType = DictOperType.INSERT)
    @RepeatSubmit
    @PostMapping("/batchAddDutySchedules")
    public R<Integer> batchAddDutySchedules(@Validated @RequestBody DutyScheduleBatchBo bo) {
        return R.ok(dutyScheduleService.batchAdd(bo));
    }

    /**
     * 复制排班：将源日期的排班复制到目标日期（覆盖式）。
     *
     * @param bo 源日期、目标日期、区域过滤
     * @return 复制的排班条数
     */
    @SaCheckPermission("duty:dutySchedule:add")
    @Log(title = "值班排班", operType = DictOperType.INSERT)
    @RepeatSubmit
    @PostMapping("/copyDutySchedule")
    public R<Integer> copyDutySchedule(@Validated @RequestBody DutyScheduleCopyBo bo) {
        return R.ok(dutyScheduleService.copySchedule(bo));
    }

    /**
     * 当前在岗查询：根据当前时间匹配各区域班次（含跨天班次）。
     *
     * @param areaId 值班区域id，允许为空表示全部区域
     * @return 在岗值班信息列表
     */
    @SaCheckPermission("duty:dutySchedule:query")
    @GetMapping("/getCurrentDutyUsers")
    public R<List<CurrentDutyVo>> getCurrentDutyUsers(@RequestParam(required = false) Long areaId) {
        return R.ok(dutyScheduleService.getCurrentDuty(areaId));
    }
}
