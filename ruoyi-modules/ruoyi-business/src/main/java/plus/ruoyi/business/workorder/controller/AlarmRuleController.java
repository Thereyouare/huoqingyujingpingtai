package plus.ruoyi.business.workorder.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaMode;
import jakarta.validation.constraints.NotBlank;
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
import plus.ruoyi.business.notify.domain.vo.NotifyChannelVo;
import plus.ruoyi.business.notify.service.INotifyChannelService;
import plus.ruoyi.business.workorder.domain.bo.AlarmRuleBo;
import plus.ruoyi.business.workorder.domain.vo.AlarmRuleVo;
import plus.ruoyi.business.workorder.service.IAlarmRuleService;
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
 * 告警规则管理
 * <p>
 * 规则的核心约束：一条规则独占一个「识别算法 + 识别结果编码」组合。
 * 规则<b>不绑定设备分组</b>，分组与规则的组合在抽帧策略里做。
 *
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/workorder/alarmRule")
public class AlarmRuleController {

    private final IAlarmRuleService alarmRuleService;

    private final INotifyChannelService notifyChannelService;

    /**
     * 分页查询告警规则列表
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    @SaCheckPermission("workorder:alarmRule:query")
    @GetMapping("/pageAlarmRules")
    public R<PageResult<AlarmRuleVo>> pageAlarmRules(AlarmRuleBo bo, PageQuery pageQuery) {
        return R.ok(alarmRuleService.page(bo, pageQuery));
    }

    /**
     * 根据ID获取告警规则详情
     *
     * @param id 规则ID
     * @return 规则详情
     */
    @SaCheckPermission("workorder:alarmRule:query")
    @GetMapping("/getAlarmRule/{id}")
    public R<AlarmRuleVo> getAlarmRule(@PathVariable Long id) {
        return R.ok(alarmRuleService.get(id));
    }

    /**
     * 新增告警规则
     *
     * @param bo 规则业务对象
     * @return 新增的规则ID
     */
    @SaCheckPermission("workorder:alarmRule:add")
    @Log(title = "告警规则配置", operType = DictOperType.INSERT)
    @RepeatSubmit()
    @PostMapping("/addAlarmRule")
    public R<Long> addAlarmRule(@Validated(AddGroup.class) @RequestBody AlarmRuleBo bo) {
        return R.ok(alarmRuleService.add(bo));
    }

    /**
     * 修改告警规则
     *
     * @param bo 规则业务对象
     * @return 操作结果
     */
    @SaCheckPermission("workorder:alarmRule:update")
    @Log(title = "告警规则配置", operType = DictOperType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/updateAlarmRule")
    public R<Void> updateAlarmRule(@Validated(EditGroup.class) @RequestBody AlarmRuleBo bo) {
        return alarmRuleService.update(bo) > 0 ? R.ok() : R.fail();
    }

    /**
     * 批量删除告警规则
     *
     * @param ids 规则ID数组
     * @return 操作结果
     */
    @SaCheckPermission("workorder:alarmRule:delete")
    @Log(title = "告警规则配置", operType = DictOperType.DELETE)
    @DeleteMapping("/deleteAlarmRules/{ids}")
    public R<Void> deleteAlarmRules(@PathVariable Long[] ids) {
        return alarmRuleService.batchDelete(List.of(ids)) > 0 ? R.ok() : R.fail();
    }

    /**
     * 查询某算法下已被其他规则占用的识别结果编码
     * <p>
     * 前端拿到算法结果目录后，把这些编码排除掉，剩下的才是可选项。
     *
     * @param algoId        识别算法ID
     * @param excludeRuleId 排除的规则ID（编辑时传自身ID）
     * @return 已占用的识别结果编码列表
     */
    @SaCheckPermission(value = { "workorder:alarmRule:query", "workorder:alarmRule:add", "workorder:alarmRule:update" },
        mode = SaMode.OR)
    @GetMapping("/listOccupiedResults")
    public R<List<String>> listOccupiedResults(
        @RequestParam @NotNull(message = "识别算法不能为空") Long algoId,
        @RequestParam(required = false) Long excludeRuleId) {
        return R.ok(alarmRuleService.listOccupiedResults(algoId, excludeRuleId));
    }

    /**
     * 查询占用指定「算法 + 识别结果」的规则
     * <p>
     * 保存前先查一次，能给用户一句「已被规则 X 占用」，而不是抛数据库异常。
     *
     * @param algoId        识别算法ID
     * @param alarmType     识别结果编码
     * @param excludeRuleId 排除的规则ID
     * @return 占用规则，没有占用时 data 为 null
     */
    @SaCheckPermission(value = { "workorder:alarmRule:query", "workorder:alarmRule:add", "workorder:alarmRule:update" },
        mode = SaMode.OR)
    @GetMapping("/getResultOccupant")
    public R<AlarmRuleVo> getResultOccupant(
        @RequestParam @NotNull(message = "识别算法不能为空") Long algoId,
        @RequestParam @NotBlank(message = "识别结果不能为空") String alarmType,
        @RequestParam(required = false) Long excludeRuleId) {
        return R.ok(alarmRuleService.getResultOccupant(algoId, alarmType, excludeRuleId));
    }

    /**
     * 查询可用触达方式（启用的通知渠道）
     * <p>
     * 告警规则的「触达方式」从这里选，替代已下线的通知规则。
     *
     * @return 启用的通知渠道列表
     */
    @SaCheckPermission(value = { "workorder:alarmRule:query", "workorder:alarmRule:add", "workorder:alarmRule:update" },
        mode = SaMode.OR)
    @GetMapping("/listEnabledChannels")
    public R<List<NotifyChannelVo>> listEnabledChannels() {
        return R.ok(notifyChannelService.listEnabled());
    }

    /**
     * 修改规则启用状态
     *
     * @param id     规则ID
     * @param status 目标状态 0停用 1启用
     * @return 操作结果
     */
    @SaCheckPermission("workorder:alarmRule:update")
    @Log(title = "告警规则配置", operType = DictOperType.UPDATE)
    @PutMapping("/updateRuleStatus/{id}/{status}")
    public R<Void> updateRuleStatus(@PathVariable Long id, @PathVariable String status) {
        return alarmRuleService.updateStatus(id, status) > 0 ? R.ok() : R.fail();
    }
}
