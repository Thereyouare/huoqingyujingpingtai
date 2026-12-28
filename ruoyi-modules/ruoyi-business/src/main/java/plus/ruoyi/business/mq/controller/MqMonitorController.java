package plus.ruoyi.business.mq.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import plus.ruoyi.business.mq.domain.vo.MqProgressVo;
import plus.ruoyi.business.mq.domain.vo.MqQueueStatusVo;
import plus.ruoyi.business.mq.domain.vo.MqStatVo;
import plus.ruoyi.business.mq.domain.vo.MqTrendVo;
import plus.ruoyi.business.mq.service.IMqMonitorService;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.excel.utils.ExcelUtil;
import plus.ruoyi.common.log.annotation.Log;
import plus.ruoyi.common.mybatis.core.page.PageQuery;

import java.util.List;

/**
 * 消息中枢监控控制器（只读）。
 * <p>
 * 刻意不提供「重置消费位点」「批量重投」这类写操作：
 * 队列里传的是消息 id，改 Kafka 位点并不能改变库里任何一条消息的状态，
 * 排查时正确的动作是在消息明细里对单条消息做处置。
 *
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/mq/monitor")
public class MqMonitorController {

    private final IMqMonitorService mqMonitorService;

    /**
     * 顶部统计。
     *
     * @return 统计数据
     */
    @SaCheckPermission("mq:monitor:query")
    @GetMapping("/getMqStatistics")
    public R<MqStatVo> getMqStatistics() {
        return R.ok(mqMonitorService.getStatistics());
    }

    /**
     * 队列状态列表。
     *
     * @param minutes 统计窗口分钟数（5/15/60，为空按 5）
     * @return 每条启用管道的队列状态
     */
    @SaCheckPermission("mq:monitor:query")
    @GetMapping("/listQueueStatus")
    public R<List<MqQueueStatusVo>> listQueueStatus(@RequestParam(required = false) Integer minutes) {
        return R.ok(mqMonitorService.listQueueStatus(minutes));
    }

    /**
     * 生产/消费趋势。
     *
     * @param pipelineId 管道ID，为空统计全部启用管道
     * @param minutes    窗口分钟数，为空按 60
     * @return 时间桶数据
     */
    @SaCheckPermission("mq:monitor:query")
    @GetMapping("/getQueueTrend")
    public R<List<MqTrendVo>> getQueueTrend(@RequestParam(required = false) Long pipelineId,
        @RequestParam(required = false) Integer minutes) {
        return R.ok(mqMonitorService.getQueueTrend(pipelineId, minutes));
    }

    /**
     * 消费进度（只读）。
     *
     * @return 每条启用管道的进度
     */
    @SaCheckPermission("mq:monitor:query")
    @GetMapping("/listProgress")
    public R<List<MqProgressVo>> listProgress() {
        return R.ok(mqMonitorService.listProgress());
    }

    /**
     * 导出队列状态。
     * <p>
     * 队列状态表是「全部启用管道」的实时快照，没有分页与筛选条件，
     * 所以导出直接复用同一个窗口参数，不接 PageQuery。
     *
     * @param minutes  统计窗口分钟数
     * @param pageQuery 分页参数（框架导出端点固定签名，此处不参与查询）
     * @param response 响应
     */
    @SaCheckPermission("mq:monitor:export")
    @Log(title = "消息队列状态", operType = DictOperType.EXPORT)
    @PostMapping("/exportQueueStatus")
    public void exportQueueStatus(@RequestParam(required = false) Integer minutes, PageQuery pageQuery,
        HttpServletResponse response) {
        ExcelUtil.exportExcel(mqMonitorService.listQueueStatus(minutes), "消息队列状态", MqQueueStatusVo.class, response);
    }
}
