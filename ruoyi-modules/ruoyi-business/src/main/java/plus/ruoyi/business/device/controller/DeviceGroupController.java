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
import plus.ruoyi.business.device.domain.bo.DeviceGroupAssignBo;
import plus.ruoyi.business.device.domain.bo.DeviceGroupBo;
import plus.ruoyi.business.device.domain.vo.DeviceGroupVo;
import plus.ruoyi.business.device.domain.vo.DeviceInfoVo;
import plus.ruoyi.business.device.domain.vo.GroupFrameStrategyVo;
import plus.ruoyi.business.device.service.IDeviceGroupService;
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
 * 设备分组管理
 *
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/device/deviceGroup")
public class DeviceGroupController {

    private final IDeviceGroupService deviceGroupService;

    /**
     * 分页查询设备分组。
     *
     * @param bo        查询条件，字段均可为空
     * @param pageQuery 分页和排序参数
     * @return 设备分组分页数据，含每组设备数量
     */
    @SaCheckPermission("device:deviceGroup:query")
    @GetMapping("/pageDeviceGroups")
    public R<PageResult<DeviceGroupVo>> pageDeviceGroups(DeviceGroupBo bo, PageQuery pageQuery) {
        return R.ok(deviceGroupService.page(bo, pageQuery));
    }

    /**
     * 查询全部分组列表（下拉选择用）。
     *
     * @return 全部分组列表，含每组设备数量
     */
    @SaCheckPermission("device:deviceGroup:query")
    @GetMapping("/listDeviceGroups")
    public R<List<DeviceGroupVo>> listDeviceGroups() {
        return R.ok(deviceGroupService.list());
    }

    /**
     * 获取设备分组详细信息。
     *
     * @param id 分组主键，不能为空
     * @return 分组详情，不存在时数据为null
     */
    @SaCheckPermission("device:deviceGroup:query")
    @GetMapping("/getDeviceGroup/{id}")
    public R<DeviceGroupVo> getDeviceGroup(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.ok(deviceGroupService.get(id));
    }

    /**
     * 查询分组下的设备列表。
     *
     * @param groupId 分组主键，不能为空
     * @return 分组内设备列表，含每台设备的生效抽帧策略与来源
     */
    @SaCheckPermission("device:deviceGroup:query")
    @GetMapping("/listGroupDevices/{groupId}")
    public R<List<DeviceInfoVo>> listGroupDevices(@NotNull(message = "分组id不能为空") @PathVariable Long groupId) {
        return R.ok(deviceGroupService.listGroupDevices(groupId));
    }

    /**
     * 查询覆盖某分组的抽帧策略。
     *
     * @param groupId 分组主键，不能为空
     * @return 覆盖情况；未被任何分组级策略覆盖时回落全局默认策略
     */
    @SaCheckPermission("device:deviceGroup:query")
    @GetMapping("/getGroupFrameStrategy/{groupId}")
    public R<GroupFrameStrategyVo> getGroupFrameStrategy(@NotNull(message = "分组id不能为空") @PathVariable Long groupId) {
        return R.ok(deviceGroupService.getFrameStrategy(groupId));
    }

    /**
     * 新增设备分组。
     *
     * @param bo 分组信息
     * @return 新增分组主键，名称重复时返回业务错误
     */
    @SaCheckPermission("device:deviceGroup:add")
    @Log(title = "设备分组", operType = DictOperType.INSERT)
    @RepeatSubmit
    @PostMapping("/addDeviceGroup")
    public R<Long> addDeviceGroup(@Validated(AddGroup.class) @RequestBody DeviceGroupBo bo) {
        return R.ok(deviceGroupService.add(bo));
    }

    /**
     * 修改设备分组。
     *
     * @param bo 分组信息，主键不能为空
     * @return 修改状态，分组不存在或名称重复时返回业务错误
     */
    @SaCheckPermission("device:deviceGroup:update")
    @Log(title = "设备分组", operType = DictOperType.UPDATE)
    @RepeatSubmit
    @PutMapping("/updateDeviceGroup")
    public R<Void> updateDeviceGroup(@Validated(EditGroup.class) @RequestBody DeviceGroupBo bo) {
        return R.status(deviceGroupService.update(bo) > 0);
    }

    /**
     * 批量删除设备分组，同时移除分组下全部设备关联。
     *
     * @param ids 分组主键数组，不能为空
     * @return 删除状态
     */
    @SaCheckPermission("device:deviceGroup:delete")
    @Log(title = "设备分组", operType = DictOperType.DELETE)
    @DeleteMapping("/deleteDeviceGroups/{ids}")
    public R<Void> deleteDeviceGroups(@NotEmpty(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long[] ids) {
        return R.status(deviceGroupService.batchDelete(List.of(ids)) > 0);
    }

    /**
     * 批量添加设备到分组。
     *
     * @param bo 分组id和设备id集合
     * @return 实际新增关联数量
     */
    @SaCheckPermission("device:deviceGroup:assign")
    @Log(title = "设备分组", operType = DictOperType.UPDATE)
    @RepeatSubmit
    @PostMapping("/addGroupDevices")
    public R<Integer> addGroupDevices(@Validated @RequestBody DeviceGroupAssignBo bo) {
        return R.ok(deviceGroupService.addDevices(bo));
    }

    /**
     * 从分组批量移除设备。
     *
     * @param bo 分组id和设备id集合
     * @return 实际移除关联数量
     */
    @SaCheckPermission("device:deviceGroup:assign")
    @Log(title = "设备分组", operType = DictOperType.UPDATE)
    @RepeatSubmit
    @PostMapping("/removeGroupDevices")
    public R<Integer> removeGroupDevices(@Validated @RequestBody DeviceGroupAssignBo bo) {
        return R.ok(deviceGroupService.removeDevices(bo));
    }
}
