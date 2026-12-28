package plus.ruoyi.business.integrationlog.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import plus.ruoyi.business.integrationlog.domain.bo.IntegrationLogBo;
import plus.ruoyi.business.integrationlog.domain.vo.IntegrationLogVo;
import plus.ruoyi.business.integrationlog.domain.vo.IntegrationTrendVo;
import plus.ruoyi.business.integrationlog.domain.vo.IntegrationTypeStatVo;
import plus.ruoyi.business.integrationlog.service.IIntegrationLogService;
import plus.ruoyi.common.core.constant.I18nKeys;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.List;

/**
 * 对接日志管理
 *
 * @author fire
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/integration/integrationLog")
public class IntegrationLogController {

    private final IIntegrationLogService integrationLogService;

    /**
     * 分页查询对接日志。
     *
     * @param bo        查询条件（类型/状态/方向/时间范围等），字段均可为空
     * @param pageQuery 分页和排序参数
     * @return 日志分页数据
     */
    @SaCheckPermission("integration:log:query")
    @GetMapping("/pageIntegrationLogs")
    public R<PageResult<IntegrationLogVo>> pageIntegrationLogs(IntegrationLogBo bo, PageQuery pageQuery) {
        return R.ok(integrationLogService.page(bo, pageQuery));
    }

    /**
     * 获取对接日志详细信息。
     *
     * @param id 记录主键，不能为空
     * @return 日志详情
     */
    @SaCheckPermission("integration:log:query")
    @GetMapping("/getIntegrationLog/{id}")
    public R<IntegrationLogVo> getIntegrationLog(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.ok(integrationLogService.get(id));
    }

    /**
     * 接口状态监控-按类型聚合。
     *
     * @return 每类型一行统计（次数/成功率/平均耗时/连续失败/健康状态）
     */
    @SaCheckPermission("integration:log:query")
    @GetMapping("/monitor")
    public R<List<IntegrationTypeStatVo>> monitor() {
        return R.ok(integrationLogService.monitor());
    }

    /**
     * 接口状态监控-近N天按天按类型趋势。
     *
     * @param days 统计天数（1-90，默认7）
     * @return 天×类型聚合行
     */
    @SaCheckPermission("integration:log:query")
    @GetMapping("/trend")
    public R<List<IntegrationTrendVo>> trend(@RequestParam(required = false) Integer days) {
        return R.ok(integrationLogService.trend(days));
    }
}
