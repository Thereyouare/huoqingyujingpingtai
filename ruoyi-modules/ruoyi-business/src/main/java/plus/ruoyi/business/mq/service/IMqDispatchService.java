package plus.ruoyi.business.mq.service;

/**
 * 消息补投服务接口。
 * <p>
 * 只做两件事：把库里「待消费」但可能没成功投递到队列的消息补投一遍，
 * 以及把「待重试」且已到期的消息转回待消费并重新投递。
 * 重投与取消（页面上的单条处置）不在这里立即投递，同样等这一轮调度来捞。
 */
public interface IMqDispatchService {

    /**
     * 执行一轮补投（遍历启用管道，按各自 dispatch_batch_size 限量）。
     * <p>
     * 消息队列未接入（kafka.enabled=false）时直接返回 0：此时消息只入库不投递，
     * 消费链路本身也不存在，补投没有意义，硬投只会刷一堆连接异常日志。
     *
     * @return 本轮成功投递的条数
     */
    int dispatchDue();
}
