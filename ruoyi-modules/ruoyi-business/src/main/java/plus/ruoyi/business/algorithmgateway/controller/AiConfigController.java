package plus.ruoyi.business.algorithmgateway.controller;

import java.util.List;

import lombok.RequiredArgsConstructor;
import jakarta.validation.constraints.*;
import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaIgnore;
import plus.ruoyi.common.core.constant.I18nKeys;
import org.springframework.validation.annotation.Validated;
import plus.ruoyi.common.idempotent.annotation.RepeatSubmit;
import plus.ruoyi.common.ratelimiter.annotation.RateLimiter;
import plus.ruoyi.common.ratelimiter.enums.LimitType;
import plus.ruoyi.common.log.annotation.Log;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiConfigVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AlgoOptionVo;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiConfigBo;
import plus.ruoyi.business.algorithmgateway.service.IAiConfigService;
import org.springframework.web.bind.annotation.*;

/**
 * 算法目录管理（对外沿用「AI接口配置」的路径与权限标识）
 * <p>
 * 负责算法版本的增删改查、启停与连通性自测。启用/停用是识别链路的开关：
 * 停用后执行端取不到该算法，因此被抽帧策略引用时会拒绝停用。
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/fire/aiConfig")
public class AiConfigController {

    private final IAiConfigService aiConfigService;

    /**
     * 查询AI接口配置列表
     */
    @SaCheckPermission("fire:aiConfig:query")
    @GetMapping("/pageAiConfigs")
    public R<PageResult<AiConfigVo>> pageAiConfigs(AiConfigBo bo, PageQuery pageQuery) {
        return R.ok(aiConfigService.page(bo, pageQuery));
    }

    /**
     * 获取AI接口配置详细信息
     *
     * @param id 主键
     */
    @SaCheckPermission("fire:aiConfig:query")
    @GetMapping("/getAiConfig/{id}")
    public R<AiConfigVo> getAiConfig(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.ok(aiConfigService.get(id));
    }

    /**
     * 新增AI接口配置
     */
    @SaCheckPermission("fire:aiConfig:add")
    @Log(title = "AI接口配置", operType = DictOperType.INSERT)
    @RepeatSubmit()
    @PostMapping("/addAiConfig")
    public R<Long> addAiConfig(@Validated(AddGroup.class) @RequestBody AiConfigBo bo) {
        return R.ok(aiConfigService.add(bo));
    }

    /**
     * 修改AI接口配置
     */
    @SaCheckPermission("fire:aiConfig:update")
    @Log(title = "AI接口配置", operType = DictOperType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/updateAiConfig")
    public R<Void> updateAiConfig(@Validated(EditGroup.class) @RequestBody AiConfigBo bo) {
        return R.status(aiConfigService.update(bo));
    }

    /**
     * 删除AI接口配置
     *
     * @param ids 主键串
     */
    @SaCheckPermission("fire:aiConfig:delete")
    @Log(title = "AI接口配置", operType = DictOperType.DELETE)
    @DeleteMapping("/deleteAiConfigs/{ids}")
    public R<Void> deleteAiConfigs(@NotEmpty(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long[] ids) {
        return R.status(aiConfigService.batchDelete(List.of(ids)));
    }

    /**
     * 启用算法（同名算法下其它版本自动停用，保证「算法名称 → 告警规则」唯一指向）
     *
     * @param id 主键
     */
    @SaCheckPermission("fire:aiConfig:update")
    @Log(title = "算法目录", operType = DictOperType.UPDATE)
    @PutMapping("/enableAiConfig/{id}")
    public R<Void> enableAiConfig(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.status(aiConfigService.enable(id));
    }

    /**
     * 停用算法（被通道抽帧策略引用时拒绝）
     *
     * @param id 主键
     */
    @SaCheckPermission("fire:aiConfig:update")
    @Log(title = "算法目录", operType = DictOperType.UPDATE)
    @PutMapping("/disableAiConfig/{id}")
    public R<Void> disableAiConfig(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.status(aiConfigService.disable(id));
    }

    /**
     * 测试AI接口连接
     * <p>
     * 免密访问：@SaIgnore 跳过登录/权限校验，便于联调工具直接验证平台连通性；
     * 因匿名可调用且会触发外部AI请求，加 IP 限流防护。
     * 只验证地址可达与鉴权头是否被接受，不验证识别效果。
     *
     * @param id 主键
     */
    @SaIgnore
    @RateLimiter(time = 60, count = 10, limitType = LimitType.IP)
    @Log(title = "AI接口配置", operType = DictOperType.OTHER)
    @GetMapping("/testAiConfig/{id}")
    public R<String> testAiConfig(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.ok(null, aiConfigService.testConnection(id));
    }

    /**
     * 获取AI配置选项列表（下拉选择场景，含停用项）
     */
    @SaCheckPermission("fire:aiConfig:query")
    @GetMapping("/optionAiConfigs")
    public R<List<AiConfigVo>> optionAiConfigs() {
        return R.ok(aiConfigService.listForOption());
    }

    /**
     * 获取可用算法下拉（只含启用中的算法）
     * <p>
     * 抽帧策略与告警规则按算法ID关联，value 就是算法ID。
     */
    @SaCheckPermission("fire:aiConfig:query")
    @GetMapping("/listAlgoOptions")
    public R<List<AlgoOptionVo>> listAlgoOptions() {
        return R.ok(aiConfigService.listAlgoOptions());
    }

    /**
     * 统计算法被通道抽帧策略引用的次数
     *
     * @param id 主键
     */
    @SaCheckPermission("fire:aiConfig:query")
    @GetMapping("/countAlgoReferences/{id}")
    public R<Long> countAlgoReferences(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.ok(aiConfigService.countReferences(id));
    }
}
