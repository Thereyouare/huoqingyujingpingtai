package plus.ruoyi.business.mq.service;

import plus.ruoyi.business.mq.domain.vo.MqProgressVo;
import plus.ruoyi.business.mq.domain.vo.MqQueueStatusVo;
import plus.ruoyi.business.mq.domain.vo.MqStatVo;
import plus.ruoyi.business.mq.domain.vo.MqTrendVo;

import java.util.List;

/**
 * 消息中枢监控服务接口。
 * <p>
 * 所有指标只读 b_mq_message，不读 Kafka 的 offset/lag：队列里传的是消息 id，
 * Kafka 位点反映不了「库里的消息有没有被消费完」，两者对不上时反而误导排查。
 *
 */
public interface IMqMonitorService {

    /**
     * 顶部统计（待消费总量、今日消费/失败、平均耗时、阻塞管道数、按业务类型分布）。
     *
     * @return 统计数据
     */
    MqStatVo getStatistics();

    /**
     * 队列状态（按窗口估算消费速率与追平时间）。
     *
     * @param minutes 统计窗口分钟数（页面传 5/15/60，为空按 5 分钟）
     * @return 每条启用管道的队列状态
     */
    List<MqQueueStatusVo> listQueueStatus(Integer minutes);

    /**
     * 生产/消费趋势。
     *
     * @param pipelineId 管道ID，为空时统计全部启用管道
     * @param minutes    窗口分钟数，为空按 60 分钟
     * @return 时间桶数据
     */
    List<MqTrendVo> getQueueTrend(Long pipelineId, Integer minutes);

    /**
     * 消费进度（只读：不提供位点重置）。
     *
     * @return 每条启用管道的进度
     */
    List<MqProgressVo> listProgress();

    /**
     * 积压预警采样：超过阈值的管道写一条预警记录，受预警抑制间隔约束。
     * <p>
     * 由调度任务周期性调用；抑制间隔读管道配置，不在代码里写死。
     *
     * @return 本次实际写出预警的管道数量
     */
    int sampleAndWarn();
}
