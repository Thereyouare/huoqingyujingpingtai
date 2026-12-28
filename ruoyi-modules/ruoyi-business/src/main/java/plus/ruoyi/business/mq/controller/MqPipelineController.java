package plus.ruoyi.business.mq.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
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
import plus.ruoyi.business.mq.domain.bo.MqPipelineBo;
import plus.ruoyi.business.mq.domain.bo.MqPipelineQueryBo;
import plus.ruoyi.business.mq.domain.vo.MqPipelineVo;
import plus.ruoyi.business.mq.service.IMqPipelineService;
import plus.ruoyi.common.core.constant.I18nKeys;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import plus.ruoyi.common.excel.utils.ExcelUtil;
import plus.ruoyi.common.idempotent.annotation.RepeatSubmit;
import plus.ruoyi.common.log.annotation.Log;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.List;

/**
 * 消息消费管道控制器。
 * <p>
 * 管道是消息中枢唯一的「配置面」：Topic、消费组、重试策略、积压阈值都在这里维护，
 * 因此增删改都做了唯一性校验，启停也单独走一个端点（不通过修改接口改状态，避免绕过唯一性校验）。
 *
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/mq/pipeline")
public class MqPipelineController {

    private final IMqPipelineService mqPipelineService;

    /**
     * 分页查询消费管道。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 分页数据
     */
    @SaCheckPermission("mq:pipeline:query")
    @GetMapping("/pageMqPipelines")
    public R<PageResult<MqPipelineVo>> pageMqPipelines(MqPipelineQueryBo bo, PageQuery pageQuery) {
        return R.ok(mqPipelineService.page(bo, pageQuery));
    }

    /**
     * 获取管道详情。
     *
     * @param id 管道ID
     * @return 管道信息
     */
    @SaCheckPermission("mq:pipeline:query")
    @GetMapping("/getMqPipeline/{id}")
    public R<MqPipelineVo> getMqPipeline(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.ok(mqPipelineService.get(id));
    }

    /**
     * 新增消费管道。
     *
     * @param bo 管道信息
     * @return 新管道ID
     */
    @SaCheckPermission("mq:pipeline:add")
    @Log(title = "消费管道", operType = DictOperType.INSERT)
    @RepeatSubmit()
    @PostMapping("/addMqPipeline")
    public R<Long> addMqPipeline(@Validated(AddGroup.class) @RequestBody MqPipelineBo bo) {
        return R.ok(mqPipelineService.add(bo));
    }

    /**
     * 修改消费管道。
     *
     * @param bo 管道信息
     * @return 操作结果
     */
    @SaCheckPermission("mq:pipeline:update")
    @Log(title = "消费管道", operType = DictOperType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/updateMqPipeline")
    public R<Void> updateMqPipeline(@Validated(EditGroup.class) @RequestBody MqPipelineBo bo) {
        return mqPipelineService.update(bo) > 0 ? R.ok() : R.fail();
    }

    /**
     * 批量删除消费管道（启用中的管道不允许删除）。
     *
     * @param ids 管道ID数组
     * @return 操作结果
     */
    @SaCheckPermission("mq:pipeline:delete")
    @Log(title = "消费管道", operType = DictOperType.DELETE)
    @DeleteMapping("/deleteMqPipelines/{ids}")
    public R<Void> deleteMqPipelines(@NotEmpty(message = "主键不能为空") @PathVariable Long[] ids) {
        return mqPipelineService.batchDelete(List.of(ids)) > 0 ? R.ok() : R.fail();
    }

    /**
     * 启停消费管道。
     *
     * @param id     管道ID
     * @param status 启用状态(0停用 1启用)
     * @return 操作结果
     */
    @SaCheckPermission("mq:pipeline:changeStatus")
    @Log(title = "消费管道", operType = DictOperType.UPDATE)
    @PutMapping("/changeMqPipelineStatus/{id}/{status}")
    public R<Void> changeMqPipelineStatus(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id,
        @PathVariable String status) {
        return mqPipelineService.changeStatus(id, status) > 0 ? R.ok() : R.fail();
    }

    /**
     * 导出消费管道。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数（导出固定按条件全量，不接受分页）
     * @param response  响应
     */
    @SaCheckPermission("mq:pipeline:export")
    @Log(title = "消费管道", operType = DictOperType.EXPORT)
    @PostMapping("/exportMqPipelines")
    public void exportMqPipelines(MqPipelineQueryBo bo, PageQuery pageQuery, HttpServletResponse response) {
        ExcelUtil.exportExcel(mqPipelineService.listForExport(bo), "消费管道", MqPipelineVo.class, response);
    }
}
