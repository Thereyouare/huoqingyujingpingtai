package plus.ruoyi.business.mq.job;

import cn.hutool.core.util.StrUtil;
import com.aizuda.snailjob.client.job.core.annotation.JobExecutor;
import com.aizuda.snailjob.client.job.core.dto.JobArgs;
import com.aizuda.snailjob.model.dto.ExecuteResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import plus.ruoyi.business.mq.service.IMqDispatchService;
import plus.ruoyi.business.mq.service.IMqMonitorService;

/**
 * 消息中枢调度任务：补投 + 到期重试 + 积压预警采样。
 * <p>
 * 为什么把三件事放一个任务里：
 * 三件事共用「每条启用管道的当前积压量」这一份数据，拆成三个任务会对同一批管道重复统计三次；
 * 而且补投后积压量立刻变化，预警紧接着采样才反映真实情况。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@JobExecutor(name = "mqDispatchJob")
public class MqDispatchJob {

    private final IMqDispatchService mqDispatchService;
    private final IMqMonitorService mqMonitorService;

    /**
     * 任务入口。
     *
     * @param jobArgs 调度参数（当前任务未使用）
     * @return 执行结果
     */
    public ExecuteResult jobExecute(JobArgs jobArgs) {
        // 先补投：把能投出去的消息尽快投出去，预警统计的数字才是「剩余真实积压」
        int dispatched = mqDispatchService.dispatchDue();
        int warned = mqMonitorService.sampleAndWarn();
        String message = StrUtil.format("消息中枢调度完成：补投 {} 条，积压预警 {} 条管道", dispatched, warned);
        log.info(message);
        return ExecuteResult.success(message);
    }
}
