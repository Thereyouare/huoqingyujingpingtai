package plus.ruoyi.business.algorithmgateway.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiAuthBo;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiDebugBo;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiOutputConfigBo;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiParamTreeBo;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiSampleBo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiAuthVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiDebugVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiOutputConfigVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiParamVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiPreviewVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.SampleTreeNodeVo;
import plus.ruoyi.business.algorithmgateway.service.IAiAuthService;
import plus.ruoyi.business.algorithmgateway.service.IAiOutputConfigService;
import plus.ruoyi.business.algorithmgateway.service.IAiParamService;
import plus.ruoyi.common.core.constant.I18nKeys;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.idempotent.annotation.RepeatSubmit;
import plus.ruoyi.common.log.annotation.Log;

import java.util.List;

/**
 * 算法仓 · 输入参数 / 鉴权 / 出参（v2 九接口）
 * <p>
 * 九个接口全部挂在「算法配置」这一个子资源下：参数树、鉴权、出参、样例解析、调试。
 * 它只服务算法目录页的三个页签，前端按 {@code /algorithmgateway/param} 统一调用；
 * 权限码沿用算法配置的 query/update/debug，避免再造一套菜单权限。
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/algorithmgateway/param")
public class AiParamController {

    private final IAiParamService aiParamService;
    private final IAiAuthService aiAuthService;
    private final IAiOutputConfigService aiOutputConfigService;

    /**
     * 查询参数树（平铺节点，前端按 parentId 组树）
     *
     * @param configId  算法主键
     * @param paramType 参数位置：1 body / 2 header / 3 query / 4 path / 5 form / 6 multipart / 7 cookie，默认 1
     * @return 平铺节点列表
     */
    @SaCheckPermission("fire:aiConfig:query")
    @GetMapping("/getParamTree/{configId}")
    public R<List<AiParamVo>> getParamTree(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long configId,
                                           @RequestParam(defaultValue = "1") String paramType) {
        return R.ok(aiParamService.getParamTree(configId, paramType));
    }

    /**
     * 整树保存输入参数
     * <p>
     * 整表替换：旧行物理清空、新行按提交顺序分配雪花 id 并重建 parent_id / node_level / param_key。
     *
     * @param bo 参数树提交对象
     * @return 成功
     */
    @SaCheckPermission("fire:aiConfig:update")
    @Log(title = "算法输入参数树", operType = DictOperType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/saveParamTree")
    public R<Void> saveParamTree(@Validated @RequestBody AiParamTreeBo bo) {
        aiParamService.saveParamTree(bo);
        return R.ok();
    }

    /**
     * 请求预演：只拼装、不发送
     *
     * @param bo 调试入参（configId + configEditTime）
     * @return 请求段视图
     */
    @SaCheckPermission("fire:aiConfig:query")
    @PostMapping("/previewRequest")
    public R<AiPreviewVo> previewRequest(@Validated @RequestBody AiDebugBo bo) {
        return R.ok(aiParamService.previewRequest(bo));
    }

    /**
     * 接口调试：上传一张图片，按库里已保存的配置真实调用一次
     *
     * @param bo 调试入参
     * @return 请求 / 响应 / 解析 / 结论四段
     */
    @SaCheckPermission("fire:aiConfig:debug")
    @Log(title = "算法接口调试", operType = DictOperType.OTHER, isSaveRequestData = false)
    @RepeatSubmit()
    @PostMapping("/debugInvoke")
    public R<AiDebugVo> debugInvoke(@Validated @RequestBody AiDebugBo bo) {
        return R.ok(aiParamService.debugInvoke(bo));
    }

    /**
     * 查询鉴权与传输配置
     *
     * @param configId 算法主键
     * @return 鉴权视图（未配置返回默认值）
     */
    @SaCheckPermission("fire:aiConfig:query")
    @GetMapping("/getAiAuth/{configId}")
    public R<AiAuthVo> getAiAuth(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long configId) {
        return R.ok(aiAuthService.getAuth(configId));
    }

    /**
     * 保存鉴权与传输配置
     *
     * @param bo 鉴权业务对象
     * @return 成功
     */
    @SaCheckPermission("fire:aiConfig:update")
    @Log(title = "算法鉴权与传输", operType = DictOperType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/updateAiAuth")
    public R<Void> updateAiAuth(@Validated @RequestBody AiAuthBo bo) {
        aiAuthService.saveAuth(bo);
        return R.ok();
    }

    /**
     * 查询出参配置（规则 + 样例）
     *
     * @param configId 算法主键
     * @return 出参配置视图
     */
    @SaCheckPermission("fire:aiConfig:query")
    @GetMapping("/getOutputConfig/{configId}")
    public R<AiOutputConfigVo> getOutputConfig(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long configId) {
        return R.ok(aiOutputConfigService.getOutputConfig(configId));
    }

    /**
     * 整批保存出参配置
     *
     * @param bo 出参配置
     * @return 成功
     */
    @SaCheckPermission("fire:aiConfig:update")
    @Log(title = "算法输出参数", operType = DictOperType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/saveOutputConfig")
    public R<Void> saveOutputConfig(@Validated @RequestBody AiOutputConfigBo bo) {
        aiOutputConfigService.saveOutputConfig(bo);
        return R.ok();
    }

    /**
     * 解析粘贴的样例 JSON，产出路径树（不发真实请求）
     *
     * @param bo 样例入参
     * @return 路径节点列表
     */
    @SaCheckPermission("fire:aiConfig:query")
    @PostMapping("/parseSample")
    public R<List<SampleTreeNodeVo>> parseSample(@Validated @RequestBody AiSampleBo bo) {
        return R.ok(aiParamService.parseSample(bo));
    }
}
