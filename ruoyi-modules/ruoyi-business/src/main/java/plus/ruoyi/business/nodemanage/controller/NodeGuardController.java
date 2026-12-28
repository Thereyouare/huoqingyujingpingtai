package plus.ruoyi.business.nodemanage.controller;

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
import plus.ruoyi.business.nodemanage.domain.bo.NodeGuardPolicyBo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeGuardPolicyVo;
import plus.ruoyi.business.nodemanage.service.INodeGuardService;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import plus.ruoyi.common.excel.utils.ExcelUtil;
import plus.ruoyi.common.idempotent.annotation.RepeatSubmit;
import plus.ruoyi.common.log.annotation.Log;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 节点过载保护策略
 * <p>
 * 只做「自保」：超阈值先告警、连续 N 轮才熔断，熔断期间节点不领任务。
 * 同一生效范围只允许一条启用策略，这个约束在服务层校验。
 *
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/node/guard")
public class NodeGuardController {

    private final INodeGuardService nodeGuardService;

    /**
     * 分页查询策略
     *
     * @param bo        查询参数
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    @SaCheckPermission("node:guard:query")
    @GetMapping("/pageNodeGuardPolicies")
    public R<PageResult<NodeGuardPolicyVo>> pageNodeGuardPolicies(NodeGuardPolicyBo bo, PageQuery pageQuery) {
        return R.ok(nodeGuardService.page(bo, pageQuery));
    }

    /**
     * 查询策略详情
     *
     * @param id 策略ID
     * @return 策略信息
     */
    @SaCheckPermission("node:guard:query")
    @GetMapping("/getNodeGuardPolicy/{id}")
    public R<NodeGuardPolicyVo> getNodeGuardPolicy(@PathVariable Long id) {
        return R.ok(nodeGuardService.get(id));
    }

    /**
     * 新增策略
     *
     * @param bo 策略信息
     * @return 新增的策略ID
     */
    @SaCheckPermission("node:guard:add")
    @Log(title = "节点过载保护", operType = DictOperType.INSERT)
    @RepeatSubmit()
    @PostMapping("/addNodeGuardPolicy")
    public R<Long> addNodeGuardPolicy(@Validated(AddGroup.class) @RequestBody NodeGuardPolicyBo bo) {
        return R.ok(nodeGuardService.add(bo));
    }

    /**
     * 修改策略
     *
     * @param bo 策略信息
     * @return 操作结果
     */
    @SaCheckPermission("node:guard:update")
    @Log(title = "节点过载保护", operType = DictOperType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/updateNodeGuardPolicy")
    public R<Void> updateNodeGuardPolicy(@Validated(EditGroup.class) @RequestBody NodeGuardPolicyBo bo) {
        return nodeGuardService.update(bo) > 0 ? R.ok() : R.fail();
    }

    /**
     * 批量删除策略
     *
     * @param ids 策略ID集合
     * @return 操作结果
     */
    @SaCheckPermission("node:guard:delete")
    @Log(title = "节点过载保护", operType = DictOperType.DELETE)
    @DeleteMapping("/deleteNodeGuardPolicies/{ids}")
    public R<Void> deleteNodeGuardPolicies(@NotEmpty(message = "主键不能为空") @PathVariable Long[] ids) {
        return nodeGuardService.batchDelete(List.of(ids)) > 0 ? R.ok() : R.fail();
    }

    /**
     * 启用/停用策略
     *
     * @param id     策略ID
     * @param status 1启用 0停用
     * @return 操作结果
     */
    @SaCheckPermission("node:guard:update")
    @Log(title = "节点过载保护", operType = DictOperType.UPDATE)
    @PutMapping("/changeNodeGuardStatus/{id}/{status}")
    public R<Void> changeNodeGuardStatus(@PathVariable Long id, @PathVariable String status) {
        return nodeGuardService.changeStatus(id, status) > 0 ? R.ok() : R.fail();
    }

    /**
     * 手动把当前阈值下发到所有节点（排查用）
     * <p>
     * 过载判定由执行端按收到的阈值自行完成，控制面只负责下发，不判定熔断；
     * 所以这个接口的语义是「立即下发一遍阈值」——改了策略想马上生效、又不想等巡检那一分钟时点它。
     *
     * @return 本次实际下发的节点数
     */
    @SaCheckPermission("node:guard:update")
    @Log(title = "节点过载阈值下发", operType = DictOperType.UPDATE)
    @PutMapping("/triggerNodeGuardJudge")
    public R<Integer> triggerNodeGuardJudge() {
        return R.ok(nodeGuardService.pushChangedPolicies());
    }

    /**
     * 查询可关联的策略选项（节点登记页的下拉用）
     * <p>
     * 过载保护策略是「节点关联策略」：策略自身不带生效范围，由节点登记时选定一条，
     * 所以节点表单需要这个轻量列表（只含启用中的策略）。
     *
     * @return 启用中的策略列表
     */
    @SaCheckPermission("node:node:query")
    @GetMapping("/listNodeGuardOptions")
    public R<List<NodeGuardPolicyVo>> listNodeGuardOptions() {
        return R.ok(nodeGuardService.listOptions());
    }

    /**
     * 导出策略列表
     *
     * @param bo        查询参数
     * @param pageQuery 分页参数（导出时前端会传 pageSize=MAX）
     * @param response  响应
     */
    @SaCheckPermission("node:guard:query")
    @Log(title = "节点过载保护", operType = DictOperType.EXPORT)
    @PostMapping("/exportNodeGuardPolicies")
    public void exportNodeGuardPolicies(NodeGuardPolicyBo bo, PageQuery pageQuery, HttpServletResponse response) {
        List<NodeGuardPolicyVo> list = nodeGuardService.page(bo, pageQuery).getRecords();
        ExcelUtil.exportExcel(list, "过载保护策略", NodeGuardPolicyVo.class, response);
    }
}
