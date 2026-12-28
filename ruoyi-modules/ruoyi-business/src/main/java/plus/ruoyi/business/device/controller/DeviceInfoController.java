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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import plus.ruoyi.business.device.domain.bo.DeviceInfoBo;
import plus.ruoyi.business.device.domain.vo.DeviceInfoVo;
import plus.ruoyi.business.device.service.IDeviceInfoService;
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
 * 设备信息管理
 *
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/device/deviceInfo")
public class DeviceInfoController {

    private final IDeviceInfoService deviceInfoService;

    /**
     * 分页查询设备信息。
     *
     * @param bo        查询条件，字段均可为空
     * @param pageQuery 分页和排序参数
     * @return 设备分页数据
     */
    @SaCheckPermission("device:deviceInfo:query")
    @GetMapping("/pageDeviceInfos")
    public R<PageResult<DeviceInfoVo>> pageDeviceInfos(DeviceInfoBo bo, PageQuery pageQuery) {
        return R.ok(deviceInfoService.page(bo, pageQuery));
    }

    /**
     * 获取设备详细信息。
     *
     * @param id 设备主键，不能为空
     * @return 设备详情，不存在时数据为null
     */
    @SaCheckPermission("device:deviceInfo:query")
    @GetMapping("/getDeviceInfo/{id}")
    public R<DeviceInfoVo> getDeviceInfo(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.ok(deviceInfoService.get(id));
    }

    /**
     * 从视频云同步并新增设备信息。
     *
     * @param bo 同步条件，仅需视频云租户标识和设备编码
     * @return 新增设备主键，查询失败、设备不存在或编码重复时返回业务错误
     */
    @SaCheckPermission("device:deviceInfo:add")
    @Log(title = "设备信息", operType = DictOperType.INSERT)
    @RepeatSubmit
    @PostMapping("/addDeviceInfo")
    public R<Long> addDeviceInfo(@Validated(AddGroup.class) @RequestBody DeviceInfoBo bo) {
        return R.ok(deviceInfoService.add(bo));
    }

    /**
     * 修改设备信息。
     *
     * @param bo 设备信息，主键不能为空
     * @return 修改状态，设备不存在或编码重复时返回业务错误
     */
    @SaCheckPermission("device:deviceInfo:update")
    @Log(title = "设备信息", operType = DictOperType.UPDATE)
    @RepeatSubmit
    @PutMapping("/updateDeviceInfo")
    public R<Void> updateDeviceInfo(@Validated(EditGroup.class) @RequestBody DeviceInfoBo bo) {
        return R.status(deviceInfoService.update(bo));
    }

    /**
     * 批量删除设备信息。
     *
     * @param ids 设备主键数组，不能为空
     * @return 删除状态，使用逻辑删除保留存量数据
     */
    @SaCheckPermission("device:deviceInfo:delete")
    @Log(title = "设备信息", operType = DictOperType.DELETE)
    @DeleteMapping("/deleteDeviceInfos/{ids}")
    public R<Void> deleteDeviceInfos(@NotEmpty(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long[] ids) {
        return R.status(deviceInfoService.batchDelete(List.of(ids)));
    }

    /**
     * 获取设备实时播放地址（4.2 视频监控基础版）
     *
     * @param id 设备主键
     * @return flvUrl/rtmpUrl/rtspUrl
     */
    @SaCheckPermission("device:deviceInfo:query")
    @GetMapping("/getDevicePlayUrl/{id}")
    public R<java.util.Map<String, String>> getDevicePlayUrl(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.ok(deviceInfoService.getPlayUrl(id));
    }

    /**
     * 批量启用/禁用设备（4.1 批量操作）
     *
     * @param ids          设备主键集合，不能为空
     * @param deviceStatus 设备状态：0禁用 1启用
     * @return 影响行数
     */
    @SaCheckPermission("device:deviceInfo:update")
    @Log(title = "设备信息", operType = DictOperType.UPDATE)
    @PutMapping("/batchChangeDeviceStatus")
    public R<Void> batchChangeDeviceStatus(@RequestParam("ids") @NotEmpty(message = "设备ID集合不能为空") List<Long> ids,
                                           @RequestParam("deviceStatus") @NotNull(message = "设备状态不能为空") Integer deviceStatus) {
        return R.status(deviceInfoService.batchChangeStatus(ids, deviceStatus) > 0);
    }
}
