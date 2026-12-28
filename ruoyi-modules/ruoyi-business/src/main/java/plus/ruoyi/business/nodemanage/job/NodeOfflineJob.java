package plus.ruoyi.business.nodemanage.job;

import com.aizuda.snailjob.client.job.core.annotation.JobExecutor;
import com.aizuda.snailjob.client.job.core.dto.JobArgs;
import com.aizuda.snailjob.model.dto.ExecuteResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import plus.ruoyi.business.nodemanage.service.IFrameNodeService;
import plus.ruoyi.business.nodemanage.service.INodeGuardService;

/**
 * 节点失联巡检（SnailJob，nodeOfflineJob）
 * <p>
 * 这是控制面唯一保留的节点定时任务，每轮做四件事：
 * <ol>
 *   <li>心跳超时的节点判失联；</li>
 *   <li>心跳回来的失联节点判恢复；</li>
 *   <li>订阅清单与库不一致的节点补发一次 {@code switchTopic} 指令；</li>
 *   <li>过载阈值有变化的节点补发一次过载指令。</li>
 * </ol>
 * 为什么失联判定必须留在控制面：执行端进程挂了就不会再有它的心跳，
 * 「谁都不上报」这件事只能由旁观者发现。采集（CPU/内存/磁盘）反过来由执行端自己写库，
 * 控制面不采本机资源——否则控制面会被登记成一个节点。
 * <p>
 * 每一步单独 try/catch：某一步失败不能连带跳过后面几步，否则一次库抖动会让失联判定、
 * 订阅补发、阈值补推同时停摆一整轮。
 * <p>
 * 控制台建议频率 1 分钟（判定阈值 90 秒，按 1 分钟巡检最坏晚判 60 秒，可以接受）。
 *
 */
@Slf4j
@Component
@RequiredArgsConstructor
@JobExecutor(name = "nodeOfflineJob")
public class NodeOfflineJob {

    private final IFrameNodeService frameNodeService;
    private final INodeGuardService nodeGuardService;

    /**
     * 执行一次巡检
     * <p>
     * 四步彼此独立，任一步抛异常只记 error 日志并把该步结果记为 0，不影响其余步骤。
     *
     * @param jobArgs 任务参数（本任务不需要参数）
     * @return 执行结果，消息里汇总四项计数
     */
    public ExecuteResult jobExecute(JobArgs jobArgs) {
        int offline = 0;
        int recovered = 0;
        int repaired = 0;
        try {
            offline = frameNodeService.judgeOffline();
        } catch (Exception e) {
            log.error("节点失联判定失败", e);
        }
        try {
            recovered = frameNodeService.judgeRecover();
        } catch (Exception e) {
            log.error("节点恢复判定失败", e);
        }
        try {
            repaired = frameNodeService.syncSubscribeTopics();
        } catch (Exception e) {
            log.error("节点订阅清单对账失败", e);
        }
        int pushed = 0;
        try {
            pushed = nodeGuardService.pushChangedPolicies();
        } catch (Exception e) {
            log.error("过载阈值下发失败", e);
        }
        String message = "节点巡检完成：判失联 " + offline + " 个，判恢复 " + recovered
            + " 个，补发订阅指令 " + repaired + " 个，下发过载阈值 " + pushed + " 个";
        log.info(message);
        return ExecuteResult.success(message);
    }
}
