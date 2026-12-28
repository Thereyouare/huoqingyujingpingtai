package plus.ruoyi.business.duty.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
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
import plus.ruoyi.business.duty.domain.bo.DutyAreaBindBo;
import plus.ruoyi.business.duty.domain.bo.DutyAreaBo;
import plus.ruoyi.business.duty.domain.vo.DutyAreaVo;
import plus.ruoyi.business.duty.service.IDutyAreaService;
import plus.ruoyi.common.core.constant.I18nKeys;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import plus.ruoyi.common.idempotent.annotation.RepeatSubmit;
import plus.ruoyi.common.log.annotation.Log;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.List;

/**
 * 值班区域管理
 *
 * @author panchuang
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/duty/dutyArea")
public class DutyAreaController {

    private final IDutyAreaService dutyAreaService;

    /**
     * 分页查询值班区域。
     *
     * @param bo        查询条件，字段均可为空
     * @param pageQuery 分页和排序参数
     * @return 值班区域分页数据，含绑定分组与设备统计
     */
    @SaCheckPermission("duty:dutyArea:query")
    @GetMapping("/pageDutyAreas")
    public R<PageResult<DutyAreaVo>> pageDutyAreas(DutyAreaBo bo, PageQuery pageQuery) {
        return R.ok(dutyAreaService.page(bo, pageQuery));
    }

    /**
     * 查询全部值班区域列表（下拉选择用）。
     *
     * @return 全部区域列表
     */
    @SaCheckPermission("duty:dutyArea:query")
    @GetMapping("/listDutyAreas")
    public R<List<DutyAreaVo>> listDutyAreas() {
        return R.ok(dutyAreaService.list());
    }

    /**
     * 获取值班区域详细信息。
     *
     * @param id 区域主键，不能为空
     * @return 区域详情（含绑定分组id集合），不存在时数据为null
     */
    @SaCheckPermission("duty:dutyArea:query")
    @GetMapping("/getDutyArea/{id}")
    public R<DutyAreaVo> getDutyArea(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.ok(dutyAreaService.get(id));
    }

    /**
     * 新增值班区域。
     *
     * @param bo 区域信息
     * @return 新增区域主键，名称重复时返回业务错误
     */
    @SaCheckPermission("duty:dutyArea:add")
    @Log(title = "值班区域", operType = DictOperType.INSERT)
    @RepeatSubmit
    @PostMapping("/addDutyArea")
    public R<Long> addDutyArea(@Validated(AddGroup.class) @RequestBody DutyAreaBo bo) {
        return R.ok(dutyAreaService.add(bo));
    }

    /**
     * 修改值班区域。
     *
     * @param bo 区域信息，主键不能为空
     * @return 修改状态，区域不存在或名称重复时返回业务错误
     */
    @SaCheckPermission("duty:dutyArea:update")
    @Log(title = "值班区域", operType = DictOperType.UPDATE)
    @RepeatSubmit
    @PutMapping("/updateDutyArea")
    public R<Void> updateDutyArea(@Validated(EditGroup.class) @RequestBody DutyAreaBo bo) {
        return R.status(dutyAreaService.update(bo) > 0);
    }

    /**
     * 批量删除值班区域，同时解除区域的分组绑定。
     *
     * @param ids 区域主键数组，不能为空
     * @return 删除状态
     */
    @SaCheckPermission("duty:dutyArea:delete")
    @Log(title = "值班区域", operType = DictOperType.DELETE)
    @DeleteMapping("/deleteDutyAreas/{ids}")
    public R<Void> deleteDutyAreas(@NotEmpty(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long[] ids) {
        return R.status(dutyAreaService.batchDelete(List.of(ids)) > 0);
    }

    /**
     * 绑定设备分组（全量替换），一个设备分组只允许归属一个值班区域。
     *
     * @param bo 区域id和分组id集合
     * @return 实际绑定分组数量
     */
    @SaCheckPermission("duty:dutyArea:bind")
    @Log(title = "值班区域", operType = DictOperType.UPDATE)
    @RepeatSubmit
    @PostMapping("/bindDeviceGroups")
    public R<Integer> bindDeviceGroups(@Validated @RequestBody DutyAreaBindBo bo) {
        return R.ok(dutyAreaService.bindDeviceGroups(bo));
    }

    /**
     * 修改区域状态（启用/禁用），禁用后该区域不参与告警路由。
     *
     * @param id         区域主键，不能为空
     * @param areaStatus 目标状态(0禁用 1启用)，不能为空
     * @return 修改状态
     */
    @SaCheckPermission("duty:dutyArea:bind")
    @Log(title = "值班区域", operType = DictOperType.UPDATE)
    @PutMapping("/changeDutyAreaStatus/{id}/{areaStatus}")
    public R<Void> changeDutyAreaStatus(
        @NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id,
        @NotNull(message = "区域状态不能为空") @Min(value = 0, message = "区域状态值不正确")
        @Max(value = 1, message = "区域状态值不正确") @PathVariable Integer areaStatus) {
        return R.status(dutyAreaService.changeStatus(id, areaStatus) > 0);
    }
}
