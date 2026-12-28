package plus.ruoyi.business.device.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import plus.ruoyi.business.device.domain.vo.DeviceInspectDetailVo;
import plus.ruoyi.business.device.domain.vo.DeviceInspectPolicySummaryVo;
import plus.ruoyi.business.device.domain.vo.DeviceInspectRecordVo;
import plus.ruoyi.business.device.service.IDeviceInspectRecordService;
import plus.ruoyi.common.core.domain.R;

import java.util.List;

/**
 * 设备自动巡检记录查询
 * <p>
 * 巡检记录由设备自动巡检任务写入，页面只读：这里没有任何新增、修改、删除端点，
 * 目的是让「巡检执行过什么」这条链路上的数据只可能来自任务本身，不会被人工改动。
 *
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/device/inspectRecord")
public class DeviceInspectRecordController {

    private final IDeviceInspectRecordService deviceInspectRecordService;

    /**
     * 查询某策略最近若干天的执行记录。
     *
     * @param policyId 策略主键，不能为空
     * @param days     回溯天数，默认 1（当天），上限 31
     * @return 执行记录列表，按开始时间倒序
     */
    @SaCheckPermission("device:inspectPolicy:query")
    @GetMapping("/listInspectRecords/{policyId}")
    public R<List<DeviceInspectRecordVo>> listInspectRecords(
        @NotNull(message = "巡检策略ID不能为空") @PathVariable Long policyId,
        @RequestParam(required = false, defaultValue = "1") Integer days) {
        return R.ok(deviceInspectRecordService.listRecentRecords(policyId, days));
    }

    /**
     * 查询某台设备最近若干天被巡检过的轮次（设备维度，与当前绑定的策略无关）。
     *
     * @param deviceId 设备主键，不能为空
     * @param days     回溯天数，默认 3，上限 31
     * @return 执行记录列表，按开始时间倒序
     */
    @SaCheckPermission("device:inspectPolicy:query")
    @GetMapping("/listInspectRecordsByDevice/{deviceId}")
    public R<List<DeviceInspectRecordVo>> listInspectRecordsByDevice(
        @NotNull(message = "设备ID不能为空") @PathVariable Long deviceId,
        @RequestParam(required = false, defaultValue = "3") Integer days) {
        return R.ok(deviceInspectRecordService.listRecentRecordsByDevice(deviceId, days));
    }

    /**
     * 查询某一条巡检记录下的设备级明细。
     *
     * @param recordId 巡检记录主键，不能为空
     * @return 明细列表，异常设备排在前面
     */
    @SaCheckPermission("device:inspectPolicy:query")
    @GetMapping("/listInspectDetails/{recordId}")
    public R<List<DeviceInspectDetailVo>> listInspectDetails(
        @NotNull(message = "巡检记录ID不能为空") @PathVariable Long recordId) {
        return R.ok(deviceInspectRecordService.listDetails(recordId));
    }

    /**
     * 查询策略执行汇总（统计卡与最近一次执行信息）。
     *
     * @param policyId 策略主键，不能为空
     * @return 汇总数据；策略从未执行过时最近一次相关字段为 null
     */
    @SaCheckPermission("device:inspectPolicy:query")
    @GetMapping("/getInspectSummary/{policyId}")
    public R<DeviceInspectPolicySummaryVo> getInspectSummary(
        @NotNull(message = "巡检策略ID不能为空") @PathVariable Long policyId) {
        return R.ok(deviceInspectRecordService.getSummary(policyId));
    }
}
