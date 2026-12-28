package plus.ruoyi.business.fire.frame.job;

import com.aizuda.snailjob.client.job.core.annotation.JobExecutor;
import com.aizuda.snailjob.client.job.core.dto.JobArgs;
import com.aizuda.snailjob.common.log.SnailJobLog;
import com.aizuda.snailjob.model.dto.ExecuteResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import plus.ruoyi.business.framestrategy.domain.vo.FrameScheduleRoundVo;
import plus.ruoyi.business.framestrategy.service.IFrameScheduleService;

/**
 * 拉流抽帧定时任务（SnailJob 执行器 frameGrabJob）
 * <p>
 * 这里只负责「按时敲一次门」，判断与执行全在 {@link IFrameScheduleService#runRound(boolean)}：
 * 生成任务 → 投递 → 汇总轮次。定时器与业务规则分开的好处是——
 * 现场只想改「隔多久抽一次」时改策略页面即可，不用动 SnailJob 控制台，也不用重启服务。
 * <p>
 * SnailJob 控制台只需把执行器 frameGrabJob 配成每 1 分钟一次，不需要任务参数。
 *
 * @author fire
 */
@RequiredArgsConstructor
@Component
@JobExecutor(name = "frameGrabJob")
public class FrameGrabJob {

    private final IFrameScheduleService frameScheduleService;

    public ExecuteResult jobExecute(JobArgs jobArgs) {
        FrameScheduleRoundVo round = frameScheduleService.runRound(false);
        if (round == null) {
            // 上一轮还没跑完（分布式锁没抢到），不是错误，等下一拍
            SnailJobLog.LOCAL.info("上一轮抽帧调度尚未结束，本轮跳过");
            return ExecuteResult.success("上一轮调度尚未结束");
        }
        String message = String.format("设备=%d 生成=%d 投递=%d 失败=%d 耗时=%dms",
            round.getTotalDevices(), round.getGeneratedCount(), round.getDeliveredCount(),
            round.getDeliverFailCount(), round.getCostMs());
        SnailJobLog.LOCAL.info("抽帧调度完成: roundNo={} {}", round.getRoundNo(), message);
        return ExecuteResult.success(message);
    }
}
