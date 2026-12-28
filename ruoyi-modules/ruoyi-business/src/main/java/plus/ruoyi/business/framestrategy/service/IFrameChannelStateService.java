package plus.ruoyi.business.framestrategy.service;

import plus.ruoyi.business.framestrategy.domain.FrameChannelState;

import java.util.List;

/**
 * 抽帧通道运行态服务
 * <p>
 * 只管「这台设备现在能不能抽、上次抽成什么样」，不参与策略解析：
 * 阈值由调用方从策略里取好再传进来，避免这里反向依赖策略服务形成循环。
 *
 */
public interface IFrameChannelStateService {

    /**
     * 取运行态，没有就按设备信息新建一条（设备新增、首轮调度都会走这里）
     * <p>
     * 新建的一定是「正常」态且连续失败为 0——设备第一次被调度时没有失败历史，
     * 若建成别的状态，会出现「设备刚接入就显示停用」的错觉。
     *
     * @param deviceId   设备主键
     * @param deviceCode 设备编码
     * @param deviceName 设备名称
     * @return 运行态（一定非空）
     */
    FrameChannelState getOrCreate(Long deviceId, String deviceCode, String deviceName);

    /**
     * 记录一次成功
     * <p>
     * 成功意味着设备可用：清零连续失败计数，并把「异常暂停」恢复为正常，
     * 避免每台设备故障恢复后都要人工点一次恢复。人工停用状态不受影响，只有人工恢复能解除。
     *
     * @param deviceId 设备主键
     * @param taskNo   任务号
     * @param result   结果摘要
     */
    void writeSuccess(Long deviceId, String taskNo, String result);

    /**
     * 记录一次失败
     * <p>
     * 只累加连续失败计数，达到阈值才转「异常暂停」——单次失败多是网络抖动，
     * 立刻停设备会让偶发问题放大成大面积停抽。
     *
     * @param deviceId      设备主键
     * @param taskNo        任务号
     * @param failReason    失败原因
     * @param pauseAfterFail 连续失败阈值（来自策略）
     */
    void writeFailure(Long deviceId, String taskNo, String failReason, Integer pauseAfterFail);

    /**
     * 清空连续失败计数（不动运行状态）
     * <p>
     * 用于「故障看起来修好了但仍想先观察」：把计数清零，下次失败重新从 1 开始数，
     * 不至于带着旧账立刻再次触发自动暂停。
     *
     * @param deviceId 设备主键
     * @return 影响行数
     */
    int resetContinuousFail(Long deviceId);

    /**
     * 手动停用
     * <p>
     * 停用后调度第一道闸门就跳过该设备，是「临时让某台设备停止抽帧」最快的手段；
     * 已经发出去的任务仍会执行完，这里不追回。
     *
     * @param deviceId 设备主键
     * @param reason   停用原因
     * @return 影响行数
     */
    int stop(Long deviceId, String reason);

    /**
     * 恢复正常
     * <p>
     * 唯一能解除「手动停用」的操作，同时清零连续失败计数，
     * 否则恢复后第一次失败就会带着历史计数再次自动暂停。
     *
     * @param deviceId 设备主键
     * @return 影响行数
     */
    int resume(Long deviceId);

    /**
     * 批量停用
     * <p>
     * 逐台处理以保留各自的停用原因，个别设备不存在不影响整批。
     *
     * @param deviceIds 设备主键集合
     * @param reason    停用原因
     * @return 影响行数
     */
    int batchStop(List<Long> deviceIds, String reason);

    /**
     * 批量恢复
     * <p>
     * 跳过从未抽过帧（没有运行态行）的设备，不因个别设备中断整批。
     *
     * @param deviceIds 设备主键集合
     * @return 影响行数
     */
    int batchResume(List<Long> deviceIds);
}
