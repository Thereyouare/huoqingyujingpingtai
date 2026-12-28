package plus.ruoyi.business.framestrategy.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import plus.ruoyi.business.framestrategy.domain.bo.FrameStrategyBo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameOverviewSummaryVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameOverviewVo;
import plus.ruoyi.business.framestrategy.service.IFrameOverviewService;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.excel.utils.ExcelUtil;
import plus.ruoyi.common.log.annotation.Log;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.List;

/**
 * 抽帧策略总览（通道抽帧策略 > 抽帧策略总览）
 * <p>
 * 一屏回答「哪台设备按哪条策略跑、有没有被暂停」，
 * 没配策略的设备会显示「回落全局默认」，而不是从列表里消失。
 *
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/frame/frameOverview")
public class FrameOverviewController {

    private final IFrameOverviewService frameOverviewService;

    /**
     * 分页查询设备生效策略
     * <p>
     * 一行一台设备，没配策略的设备也会出现并显示「回落全局默认」，不会从列表里消失。
     *
     * @param bo        查询条件
     * @param pageQuery 分页
     * @return 分页结果
     */
    @SaCheckPermission("frame:frameOverview:query")
    @GetMapping("/pageOverview")
    public R<PageResult<FrameOverviewVo>> pageOverview(FrameStrategyBo bo, PageQuery pageQuery) {
        return R.ok(frameOverviewService.pageOverview(bo, pageQuery));
    }

    /**
     * 顶部统计卡
     * <p>
     * 设备总数、已配置策略数、回落全局默认数、异常暂停数，与列表同一份数据数出来。
     *
     * @return 统计
     */
    @SaCheckPermission("frame:frameOverview:query")
    @GetMapping("/getSummary")
    public R<FrameOverviewSummaryVo> getSummary() {
        return R.ok(frameOverviewService.getSummary());
    }

    /**
     * 导出总览
     * <p>
     * 导出过滤后的全量数据，不受分页影响。
     *
     * @param bo       查询条件
     * @param pageQuery 分页（导出时忽略）
     * @param response HTTP 响应
     */
    @SaCheckPermission("frame:frameOverview:export")
    @Log(title = "抽帧策略总览", operType = DictOperType.EXPORT)
    @PostMapping("/exportOverview")
    public void exportOverview(FrameStrategyBo bo, PageQuery pageQuery, HttpServletResponse response) {
        List<FrameOverviewVo> list = frameOverviewService.exportOverview(bo);
        ExcelUtil.exportExcel(list, "抽帧策略总览", FrameOverviewVo.class, response);
    }
}
