package plus.ruoyi.business.framestrategy.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import plus.ruoyi.business.framestrategy.domain.vo.FrameChannelHealthVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameFailReasonStatVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameObserveVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameStageCostVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameTrendVo;
import plus.ruoyi.business.framestrategy.service.IFrameObserveService;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.excel.utils.ExcelUtil;
import plus.ruoyi.common.log.annotation.Log;

import java.util.List;

/**
 * 抽帧运行观测（通道抽帧策略 > 抽帧运行观测）
 * <p>
 * 三个页签共用同一个窗口参数 hours：运行总览、通道健康度、耗时分析。
 * 之所以把窗口做在接口上而不是写死 24 小时，是为了出问题时能立刻收窄到「最近 1 小时」看变化。
 *
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/frame/frameObserve")
public class FrameObserveController {

    private final IFrameObserveService frameObserveService;

    /**
     * 运行总览
     * <p>
     * 窗口内任务量、成功/失败/跳过数、成功率、加权平均耗时一次取齐，供页面顶部卡片与图表共用。
     *
     * @param hours 统计窗口（小时），默认 24
     * @return 总览
     */
    @SaCheckPermission("frame:frameObserve:query")
    @GetMapping("/getObserve")
    public R<FrameObserveVo> getObserve(@RequestParam(value = "hours", required = false, defaultValue = "24") Integer hours) {
        return R.ok(frameObserveService.getObserve(hours));
    }

    /**
     * 趋势（type: hour / day）
     * <p>
     * 按小时或按天分桶，用来看「问题是什么时候开始变多的」。
     *
     * @param hours 统计窗口（小时）
     * @param type  hour=按小时，day=按天
     * @return 趋势点
     */
    @SaCheckPermission("frame:frameObserve:query")
    @GetMapping("/getTrend")
    public R<List<FrameTrendVo>> getTrend(@RequestParam(value = "hours", required = false, defaultValue = "24") Integer hours,
                                          @RequestParam(value = "type", required = false, defaultValue = "hour") String type) {
        return R.ok(frameObserveService.getTrend(hours, type));
    }

    /**
     * 通道健康度
     * <p>
     * 每台设备一行给出正常/亚健康/异常的结论，异常排在前面，运维先看前几台即可。
     *
     * @param hours 统计窗口（小时）
     * @return 健康度列表
     */
    @SaCheckPermission("frame:frameObserve:query")
    @GetMapping("/pageChannelHealth")
    public R<List<FrameChannelHealthVo>> pageChannelHealth(
        @RequestParam(value = "hours", required = false, defaultValue = "24") Integer hours) {
        return R.ok(frameObserveService.pageChannelHealth(hours));
    }

    /**
     * 四段耗时分析
     * <p>
     * 抓流、解码、编码、推送分开统计，用来判断慢在设备网络还是慢在节点算力。
     *
     * @param hours 统计窗口（小时）
     * @return 各阶段耗时
     */
    @SaCheckPermission("frame:frameObserve:query")
    @GetMapping("/listStageCost")
    public R<List<FrameStageCostVo>> listStageCost(
        @RequestParam(value = "hours", required = false, defaultValue = "24") Integer hours) {
        return R.ok(frameObserveService.listStageCost(hours));
    }

    /**
     * 失败原因排行
     * <p>
     * 按调用环节区分失败来源（视频云取地址 / 拉流 / 抽帧 / 落盘 / 算法调用），决定该找哪一方处理。
     *
     * @param hours 统计窗口（小时）
     * @return 失败原因列表
     */
    @SaCheckPermission("frame:frameObserve:query")
    @GetMapping("/listFailReasonStats")
    public R<List<FrameFailReasonStatVo>> listFailReasonStats(
        @RequestParam(value = "hours", required = false, defaultValue = "24") Integer hours) {
        return R.ok(frameObserveService.listFailReasonStats(hours));
    }

    /**
     * 导出通道健康度
     * <p>
     * 导出内容与页面同源同口径，直接写入 Excel 响应流。
     *
     * @param hours    统计窗口（小时）
     * @param response HTTP 响应
     */
    @SaCheckPermission("frame:frameObserve:export")
    @Log(title = "抽帧运行观测", operType = DictOperType.EXPORT)
    @PostMapping("/exportObserve")
    public void exportObserve(@RequestParam(value = "hours", required = false, defaultValue = "24") Integer hours,
                              HttpServletResponse response) {
        List<FrameChannelHealthVo> list = frameObserveService.exportObserve(hours);
        ExcelUtil.exportExcel(list, "抽帧通道健康度", FrameChannelHealthVo.class, response);
    }
}
