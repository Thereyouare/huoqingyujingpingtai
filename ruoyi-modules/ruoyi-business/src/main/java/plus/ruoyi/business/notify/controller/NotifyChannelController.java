package plus.ruoyi.business.notify.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
import plus.ruoyi.business.notify.domain.bo.NotifyChannelBo;
import plus.ruoyi.business.notify.domain.vo.NotifyChannelVo;
import plus.ruoyi.business.notify.service.INotifyChannelService;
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
 * 通知渠道配置管理
 *
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/notify/notifyChannel")
public class NotifyChannelController {

    private final INotifyChannelService notifyChannelService;

    /**
     * 分页查询通知渠道。
     *
     * @param bo        查询条件，字段均可为空
     * @param pageQuery 分页和排序参数
     * @return 渠道分页数据
     */
    @SaCheckPermission("notify:channel:query")
    @GetMapping("/pageNotifyChannels")
    public R<PageResult<NotifyChannelVo>> pageNotifyChannels(NotifyChannelBo bo, PageQuery pageQuery) {
        return R.ok(notifyChannelService.page(bo, pageQuery));
    }

    /**
     * 查询全部启用渠道列表（历史接口，保留兼容）。
     *
     * @return 启用渠道列表
     */
    @SaCheckPermission("notify:channel:query")
    @GetMapping("/listEnabledChannels")
    public R<List<NotifyChannelVo>> listEnabledChannels() {
        return R.ok(notifyChannelService.listEnabled());
    }

    /**
     * 查询「启用且参数齐全」的渠道，供告警规则的触达方式下拉使用。
     * <p>
     * 这是对外的硬契约：参数不齐的渠道不出现，选了也发不出去的情况必须在这里挡住。
     *
     * @return 可用渠道列表（按降级顺序升序）
     */
    @SaCheckPermission("notify:channel:query")
    @GetMapping("/listAvailableChannels")
    public R<List<NotifyChannelVo>> listAvailableChannels() {
        return R.ok(notifyChannelService.listAvailableChannels());
    }

    /**
     * 获取通知渠道详细信息。
     *
     * @param id 渠道主键，不能为空
     * @return 渠道详情
     */
    @SaCheckPermission("notify:channel:query")
    @GetMapping("/getNotifyChannel/{id}")
    public R<NotifyChannelVo> getNotifyChannel(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.ok(notifyChannelService.get(id));
    }

    /**
     * 新增通知渠道。
     *
     * @param bo 渠道信息
     * @return 新增渠道主键
     */
    @SaCheckPermission("notify:channel:add")
    // 请求体里有凭证明文，绝不能进操作日志
    @Log(title = "通知渠道", operType = DictOperType.INSERT, isSaveRequestData = false)
    @RepeatSubmit
    @PostMapping("/addNotifyChannel")
    public R<Long> addNotifyChannel(@Validated(AddGroup.class) @RequestBody NotifyChannelBo bo) {
        return R.ok(notifyChannelService.add(bo));
    }

    /**
     * 修改通知渠道。
     *
     * @param bo 渠道信息，主键不能为空
     * @return 修改状态
     */
    @SaCheckPermission("notify:channel:update")
    // 同新增：凭证明文不进操作日志
    @Log(title = "通知渠道", operType = DictOperType.UPDATE, isSaveRequestData = false)
    @RepeatSubmit
    @PutMapping("/updateNotifyChannel")
    public R<Void> updateNotifyChannel(@Validated(EditGroup.class) @RequestBody NotifyChannelBo bo) {
        return R.status(notifyChannelService.update(bo) > 0);
    }

    /**
     * 批量删除通知渠道。
     *
     * @param ids 渠道主键数组，不能为空
     * @return 删除状态
     */
    @SaCheckPermission("notify:channel:delete")
    @Log(title = "通知渠道", operType = DictOperType.DELETE)
    @DeleteMapping("/deleteNotifyChannels/{ids}")
    public R<Void> deleteNotifyChannels(@NotEmpty(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long[] ids) {
        return R.status(notifyChannelService.batchDelete(List.of(ids)) > 0);
    }

    /**
     * 修改渠道状态（启用/禁用），禁用后不参与通知分发。
     *
     * @param id            渠道主键，不能为空
     * @param channelStatus 目标状态(0禁用 1启用)，不能为空
     * @return 修改状态
     */
    @SaCheckPermission("notify:channel:update")
    @Log(title = "通知渠道", operType = DictOperType.UPDATE)
    @PutMapping("/changeNotifyChannelStatus/{id}/{channelStatus}")
    public R<Void> changeNotifyChannelStatus(
        @NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id,
        @NotNull(message = "渠道状态不能为空") @Min(value = 0, message = "渠道状态值不正确")
        @Max(value = 1, message = "渠道状态值不正确") @PathVariable Integer channelStatus) {
        return R.status(notifyChannelService.changeStatus(id, channelStatus) > 0);
    }

    /**
     * 渠道连通性测试：校验参数齐全度，并向当前操作人真实发一条测试通知。
     *
     * @param id 渠道主键，不能为空
     * @return 测试结果说明
     */
    @SaCheckPermission("notify:channel:test")
    @Log(title = "通知渠道连通测试", operType = DictOperType.OTHER)
    @PostMapping("/testNotifyChannel/{id}")
    public R<String> testNotifyChannel(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.ok("测试通过", notifyChannelService.testChannel(id));
    }
}
