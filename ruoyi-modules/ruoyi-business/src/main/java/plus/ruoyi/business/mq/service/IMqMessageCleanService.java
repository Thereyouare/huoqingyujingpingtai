package plus.ruoyi.business.mq.service;

/**
 * 消息清理服务接口。
 * <p>
 * 只清终态消息（已消费/最终失败/已取消），且保留天数读管道配置：
 * 未消费完的消息永远不清，否则会把还在队列里的消息记录删掉，消费方处理时查不到记录。
 *
 */
public interface IMqMessageCleanService {

    /**
     * 按各管道的 message_keep_days 清理超期终态消息。
     *
     * @return 本次清理的消息条数
     */
    int cleanExpired();
}
