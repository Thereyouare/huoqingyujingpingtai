package plus.ruoyi.business.mq.job;

import cn.hutool.core.util.StrUtil;
import com.aizuda.snailjob.client.job.core.annotation.JobExecutor;
import com.aizuda.snailjob.client.job.core.dto.JobArgs;
import com.aizuda.snailjob.model.dto.ExecuteResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import plus.ruoyi.business.mq.service.IMqMessageCleanService;

/**
 * 消息清理任务：按各管道 message_keep_days 清理超期终态消息。
 * <p>
 * 与调度任务分开的原因：清理是低频操作（每天一次），
 * 混在分钟级调度里会白白增加一次全表条件更新的压力。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@JobExecutor(name = "mqMessageCleanJob")
public class MqMessageCleanJob {

    private final IMqMessageCleanService mqMessageCleanService;

    /**
     * 任务入口。
     *
     * @param jobArgs 调度参数（当前任务未使用）
     * @return 执行结果
     */
    public ExecuteResult jobExecute(JobArgs jobArgs) {
        int cleaned = mqMessageCleanService.cleanExpired();
        String message = StrUtil.format("消息清理完成：共清理超期终态消息 {} 条", cleaned);
        log.info(message);
        return ExecuteResult.success(message);
    }
}
