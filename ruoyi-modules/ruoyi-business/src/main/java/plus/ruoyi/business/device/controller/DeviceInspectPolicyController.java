package plus.ruoyi.business.device.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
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
import plus.ruoyi.business.device.domain.bo.DeviceInspectPolicyBo;
import plus.ruoyi.business.device.domain.vo.DeviceGroupVo;
import plus.ruoyi.business.device.domain.vo.DeviceInspectPolicyVo;
import plus.ruoyi.business.device.service.IDeviceInspectPolicyService;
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
 * 设备自动巡检策略管理
 *
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/device/inspectPolicy")
public class DeviceInspectPolicyController {

    private final IDeviceInspectPolicyService deviceInspectPolicyService;

    /**
     * 分页查询巡检策略。
     *
     * @param bo        查询条件，字段均可为空
     * @param pageQuery 分页和排序参数
     * @return 巡检策略分页数据，含关联分组与覆盖设备数量
     */
    @SaCheckPermission("device:inspectPolicy:query")
    @GetMapping("/pageInspectPolicies")
    public R<PageResult<DeviceInspectPolicyVo>> pageInspectPolicies(DeviceInspectPolicyBo bo, PageQuery pageQuery) {
        return R.ok(deviceInspectPolicyService.page(bo, pageQuery));
    }

    /**
     * 获取巡检策略详细信息。
     *
     * @param id 策略主键，不能为空
     * @return 策略详情，不存在时数据为null
     */
    @SaCheckPermission("device:inspectPolicy:query")
    @GetMapping("/getInspectPolicy/{id}")
    public R<DeviceInspectPolicyVo> getInspectPolicy(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.ok(deviceInspectPolicyService.get(id));
    }

    /**
     * 新增巡检策略。
     *
     * @param bo 策略信息，groupIds 为关联分组多选
     * @return 新增策略主键，名称重复时返回业务错误
     */
    @SaCheckPermission("device:inspectPolicy:add")
    @Log(title = "设备巡检策略", operType = DictOperType.INSERT)
    @RepeatSubmit
    @PostMapping("/addInspectPolicy")
    public R<Long> addInspectPolicy(@Validated(AddGroup.class) @RequestBody DeviceInspectPolicyBo bo) {
        return R.ok(deviceInspectPolicyService.add(bo));
    }

    /**
     * 修改巡检策略。
     *
     * @param bo 策略信息，主键不能为空
     * @return 修改状态，策略不存在或名称重复时返回业务错误
     */
    @SaCheckPermission("device:inspectPolicy:update")
    @Log(title = "设备巡检策略", operType = DictOperType.UPDATE)
    @RepeatSubmit
    @PutMapping("/updateInspectPolicy")
    public R<Void> updateInspectPolicy(@Validated(EditGroup.class) @RequestBody DeviceInspectPolicyBo bo) {
        return R.status(deviceInspectPolicyService.update(bo) > 0);
    }

    /**
     * 批量删除巡检策略。
     * <p>
     * 巡检记录与明细属于历史留痕不随策略删除；仍被分组关联的策略不允许删除。
     *
     * @param ids 策略主键数组，不能为空
     * @return 删除状态
     */
    @SaCheckPermission("device:inspectPolicy:delete")
    @Log(title = "设备巡检策略", operType = DictOperType.DELETE)
    @DeleteMapping("/deleteInspectPolicies/{ids}")
    public R<Void> deleteInspectPolicies(@NotEmpty(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long[] ids) {
        return R.status(deviceInspectPolicyService.batchDelete(List.of(ids)) > 0);
    }

    /**
     * 查询可被当前策略关联的分组列表（策略编辑页多选框数据源）。
     * <p>
     * 一个分组只能关联一条策略，已被其他策略关联的分组不会返回。
     *
     * @param policyId 当前策略主键，新增时可不传
     * @return 可用分组列表
     */
    @SaCheckPermission("device:inspectPolicy:query")
    @GetMapping("/listAvailableGroups")
    public R<List<DeviceGroupVo>> listAvailableGroups(Long policyId) {
        return R.ok(deviceInspectPolicyService.listAvailableGroups(policyId));
    }

    /**
     * 查询巡检策略已关联的分组列表。
     *
     * @param policyId 策略主键，不能为空
     * @return 关联分组列表
     */
    @SaCheckPermission("device:inspectPolicy:query")
    @GetMapping("/listPolicyGroups/{policyId}")
    public R<List<DeviceGroupVo>> listPolicyGroups(@NotNull(message = "策略id不能为空") @PathVariable Long policyId) {
        return R.ok(deviceInspectPolicyService.listPolicyGroups(policyId));
    }
}
