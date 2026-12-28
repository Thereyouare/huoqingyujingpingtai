package plus.ruoyi.business.framestrategy.service.impl;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.framestrategy.dao.IFrameChannelStateDao;
import plus.ruoyi.business.framestrategy.domain.FrameChannelState;
import plus.ruoyi.business.framestrategy.enums.FrameRunStatusEnum;
import plus.ruoyi.business.framestrategy.service.IFrameChannelStateService;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.DateUtils;

import java.util.Date;
import java.util.List;

/**
 * 抽帧通道运行态服务实现
 * <p>
 * 通道运行态是一台设备「现在还能不能抽」的唯一开关，调度每轮读它，任务回写成功后写它。
 * 三个字段决定行为：运行状态（正常 / 异常暂停 / 人工停用）、连续失败次数、暂停原因。
 * <p>
 * 两条规则贯穿本类：
 * 1) 失败只加计数，连续失败达到策略阈值才自动暂停；成功一次直接清零并恢复正常，
 *    因为「能抽到帧」本身就是设备已恢复的证据，不需要人工再点一次恢复；
 * 2) 人工停用是最高优先级，除人工恢复外任何写成功/写失败都不会把它改回正常——
 *    否则运维刚停用的设备会被一条迟到的成功回写偷偷打开。
 *
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FrameChannelStateServiceImpl implements IFrameChannelStateService {

    /**
     * 结果摘要最大长度（last_result 列 500，但页面只展示一行）
     */
    private static final int RESULT_MAX_LENGTH = 200;

    /**
     * 暂停原因最大长度
     */
    private static final int REASON_MAX_LENGTH = 255;

    private final IFrameChannelStateDao channelStateDao;

    /**
     * 取设备的运行态，没有就建一条正常态
     * <p>
     * 运行态行是「懒创建」的：设备刚接入、还没抽过帧时表里没有这一行，
     * 调度和回写都要用，所以第一次访问时按正常态补一条，避免各处各写一套初始化逻辑。
     *
     * @param deviceId   设备主键（必填）
     * @param deviceCode 设备编码（新行用于冗余展示）
     * @param deviceName 设备名称（新行用于冗余展示）
     * @return 运行态行（一定非空）
     * @throws ServiceException 设备主键为空
     */
    @Override
    public FrameChannelState getOrCreate(Long deviceId, String deviceCode, String deviceName) {
        if (deviceId == null) {
            throw ServiceException.of("设备主键不能为空");
        }
        FrameChannelState state = channelStateDao.getByDeviceId(deviceId);
        if (state != null) {
            // 已有运行态：直接复用，连续失败计数与运行状态原样保留
            return state;
        }
        // 无运行态 = 设备首次被调度：按「正常态 + 零失败」懒创建，初始化逻辑只收敛在这一处
        FrameChannelState fresh = new FrameChannelState();
        fresh.setDeviceId(deviceId);
        fresh.setDeviceCode(deviceCode);
        fresh.setDeviceName(deviceName);
        fresh.setContinuousFail(0);
        fresh.setRunStatus(FrameRunStatusEnum.NORMAL.getCode());
        channelStateDao.save(fresh);
        return fresh;
    }

    /**
     * 记录一次抽帧成功
     * <p>
     * 抽帧成功是设备已恢复的证据，所以这里无条件清零连续失败次数并恢复为正常态——
     * 包括之前被自动暂停的设备，不需要人工再点恢复。
     * 唯一例外是人工停用：人工停用的设备仍会执行任务并回写成功（停用只拦调度，不拦已投递的任务），
     * 若在这里把它改回正常，运维刚停的设备会被一条迟到的成功回写偷偷打开。
     *
     * @param deviceId 设备主键
     * @param taskNo   本次任务号
     * @param result   结果摘要（超长截断）
     */
    @Override
    public void writeSuccess(Long deviceId, String taskNo, String result) {
        FrameChannelState state = getOrCreate(deviceId, null, null);
        FrameChannelState update = new FrameChannelState();
        update.setId(state.getId());
        update.setLastTaskNo(taskNo);
        update.setLastGrabTime(DateUtils.getNowDate());
        update.setLastResult(StrUtil.subPre(StrUtil.blankToDefault(result, "抽帧成功"), RESULT_MAX_LENGTH));
        // 成功即恢复：清零并回正常，唯一例外是人工停用——停用只拦调度、不拦已投递任务的回写，这里不能把它偷偷打开
        if (!FrameRunStatusEnum.MANUAL_STOP.getCode().equals(state.getRunStatus())) {
            update.setContinuousFail(0);
            update.setRunStatus(FrameRunStatusEnum.NORMAL.getCode());
            update.setPauseReason("");
        }
        channelStateDao.updateById(update);
    }

    /**
     * 记录一次抽帧失败
     * <p>
     * 失败只累加连续失败次数，不立刻停设备：连续失败达到策略的「异常暂停阈值」才置为异常暂停，
     * 阈值没配或配错时按 5 次兜底。单次失败（网络抖动、偶发超时）不该让一台设备停下来。
     * 触发自动暂停时把「连续几次、最后一次原因」写进暂停原因，运维看这一行就知道为什么停了。
     *
     * @param deviceId       设备主键
     * @param taskNo         本次任务号
     * @param failReason     失败原因
     * @param pauseAfterFail 异常暂停阈值（任务快照里的策略值）
     */
    @Override
    public void writeFailure(Long deviceId, String taskNo, String failReason, Integer pauseAfterFail) {
        FrameChannelState state = getOrCreate(deviceId, null, null);
        // 失败只累加计数、不立即停：先看这一串失败是否已攒到阈值
        int continuousFail = (state.getContinuousFail() == null ? 0 : state.getContinuousFail()) + 1;
        // 阈值来自任务快照里的策略值；没配或配错时兜底 5 次，避免脏阈值让设备永远不暂停
        int threshold = pauseAfterFail == null || pauseAfterFail <= 0 ? 5 : pauseAfterFail;

        FrameChannelState update = new FrameChannelState();
        update.setId(state.getId());
        update.setLastTaskNo(taskNo);
        update.setLastGrabTime(DateUtils.getNowDate());
        update.setLastResult(StrUtil.subPre(StrUtil.blankToDefault(failReason, "抽帧失败"), RESULT_MAX_LENGTH));
        update.setContinuousFail(continuousFail);
        // 达到阈值才置「异常暂停」；人工停用同样不被自动改写（见方法注释）
        if (continuousFail >= threshold && !FrameRunStatusEnum.MANUAL_STOP.getCode().equals(state.getRunStatus())) {
            update.setRunStatus(FrameRunStatusEnum.ABNORMAL_PAUSE.getCode());
            update.setPauseReason(StrUtil.subPre(
                "连续" + continuousFail + "次抽帧失败：" + StrUtil.blankToDefault(failReason, "未知原因"),
                REASON_MAX_LENGTH));
            log.warn("设备抽帧自动暂停: deviceId={} 连续失败={}次 reason={}", deviceId, continuousFail, failReason);
        }
        channelStateDao.updateById(update);
    }

    /**
     * 清零连续失败次数（不动运行状态）
     * <p>
     * 用于「设备恢复但仍需保持当前状态」的场景：任务里出现过一次成功帧但整体判失败、
     * 或人工确认故障已修复但仍想先观察。没有运行态行时直接返回 0，不为此新建一条。
     *
     * @param deviceId 设备主键
     * @return 影响行数
     */
    @Override
    public int resetContinuousFail(Long deviceId) {
        FrameChannelState state = channelStateDao.getByDeviceId(deviceId);
        if (state == null) {
            // 没有运行态行就不新建：重置只对已存在的行有意义
            return 0;
        }
        FrameChannelState update = new FrameChannelState();
        update.setId(state.getId());
        update.setContinuousFail(0);
        return channelStateDao.updateById(update);
    }

    /**
     * 人工停用通道
     * <p>
     * 停用只影响之后生成的调度：调度第一道闸门看到「手动停用」就跳过这台设备，
     * 已经投递出去的任务仍会执行并回写，这里不去追回，也不改连续失败计数。
     *
     * @param deviceId 设备主键
     * @param reason   停用原因（为空时写「人工停用」）
     * @return 影响行数
     */
    @Override
    public int stop(Long deviceId, String reason) {
        FrameChannelState state = getOrCreate(deviceId, null, null);
        FrameChannelState update = new FrameChannelState();
        update.setId(state.getId());
        update.setRunStatus(FrameRunStatusEnum.MANUAL_STOP.getCode());
        update.setPauseReason(StrUtil.subPre(StrUtil.blankToDefault(reason, "人工停用"), REASON_MAX_LENGTH));
        return channelStateDao.updateById(update);
    }

    /**
     * 人工恢复通道
     * <p>
     * 恢复是唯一能把「人工停用」改回正常的手段，同时清零连续失败次数——
     * 不清零的话，刚恢复的设备会带着历史失败数立刻再次触发异常暂停。
     * 从没抽过帧的设备没有运行态行，此时报错提示「无需恢复」，不去凭空造一条。
     *
     * @param deviceId 设备主键
     * @return 影响行数
     * @throws ServiceException 该设备没有运行态行（从未抽过帧）
     */
    @Override
    public int resume(Long deviceId) {
        FrameChannelState state = channelStateDao.getByDeviceId(deviceId);
        if (state == null) {
            throw ServiceException.of("该设备还没有抽帧记录，无需恢复");
        }
        FrameChannelState update = new FrameChannelState();
        update.setId(state.getId());
        update.setRunStatus(FrameRunStatusEnum.NORMAL.getCode());
        update.setContinuousFail(0);
        update.setPauseReason("");
        update.setLastResult("人工恢复");
        return channelStateDao.updateById(update);
    }

    /**
     * 批量停用
     * <p>
     * 逐台调用单条停用而不是拼一条 in 条件批量更新：每台都要记自己的原因，
     * 且个别设备不存在时不该让整批失败。返回的是真正生效的总行数。
     *
     * @param deviceIds 设备主键集合
     * @param reason    停用原因
     * @return 影响行数合计
     * @throws ServiceException 设备集合为空
     */
    @Override
    public int batchStop(List<Long> deviceIds, String reason) {
        if (deviceIds == null || deviceIds.isEmpty()) {
            throw ServiceException.of("请选择要停用的设备");
        }
        int rows = 0;
        Date now = DateUtils.getNowDate();
        for (Long deviceId : deviceIds) {
            rows += stop(deviceId, reason);
        }
        log.info("批量停用抽帧: 设备数={} 时间={}", deviceIds.size(), now);
        return rows;
    }

    /**
     * 批量恢复
     * <p>
     * 跳过没有运行态行的设备（从未抽过帧），不因个别设备中断整批——
     * 与单条恢复「没行就报错」不同，批量场景下报错会让整批停在中途。
     *
     * @param deviceIds 设备主键集合
     * @return 影响行数合计
     * @throws ServiceException 设备集合为空
     */
    @Override
    public int batchResume(List<Long> deviceIds) {
        if (deviceIds == null || deviceIds.isEmpty()) {
            throw ServiceException.of("请选择要恢复的设备");
        }
        int rows = 0;
        for (Long deviceId : deviceIds) {
            FrameChannelState state = channelStateDao.getByDeviceId(deviceId);
            if (state == null) {
                // 批量恢复时跳过「从来没抽过」的设备，不因个别设备中断整批
                continue;
            }
            rows += resume(deviceId);
        }
        return rows;
    }
}
