package plus.ruoyi.business.algorithmgateway.controller;

import java.util.List;

import lombok.RequiredArgsConstructor;
import jakarta.validation.constraints.*;
import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaMode;
import org.springframework.validation.annotation.Validated;
import plus.ruoyi.common.idempotent.annotation.RepeatSubmit;
import plus.ruoyi.common.core.constant.I18nKeys;
import plus.ruoyi.common.log.annotation.Log;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiResultBo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiResultVo;
import plus.ruoyi.business.algorithmgateway.service.IAiResultService;
import org.springframework.web.bind.annotation.*;

/**
 * 算法结果管理
 * <p>
 * 只维护「某算法会返回哪些结果编码」，不在此配置告警等级；
 * 结果与等级的对应关系在「火情告警 > 告警规则配置」里建立。
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/fire/algoResult")
public class AiResultController {

    private final IAiResultService aiResultService;

    /**
     * 分页查询算法结果
     */
    @SaCheckPermission("fire:algoResult:query")
    @GetMapping("/pageAlgoResults")
    public R<PageResult<AiResultVo>> pageAlgoResults(AiResultBo bo, PageQuery pageQuery) {
        return R.ok(aiResultService.page(bo, pageQuery));
    }

    /**
     * 获取算法结果详细信息
     *
     * @param id 主键
     */
    @SaCheckPermission("fire:algoResult:query")
    @GetMapping("/getAlgoResult/{id}")
    public R<AiResultVo> getAlgoResult(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.ok(aiResultService.get(id));
    }

    /**
     * 新增算法结果（同一算法下结果编码唯一）
     */
    @SaCheckPermission("fire:algoResult:add")
    @Log(title = "算法结果", operType = DictOperType.INSERT)
    @RepeatSubmit()
    @PostMapping("/addAlgoResult")
    public R<Long> addAlgoResult(@Validated(AddGroup.class) @RequestBody AiResultBo bo) {
        return R.ok(aiResultService.add(bo));
    }

    /**
     * 修改算法结果（编辑态不允许更换所属算法）
     */
    @SaCheckPermission("fire:algoResult:update")
    @Log(title = "算法结果", operType = DictOperType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/updateAlgoResult")
    public R<Void> updateAlgoResult(@Validated(EditGroup.class) @RequestBody AiResultBo bo) {
        return R.status(aiResultService.update(bo));
    }

    /**
     * 删除算法结果（被告警规则引用时拒绝）
     *
     * @param ids 主键串
     */
    @SaCheckPermission("fire:algoResult:delete")
    @Log(title = "算法结果", operType = DictOperType.DELETE)
    @DeleteMapping("/deleteAlgoResults/{ids}")
    public R<Void> deleteAlgoResults(@NotEmpty(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long[] ids) {
        return R.status(aiResultService.batchDelete(List.of(ids)));
    }

    /**
     * 启用/停用算法结果（停用不断链，已关联规则保留）
     *
     * @param id     主键
     * @param status 0停用 1启用
     */
    @SaCheckPermission("fire:algoResult:update")
    @Log(title = "算法结果", operType = DictOperType.UPDATE)
    @PutMapping("/changeAlgoResultStatus/{id}/{status}")
    public R<Void> changeAlgoResultStatus(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id,
                                          @NotNull(message = "状态不能为空") @PathVariable String status) {
        return R.status(aiResultService.changeStatus(id, status));
    }

    /**
     * 查询某算法下已启用的结果（告警规则「识别结果」下拉用）
     * <p>
     * 唯一调用方是告警规则页面，所以用 OR 放行告警规则的查询权限：
     * 只给 fire:algoResult:query 的话，能维护告警规则却没有算法结果读权限的角色，
     * 下拉会拿到 403 后静默变空，配规则时看不到任何可选项。
     *
     * @param algoId 算法ID
     */
    @SaCheckPermission(value = {"fire:algoResult:query", "workorder:alarmRule:query"}, mode = SaMode.OR)
    @GetMapping("/listEnabledResultsByAlgoId")
    public R<List<AiResultVo>> listEnabledResultsByAlgoId(
        @NotNull(message = "算法ID不能为空") @RequestParam Long algoId) {
        return R.ok(aiResultService.listEnabledByAlgoId(algoId));
    }

    /**
     * 统计某条结果被告警规则引用的次数
     *
     * @param id 主键
     */
    @SaCheckPermission("fire:algoResult:query")
    @GetMapping("/countResultReferences/{id}")
    public R<Long> countResultReferences(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.ok(aiResultService.countResultReferences(id));
    }
}
