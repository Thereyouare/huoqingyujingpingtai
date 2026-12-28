package plus.ruoyi.business.workorder.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import plus.ruoyi.business.workorder.domain.vo.AlarmGroupStatisticsVo;
import plus.ruoyi.business.workorder.domain.vo.AlarmOverallStatisticsVo;
import plus.ruoyi.business.workorder.domain.vo.AlarmTrendVo;
import plus.ruoyi.business.workorder.service.IAlarmStatService;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.excel.utils.ExcelUtil;
import plus.ruoyi.common.log.annotation.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * 告警统计控制器（火情告警 > 告警统计）
 * <p>
 * 口径固定：只统计正式告警（抑制记录不参与）；闭环率、误报率的分母是「已复核」。
 *
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/workorder/alarmStat")
public class AlarmStatController {

    private final IAlarmStatService alarmStatService;

    /**
     * 按设备分组统计告警处理情况
     *
     * @param days 统计最近多少天，不传默认 30
     * @return 每个分组一行；未归属分组的告警会以 excluded=true 的单行返回
     */
    @SaCheckPermission("workorder:alarmStat:query")
    @GetMapping("/getGroupStatistics")
    public R<List<AlarmGroupStatisticsVo>> getGroupStatistics(@RequestParam(required = false) Integer days) {
        return R.ok(alarmStatService.getGroupStatistics(days));
    }

    /**
     * 总体统计（顶部指标卡）
     *
     * @param days 统计最近多少天，不传默认 30
     * @return 总体统计结果
     */
    @SaCheckPermission("workorder:alarmStat:query")
    @GetMapping("/getOverallStatistics")
    public R<AlarmOverallStatisticsVo> getOverallStatistics(@RequestParam(required = false) Integer days) {
        return R.ok(alarmStatService.getOverallStatistics(days));
    }

    /**
     * 按天统计告警趋势
     *
     * @param days 统计最近多少天，不传默认 30
     * @return 每天一行，按日期升序
     */
    @SaCheckPermission("workorder:alarmStat:query")
    @GetMapping("/getAlarmTrend")
    public R<List<AlarmTrendVo>> getAlarmTrend(@RequestParam(required = false) Integer days) {
        return R.ok(alarmStatService.getAlarmTrend(days));
    }

    /**
     * 导出分组统计数据
     *
     * @param days     统计最近多少天
     * @param response 响应对象
     */
    @SaCheckPermission("workorder:alarmStat:export")
    @Log(title = "告警统计", operType = DictOperType.EXPORT)
    @PostMapping("/exportGroupStatistics")
    public void exportGroupStatistics(@RequestParam(required = false) Integer days,
                                      HttpServletResponse response) {
        // 「未归属分组」的汇总行不属于任何分组，导出时排除，避免被当成一个真实分组
        List<AlarmGroupStatisticsVo> list = new ArrayList<>();
        for (AlarmGroupStatisticsVo row : alarmStatService.getGroupStatistics(days)) {
            if (!Boolean.TRUE.equals(row.getExcluded())) {
                list.add(row);
            }
        }
        ExcelUtil.exportExcel(list, "告警统计", AlarmGroupStatisticsVo.class, response);
    }
}
