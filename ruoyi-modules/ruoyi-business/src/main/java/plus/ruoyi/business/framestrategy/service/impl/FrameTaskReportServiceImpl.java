package plus.ruoyi.business.framestrategy.service.impl;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import plus.ruoyi.business.algorithmgateway.domain.AiConfig;
import plus.ruoyi.business.algorithmgateway.service.IAiConfigService;
import plus.ruoyi.business.fire.frame.dao.IFrameGrabRecordDao;
import plus.ruoyi.business.fire.frame.domain.FrameGrabRecord;
import plus.ruoyi.business.framestrategy.dao.IFrameTaskDao;
import plus.ruoyi.business.framestrategy.domain.FrameTask;
import plus.ruoyi.business.framestrategy.enums.FrameTaskStatusEnum;
import plus.ruoyi.business.framestrategy.enums.FrameTaskTypeEnum;
import plus.ruoyi.business.framestrategy.service.IFrameChannelStateService;
import plus.ruoyi.business.framestrategy.service.IFrameTaskReportService;
import plus.ruoyi.business.workorder.domain.bo.AlarmResultBo;
import plus.ruoyi.business.workorder.service.IAlarmTicketService;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 抽帧任务执行结果回写处理（控制面侧）
 * <p>
 * 执行端<b>先写库再发消息</b>：任务状态、四段时间、帧记录、调用记录都由执行端直接写进库，
 * 队列里只有 3 个字段的信封（{@code msgId} / {@code taskId} / {@code taskNo}）。
 * 所以这里不做「解析报文」的活，只做控制面该做的三件事：
 * <ol>
 *   <li>按 {@code taskId} 回库读任务与帧记录；</li>
 *   <li>核对执行端写的状态是否已到终态，没到就交给消息中枢重试；</li>
 *   <li>按帧记录里的 AI 结论派发告警、算运行态。</li>
 * </ol>
 * 为什么不重复插帧记录：执行端已经写过了，控制面再插一遍会让每一帧变成两行，
 * 观测页的成功率、耗时全部翻倍。
 *
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FrameTaskReportServiceImpl implements IFrameTaskReportService {

    /** 失败原因最大长度，与 b_frame_task.fail_reason 一致 */
    private static final int REASON_MAX_LENGTH = 500;

    private final IFrameTaskDao taskDao;
    private final IFrameGrabRecordDao grabRecordDao;
    private final IFrameChannelStateService channelStateService;
    private final IAlarmTicketService alarmTicketService;
    private final IAiConfigService aiConfigService;

    /**
     * 处理执行端的任务回写（抽帧回写信封的消费入口）
     * <p>
     * 执行端执行完任务后发一封只带 msgId/taskId/taskNo 的信封回来，这里按固定顺序做三件事：
     * 1) 先按 taskId 回库取任务，取不到再用任务号兜底，都取不到就当作已处理（0）直接结束；
     * 2) 任务还没到终态就返回 -1，既不判失败也不重投，交给消息中枢按重试间隔再送一次；
     * 3) 到了终态就按成功/失败写一次设备运行态，再逐帧派发告警，最后返回帧数。
     * <p>
     * 帧记录不再由这里插入：它已经由执行端直写库，控制面再插一遍会让每帧变成两行，
     * 观测页的成功率、耗时全部翻倍。
     *
     * @param taskId 任务主键（信封里带的）
     * @param taskNo 任务号（taskId 查不到时的兜底定位字段）
     * @return 0=正常处理完毕（含任务不存在）、-1=任务未到终态需重试、大于 0 为本次派发的告警数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int onReported(Long taskId, String taskNo) {
        FrameTask task = taskId == null ? null : taskDao.getById(taskId);
        if (task == null && StrUtil.isNotBlank(taskNo)) {
            // 信封里的 taskId 是主键，正常情况下一定查得到；
            // 查不到时用任务号兜一次，避免信封只带了任务号的场景直接丢结果
            task = taskDao.getByTaskNo(taskNo);
        }
        if (task == null) {
            log.warn("回写信封指向的任务不存在，忽略: taskId={} taskNo={}", taskId, taskNo);
            return 0;
        }
        // 互斥闸门：只有终态才继续往下派发
        if (!FrameTaskStatusEnum.isFinal(task.getStatus())) {
            // 执行端「先写库再发消息」，正常情况下收到信封时库里已是终态。
            // 仍是非终态说明两边状态还没对上，这时不判失败：立即判失败会把只是慢了一步的任务冤枉掉，
            // 返回 -1 让消息中枢按重试间隔再送一次
            log.info("回写信封已到但任务仍非终态，等待下一次重投: taskNo={} status={}",
                task.getTaskNo(), task.getStatus());
            return -1;
        }

        List<FrameGrabRecord> records = grabRecordDao.listByTaskNo(task.getTaskNo());
        int frames = records.size();
        boolean success = FrameTaskStatusEnum.DONE.getCode().equals(task.getStatus());

        // 运行态判定：成功记一次抓取，失败按连续失败阈值决定是否异常暂停
        if (success) {
            channelStateService.writeSuccess(task.getDeviceId(), task.getTaskNo(),
                "成功取流 " + frames + " 帧");
        } else {
            channelStateService.writeFailure(task.getDeviceId(), task.getTaskNo(),
                StrUtil.blankToDefault(task.getFailReason(), "执行端未返回失败原因"),
                task.getPauseAfterFail());
        }

        // 告警派发：只认库里 ai_has_alarm=1 的帧，且必须先确认帧记录已落库
        int alarms = 0;
        for (FrameGrabRecord record : records) {
            if (record.getAiHasAlarm() != null && record.getAiHasAlarm() == 1) {
                dispatchAlarm(task, record);
                alarms++;
            }
        }
        log.info("抽帧任务回写处理完成: taskNo={} status={} frames={} alarms={}",
            task.getTaskNo(), task.getStatus(), frames, alarms);
        return frames;
    }

    /**
     * 命中告警的帧交给告警侧判定与派发
     * <p>
     * 入参用 {@link AlarmResultBo} 而不是「设备编码 + Base64」：控制面手里没有图片二进制，
     * 只有本地相对路径，用 bo 才能把图片路径、帧号、帧时间一起带过去。
     * <p>
     * 单帧派发失败只记日志不抛出：帧记录与任务状态已由执行端落库，回滚会造出
     * 「任务已完成但结果丢失」这种更难查的状态。
     *
     * @param task   任务（自带本次执行的全部参数快照）
     * @param record 帧记录
     */
    private void dispatchAlarm(FrameTask task, FrameGrabRecord record) {
        try {
            AlarmResultBo bo = new AlarmResultBo();
            // 告警去重按 channelId 分桶，这里必须与设备 ID 对齐，
            // 否则同一台设备的告警会被当成不同通道，反复建单
            bo.setChannelId(task.getDeviceId());
            bo.setChannelCode(task.getDeviceCode());
            bo.setChannelName(task.getDeviceName());
            bo.setDeviceId(task.getDeviceId());
            bo.setAlgo(record.getAlgoName());
            bo.setAlgoId(resolveAlgoConfigId(task, record.getAlgoName()));
            bo.setAlarmType(record.getAiAlarmType());
            bo.setConfidence(record.getAiConfidence());
            // 只传本地相对路径：图片存在执行端磁盘上，控制面不中转运二进制
            bo.setImageUrl(record.getImageUrl());
            bo.setFrameNo(record.getFrameNo() == null ? null : String.valueOf(record.getFrameNo()));
            bo.setFrameTime(record.getGrabTime() == null ? null
                : Date.from(record.getGrabTime().atZone(ZoneId.systemDefault()).toInstant()));
            // 没绑规则时传空集合，表示只识别不告警
            bo.setAllowedRuleIds(splitIds(task.getRuleIds()));
            alarmTicketService.receiveAlarm(bo);
        } catch (Exception e) {
            // 告警侧失败不能回滚整条回写：帧记录与任务状态已由执行端落库，回滚会造出「任务已完成但结果丢失」
            log.error("抽帧回写后派发告警失败: taskNo={} frameNo={}", task.getTaskNo(), record.getFrameNo(), e);
        }
    }

    /**
     * 把帧记录里的算法名称映射成算法目录ID
     * <p>
     * 任务快照的 algo_names 与 algo_config_ids 同序：先按名称找到位置，再取同位的目录ID；
     * 快照缺失或对不上时，回落按算法名称现查启用版本。都取不到时返回 null，
     * 告警侧按「无算法ID」留痕处理，不中止任务收尾。
     *
     * @param task     任务（带生成时的算法快照）
     * @param algoName 帧记录里的算法名称
     * @return 算法目录ID，取不到返回 null
     */
    private Long resolveAlgoConfigId(FrameTask task, String algoName) {
        if (StrUtil.isBlank(algoName)) {
            return null;
        }
        List<String> names = splitSnapshot(task.getAlgoNames());
        List<String> configIds = splitSnapshot(task.getAlgoConfigIds());
        for (int i = 0; i < names.size() && i < configIds.size(); i++) {
            if (algoName.equals(names.get(i)) && StrUtil.isNotBlank(configIds.get(i))) {
                try {
                    return Long.valueOf(configIds.get(i));
                } catch (NumberFormatException e) {
                    log.warn("任务快照里的算法目录ID格式非法，按名称兜底: taskNo={} value={}",
                        task.getTaskNo(), configIds.get(i));
                }
            }
        }
        AiConfig config = aiConfigService.getEnabledByName(algoName);
        return config == null ? null : config.getId();
    }

    /**
     * 按逗号拆串并保留空位（快照各列必须按位置对齐，过滤空位会让同位映射错位）
     *
     * @param raw 逗号分隔串
     * @return 片段列表（保留空串占位）
     */
    private List<String> splitSnapshot(String raw) {
        List<String> values = new ArrayList<>();
        if (StrUtil.isBlank(raw)) {
            return values;
        }
        for (String piece : raw.split(",", -1)) {
            values.add(piece.trim());
        }
        return values;
    }

    /**
     * 把逗号串里的规则ID转成 Long 集合
     * <p>
     * 空串返回空集合，表示任务没绑告警规则，这一帧只识别不派发；
     * 单个 ID 格式非法时跳过并记 warn，不让一个脏值废掉整帧的告警。
     *
     * @param text 逗号分隔的规则ID串
     * @return 规则ID集合
     */
    private List<Long> splitIds(String text) {
        if (StrUtil.isBlank(text)) {
            return new ArrayList<>();
        }
        List<Long> ids = new ArrayList<>();
        for (String piece : text.split(",")) {
            String trimmed = piece.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            try {
                ids.add(Long.valueOf(trimmed));
            } catch (NumberFormatException e) {
                log.warn("任务快照里的告警规则ID格式非法，已忽略: {}", trimmed, e);
            }
        }
        return ids;
    }
}
