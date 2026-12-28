package plus.ruoyi.business.framestrategy.service;

import plus.ruoyi.business.framestrategy.domain.vo.FrameChannelHealthVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameFailReasonStatVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameObserveVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameStageCostVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameTrendVo;

import java.util.List;

/**
 * 抽帧运行观测服务
 * <p>
 * 观测页要回答三件事：跑得怎么样（成功率/失败率/复用率）、卡在哪一环（四段耗时）、谁在拖后腿（失败原因与通道健康度）。
 * 所有统计都按窗口取，窗口默认 24 小时，避免「历史累计」把最近的问题稀释掉。
 *
 */
public interface IFrameObserveService {

    /**
     * 运行总览
     * <p>
     * 成功率分母只算「已完成 + 已失败」，跳过不算失败——否则设备停用、间隔未到这些正常跳过
     * 会把成功率拉低到没法看，人也就不会再信这个数。
     *
     * @param hours 统计窗口（小时），为空按 24
     * @return 总览
     */
    FrameObserveVo getObserve(Integer hours);

    /**
     * 趋势（按小时或按天）
     * <p>
     * 观察「问题是什么时候变多的」：短期突发看按小时，多日缓慢恶化看按天。
     *
     * @param hours 统计窗口（小时）
     * @param type  hour / day
     * @return 趋势点
     */
    List<FrameTrendVo> getTrend(Integer hours, String type);

    /**
     * 通道健康度列表
     * <p>
     * 每台设备给出「正常 / 亚健康 / 异常」的结论，异常排在最前，
     * 让运维不用逐行比对就知道先看哪几台。
     *
     * @param hours 统计窗口（小时）
     * @return 列表
     */
    List<FrameChannelHealthVo> pageChannelHealth(Integer hours);

    /**
     * 四段耗时分析
     * <p>
     * 抓流、解码、编码、推送分开统计，用来判断慢在设备/网络还是慢在节点算力：
     * 抓流慢多半是网络或视频云，编码/推送慢多半是执行节点负载。
     *
     * @param hours 统计窗口（小时）
     * @return 列表
     */
    List<FrameStageCostVo> listStageCost(Integer hours);

    /**
     * 失败原因排行
     * <p>
     * 优先按调用日志区分「视频云取地址、拉流、抽帧、落盘、算法调用」哪一环失败，
     * 只有这个区分才能决定该找视频云、找网络还是找算法方。
     *
     * @param hours 统计窗口（小时）
     * @return 列表
     */
    List<FrameFailReasonStatVo> listFailReasonStats(Integer hours);

    /**
     * 导出通道健康度
     * <p>
     * 与页面同源同口径，保证导出表能直接拿去汇报。
     *
     * @param hours 统计窗口（小时）
     * @return 列表
     */
    List<FrameChannelHealthVo> exportObserve(Integer hours);
}
