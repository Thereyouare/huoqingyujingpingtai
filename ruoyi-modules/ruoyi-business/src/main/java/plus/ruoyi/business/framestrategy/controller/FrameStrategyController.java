package plus.ruoyi.business.framestrategy.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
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
import plus.ruoyi.business.framestrategy.domain.bo.ChannelStateBo;
import plus.ruoyi.business.framestrategy.domain.bo.FrameStrategyBo;
import plus.ruoyi.business.framestrategy.domain.vo.AlgoReferenceVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameChannelStateVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameManualGrabVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameStrategyVo;
import plus.ruoyi.business.framestrategy.service.IFrameScheduleService;
import plus.ruoyi.business.framestrategy.service.IFrameStrategyService;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.common.idempotent.annotation.RepeatSubmit;
import plus.ruoyi.common.log.annotation.Log;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.List;

/**
 * 抽帧策略配置（通道抽帧策略 > 抽帧策略配置）
 * <p>
 * 策略按「设备分组」下发，一条策略覆盖若干分组；全局默认策略是列表顶部的固定卡片，只能改参数，不能删也不能停。
 *
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/frame/frameStrategy")
public class FrameStrategyController {

    private final IFrameStrategyService frameStrategyService;
    private final IFrameScheduleService scheduleService;

    /**
     * 分页查询策略
     * <p>
     * 只列普通策略，全局默认策略在页面顶部固定展示，不参与分页。
     *
     * @param bo        查询条件
     * @param pageQuery 分页
     * @return 分页结果
     */
    @SaCheckPermission("frame:frameStrategy:query")
    @GetMapping("/pageStrategies")
    public R<PageResult<FrameStrategyVo>> pageStrategies(FrameStrategyBo bo, PageQuery pageQuery) {
        return R.ok(frameStrategyService.pageStrategies(bo, pageQuery));
    }

    /**
     * 查询策略详情
     *
     * @param id 策略主键
     * @return 策略详情（含分组、算法、规则的中文回显）
     */
    @SaCheckPermission("frame:frameStrategy:query")
    @GetMapping("/getStrategy/{id}")
    public R<FrameStrategyVo> getStrategy(@PathVariable("id") Long id) {
        return R.ok(frameStrategyService.getStrategy(id));
    }

    /**
     * 新增策略
     * <p>
     * 校验名称唯一、算法与规则存在；未指定状态时建为草稿。
     *
     * @param bo 策略表单
     * @return 新策略主键
     */
    @SaCheckPermission("frame:frameStrategy:add")
    @Log(title = "抽帧策略", operType = DictOperType.INSERT)
    @RepeatSubmit
    @PostMapping("/addStrategy")
    public R<Long> addStrategy(@Validated @RequestBody FrameStrategyBo bo) {
        return R.ok(frameStrategyService.addStrategy(bo));
    }

    /**
     * 修改策略
     * <p>
     * 分组关联整体替换；已投递出去的任务仍按生成时的参数快照执行，不受本次修改影响。
     *
     * @param bo 策略表单
     * @return 成功响应
     */
    @SaCheckPermission("frame:frameStrategy:update")
    @Log(title = "抽帧策略", operType = DictOperType.UPDATE)
    @RepeatSubmit
    @PutMapping("/updateStrategy")
    public R<Void> updateStrategy(@Validated @RequestBody FrameStrategyBo bo) {
        frameStrategyService.updateStrategy(bo);
        return R.ok();
    }

    /**
     * 删除策略
     * <p>
     * 仍覆盖分组时拒绝删除并提示涉及的分组数与设备数，需先解除分组。
     *
     * @param id 策略主键
     * @return 成功响应
     */
    @SaCheckPermission("frame:frameStrategy:remove")
    @Log(title = "抽帧策略", operType = DictOperType.DELETE)
    @DeleteMapping("/deleteStrategy/{id}")
    public R<Void> deleteStrategy(@PathVariable("id") Long id) {
        frameStrategyService.deleteStrategy(id);
        return R.ok();
    }

    /**
     * 变更策略状态（停用必须填原因）
     * <p>
     * 停用后该策略覆盖的分组立即不再下发任务，因此要求写不少于 5 个字的停用原因。
     *
     * @param id     策略主键
     * @param status 目标状态（0草稿 1生效 2停用）
     * @param reason 停用原因
     * @return 成功响应
     */
    @SaCheckPermission("frame:frameStrategy:status")
    @Log(title = "抽帧策略", operType = DictOperType.UPDATE)
    @PutMapping("/changeStrategyStatus/{id}/{status}")
    public R<Void> changeStrategyStatus(@PathVariable("id") Long id,
                                        @PathVariable("status") Integer status,
                                        @RequestParam(value = "reason", required = false) String reason) {
        frameStrategyService.changeStrategyStatus(id, status, reason);
        return R.ok();
    }

    /**
     * 按策略手动抽帧（「抽帧」按钮）
     * <p>
     * 仅生效中的策略可发起：覆盖设备按当前绑定实时展开，每台设备生成一条快照任务并投递采集端；
     * 绕过调度总开关、不写轮次汇总，生成/投递/失败计数同步返回给页面。
     * 不加防重复提交：每次确认都是一次新的立即抽帧，页面的确认弹窗负责防误触。
     *
     * @param id 策略主键
     * @return 生成/投递/失败计数与失败原因摘要
     */
    @SaCheckPermission("frame:frameStrategy:grab")
    @Log(title = "抽帧策略", operType = DictOperType.OTHER)
    @PostMapping("/manualGrab/{id}")
    public R<FrameManualGrabVo> manualGrab(@PathVariable("id") Long id) {
        return R.ok(scheduleService.manualGrab(id));
    }

    /**
     * 策略下拉选项
     * <p>
     * 只返回生效中的策略：草稿与停用策略选了也不会执行。
     *
     * @return 策略选项
     */
    @SaCheckPermission("frame:frameStrategy:query")
    @GetMapping("/listStrategyOptions")
    public R<List<FrameStrategyVo>> listStrategyOptions() {
        return R.ok(frameStrategyService.listStrategyOptions());
    }

    /**
     * 查询算法被哪些策略引用（算法被引用时不允许停用/删除）
     * <p>
     * 返回引用条数与前 5 条策略名，供算法网关在停用/删除前做拦截提示。
     *
     * @param algoId 算法ID
     * @return 引用统计
     */
    @SaCheckPermission("frame:frameStrategy:query")
    @GetMapping("/listAlgoReferences")
    public R<AlgoReferenceVo> listAlgoReferences(@RequestParam(value = "algoId") Long algoId) {
        return R.ok(frameStrategyService.listAlgoReferences(algoId));
    }

    /**
     * 分页查询设备抽帧运行态
     * <p>
     * 每台设备一行，显示运行状态、连续失败次数、暂停原因、最近一次任务与结果。
     *
     * @param bo        查询条件
     * @param pageQuery 分页
     * @return 分页结果
     */
    @SaCheckPermission("frame:frameStrategy:query")
    @GetMapping("/pageChannelStates")
    public R<PageResult<FrameChannelStateVo>> pageChannelStates(ChannelStateBo bo, PageQuery pageQuery) {
        return R.ok(frameStrategyService.pageChannelStates(bo, pageQuery));
    }

    /**
     * 暂停单台设备的抽帧
     * <p>
     * 暂停后调度第一道闸门就跳过该设备，是临时止损最快的手段；已发出去的任务仍会执行完。
     *
     * @param deviceId 设备主键
     * @param reason   暂停原因
     * @return 成功响应
     */
    @SaCheckPermission("frame:frameStrategy:status")
    @Log(title = "抽帧运行态", operType = DictOperType.UPDATE)
    @PutMapping("/stopChannel/{deviceId}")
    public R<Void> stopChannel(@PathVariable("deviceId") @NotNull(message = "设备主键不能为空") Long deviceId,
                               @RequestParam(value = "reason", required = false) String reason) {
        frameStrategyService.stopChannel(deviceId, reason);
        return R.ok();
    }

    /**
     * 恢复单台设备的抽帧
     * <p>
     * 同时清零连续失败次数，避免恢复后第一次失败就带着旧账再次自动暂停。
     *
     * @param deviceId 设备主键
     * @return 成功响应
     */
    @SaCheckPermission("frame:frameStrategy:status")
    @Log(title = "抽帧运行态", operType = DictOperType.UPDATE)
    @PutMapping("/resumeChannel/{deviceId}")
    public R<Void> resumeChannel(@PathVariable("deviceId") @NotNull(message = "设备主键不能为空") Long deviceId) {
        frameStrategyService.resumeChannel(deviceId);
        return R.ok();
    }

    /**
     * 批量暂停
     * <p>
     * 逐台写各自的暂停原因，个别设备不存在不影响其余设备。
     *
     * @param bo 含设备主键集合与暂停原因
     * @return 实际生效的设备数
     */
    @SaCheckPermission("frame:frameStrategy:status")
    @Log(title = "抽帧运行态", operType = DictOperType.UPDATE)
    @PutMapping("/batchStopChannels")
    public R<Integer> batchStopChannels(@RequestBody ChannelStateBo bo) {
        return R.ok(frameStrategyService.batchStopChannels(bo.getDeviceIds(), bo.getReason()));
    }

    /**
     * 批量恢复
     * <p>
     * 跳过从未抽过帧的设备，不因个别设备中断整批。
     *
     * @param bo 含设备主键集合
     * @return 实际生效的设备数
     */
    @SaCheckPermission("frame:frameStrategy:status")
    @Log(title = "抽帧运行态", operType = DictOperType.UPDATE)
    @PutMapping("/batchResumeChannels")
    public R<Integer> batchResumeChannels(@RequestBody ChannelStateBo bo) {
        return R.ok(frameStrategyService.batchResumeChannels(bo.getDeviceIds()));
    }
}
