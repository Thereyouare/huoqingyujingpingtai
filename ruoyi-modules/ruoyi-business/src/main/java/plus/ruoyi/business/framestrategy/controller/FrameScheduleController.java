package plus.ruoyi.business.framestrategy.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import plus.ruoyi.business.framestrategy.domain.bo.FrameScheduleParamBo;
import plus.ruoyi.business.framestrategy.domain.bo.FrameTaskQuery;
import plus.ruoyi.business.framestrategy.domain.vo.FrameScheduleParamVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameScheduleRoundVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiCallLogVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameStrategyDrillDownVo;
import plus.ruoyi.business.fire.frame.domain.FrameGrabRecordVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameTaskVo;
import plus.ruoyi.business.framestrategy.service.IFrameScheduleService;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.excel.utils.ExcelUtil;
import plus.ruoyi.common.log.annotation.Log;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.List;

/**
 * 定时任务调度（通道抽帧策略 > 定时任务调度）
 * <p>
 * 这一页是抽帧的「水龙头」：总开关关掉就一个任务都不发，但轮次记录照留，
 * 让人能看出「定时器在跑、业务开关是关的」，而不是以为系统坏了。
 *
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/frame/frameSchedule")
public class FrameScheduleController {

    private final IFrameScheduleService frameScheduleService;

    /**
     * 查询调度参数
     * <p>
     * 返回总开关、周期、保留策略以及推算出的上一轮/下一轮时间，页面据此显示「下次什么时候跑」。
     *
     * @return 调度参数
     */
    @SaCheckPermission("frame:frameSchedule:query")
    @GetMapping("/getScheduleParam")
    public R<FrameScheduleParamVo> getScheduleParam() {
        return R.ok(frameScheduleService.getScheduleParam());
    }

    /**
     * 保存调度参数
     * <p>
     * 只落总开关、周期、失败率阈值、保留项；保存后下一轮调度立即按新参数执行，不需要重启。
     *
     * @param bo 调度参数
     * @return 成功响应
     */
    @SaCheckPermission("frame:frameSchedule:run")
    @Log(title = "抽帧调度参数", operType = DictOperType.UPDATE)
    @PutMapping("/updateScheduleParam")
    public R<Void> updateScheduleParam(@Validated @RequestBody FrameScheduleParamBo bo) {
        frameScheduleService.updateScheduleParam(bo);
        return R.ok();
    }

    /**
     * 手动执行一轮（现场验证配置用，同样受总开关约束）
     * <p>
     * 手动触发只跳过「轮次间隔」判断，仍受总开关与分布式锁约束：多节点同时点只有一个真正执行，
     * 其余返回空表示被锁挡下。
     *
     * @return 本轮汇总，被锁挡下时为 null
     */
    @SaCheckPermission("frame:frameSchedule:run")
    @Log(title = "抽帧调度", operType = DictOperType.OTHER)
    @PutMapping("/runRound")
    public R<FrameScheduleRoundVo> runRound() {
        FrameScheduleRoundVo vo = frameScheduleService.runRound(true);
        if (vo == null) {
            return R.fail("上一轮调度还在执行中，请稍后重试");
        }
        return R.ok(vo);
    }

    /**
     * 分页查询轮次
     * <p>
     * 每轮一行，带本轮任务数、跳过数、跳过原因汇总与投递失败汇总。
     *
     * @param pageQuery 分页
     * @return 分页结果
     */
    @SaCheckPermission("frame:frameSchedule:query")
    @GetMapping("/pageRounds")
    public R<PageResult<FrameScheduleRoundVo>> pageRounds(PageQuery pageQuery) {
        return R.ok(frameScheduleService.pageRound(pageQuery));
    }

    /**
     * 最近 N 轮（趋势图）
     *
     * @param count 轮数，默认 24（约 12 分钟）
     * @return 轮次列表（时间正序）
     */
    @SaCheckPermission("frame:frameSchedule:query")
    @GetMapping("/listRecentRounds")
    public R<List<FrameScheduleRoundVo>> listRecentRounds(
        @RequestParam(value = "count", required = false, defaultValue = "24") Integer count) {
        return R.ok(frameScheduleService.listRecentRounds(count));
    }

    /**
     * 分页查询调度明细
     * <p>
     * 任务粒度，含跳过原因与投递失败原因，是回答「这台设备为什么这一轮没抽」的入口。
     *
     * @param query     查询条件
     * @param pageQuery 分页
     * @return 分页结果
     */
    @SaCheckPermission("frame:frameSchedule:query")
    @GetMapping("/pageTasks")
    public R<PageResult<FrameTaskVo>> pageTasks(FrameTaskQuery query, PageQuery pageQuery) {
        return R.ok(frameScheduleService.pageTask(query, pageQuery));
    }

    /**
     * 查询任务详情
     *
     * @param id 任务主键
     * @return 任务详情
     */
    @SaCheckPermission("frame:frameSchedule:query")
    @GetMapping("/getTask/{id}")
    public R<FrameTaskVo> getTask(@PathVariable("id") Long id) {
        return R.ok(frameScheduleService.getTask(id));
    }

    /**
     * 策略抽帧详情
     *
     * @param strategyId 策略主键
     * @param pageQuery 分页参数
     * @return 策略身份上下文 + 各状态任务数量 + 名下任务分页
     */
    @SaCheckPermission("frame:frameSchedule:query")
    @GetMapping("/getStrategyDrillDown")
    public R<FrameStrategyDrillDownVo> getStrategyDrillDown(
        @RequestParam("strategyId") Long strategyId, FrameTaskQuery taskQuery, PageQuery pageQuery) {
        return R.ok(frameScheduleService.getStrategyDrillDown(strategyId, taskQuery, pageQuery));
    }

    /**
     * 任务帧内容
     *
     * @param id 任务主键
     * @return 该任务按任务号聚合的帧记录（含图片引用、AI 结论与图片来源）
     */
    @SaCheckPermission("frame:frameSchedule:query")
    @GetMapping("/getTaskFrames/{id}")
    public R<List<FrameGrabRecordVo>> getTaskFrames(@PathVariable("id") Long id) {
        return R.ok(frameScheduleService.getTaskFrames(id));
    }

    /**
     * 任务 AI 调用记录
     * <p>
     * 每帧 × 每算法一条：算法名/调用时间/耗时/入参/出参齐全；图片按 grab_record_id 回溯帧记录。
     *
     */
    @SaCheckPermission("frame:frameSchedule:query")
    @GetMapping("/getTaskAiLogs/{id}")
    public R<List<AiCallLogVo>> getTaskAiLogs(@PathVariable("id") Long id) {
        return R.ok(frameScheduleService.getTaskAiLogs(id));
    }

    /**
     * 导出调度明细
     * <p>
     * 导出过滤后的全量任务，不受分页影响；数据量大时建议先在页面上收窄条件。
     *
     * @param query     查询条件
     * @param pageQuery 分页（导出时忽略）
     * @param response  HTTP 响应
     */
    @SaCheckPermission("frame:frameSchedule:export")
    @Log(title = "抽帧调度明细", operType = DictOperType.EXPORT)
    @PostMapping("/exportTasks")
    public void exportTasks(FrameTaskQuery query, PageQuery pageQuery, HttpServletResponse response) {
        List<FrameTaskVo> list = frameScheduleService.exportTask(query);
        ExcelUtil.exportExcel(list, "抽帧调度明细", FrameTaskVo.class, response);
    }
}
