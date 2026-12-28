package plus.ruoyi.business.algorithmgateway.controller;

import java.util.List;

import lombok.RequiredArgsConstructor;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.*;
import cn.dev33.satoken.annotation.SaCheckPermission;
import plus.ruoyi.common.core.constant.I18nKeys;
import org.springframework.validation.annotation.Validated;
import plus.ruoyi.common.log.annotation.Log;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.common.excel.utils.ExcelUtil;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiCallLogVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiCallStatisticsVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiFailReasonStatVo;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiCallLogBo;
import plus.ruoyi.business.algorithmgateway.service.IAiCallLogService;
import org.springframework.web.bind.annotation.*;

/**
 * AI调用日志管理
 * <p>
 * 识别调用的明细与统计都在这里：按通道、时间、结果筛明细，按小时窗口拿成功率与耗时，
 * 按天拿趋势，按失败原因拿分布。日志只读，页面不提供手工修改入口。
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/fire/aiCallLog")
public class AiCallLogController {

    private final IAiCallLogService aiCallLogService;

    /**
     * 查询AI调用日志列表（支持按通道、时间、结果筛选）
     */
    @SaCheckPermission("fire:aiCallLog:query")
    @GetMapping("/pageAiCallLogs")
    public R<PageResult<AiCallLogVo>> pageAiCallLogs(AiCallLogBo bo, PageQuery pageQuery) {
        return R.ok(aiCallLogService.page(bo, pageQuery));
    }

    /**
     * 获取AI调用日志详细信息
     *
     * @param id 主键
     */
    @SaCheckPermission("fire:aiCallLog:query")
    @GetMapping("/getAiCallLog/{id}")
    public R<AiCallLogVo> getAiCallLog(@NotNull(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long id) {
        return R.ok(aiCallLogService.get(id));
    }

    /**
     * 删除AI调用日志
     *
     * @param ids 主键串
     */
    @SaCheckPermission("fire:aiCallLog:delete")
    @Log(title = "AI调用日志", operType = DictOperType.DELETE)
    @DeleteMapping("/deleteAiCallLogs/{ids}")
    public R<Void> deleteAiCallLogs(@NotEmpty(message = I18nKeys.Common.ID_REQUIRED) @PathVariable Long[] ids) {
        return R.status(aiCallLogService.batchDelete(List.of(ids)));
    }

    /**
     * 导出AI调用日志列表
     */
    @SaCheckPermission("fire:aiCallLog:export")
    @Log(title = "AI调用日志", operType = DictOperType.EXPORT)
    @PostMapping("/exportAiCallLogs")
    public void exportAiCallLogs(AiCallLogBo bo, PageQuery pageQuery, HttpServletResponse response) {
        PageResult<AiCallLogVo> pageResult = aiCallLogService.page(bo, pageQuery);
        ExcelUtil.exportExcel(pageResult.getRecords(), "AI调用日志", AiCallLogVo.class, response);
    }

    /**
     * 获取AI调用统计数据（API-M03-03，供运维监控展示）
     *
     * @param hours 统计时间范围（小时，默认24）
     */
    @SaCheckPermission("fire:aiCallLog:query")
    @GetMapping("/getAiCallStatistics")
    public R<AiCallStatisticsVo> getAiCallStatistics(@RequestParam(defaultValue = "24") Integer hours) {
        return R.ok(aiCallLogService.getStatistics(hours));
    }

    /**
     * 获取按天统计调用量（趋势图）
     *
     * @param days 天数（默认7）
     */
    @SaCheckPermission("fire:aiCallLog:query")
    @GetMapping("/getDailyAiCallStatistics")
    public R<List<java.util.Map<String, Object>>> getDailyAiCallStatistics(@RequestParam(defaultValue = "7") Integer days) {
        return R.ok(aiCallLogService.getDailyStatistics(days));
    }

    /**
     * 失败原因分布统计（超时 / 服务不可达 / 返回格式异常 / 其他异常）
     *
     * @param hours 统计时间范围（小时，默认24）
     */
    @SaCheckPermission("fire:aiCallLog:query")
    @GetMapping("/getFailReasonStatistics")
    public R<List<AiFailReasonStatVo>> getFailReasonStatistics(@RequestParam(defaultValue = "24") Integer hours) {
        return R.ok(aiCallLogService.getFailReasonStatistics(hours));
    }
}
