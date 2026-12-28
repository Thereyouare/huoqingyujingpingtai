package plus.ruoyi.business.mq.support;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.kafka.config.KafkaProperties;
import plus.ruoyi.common.kafka.util.KFSendUtil;
import plus.ruoyi.common.kafka.util.KFTopicUtil;

/**
 * 消息投递网关（唯一与 Kafka 公共模块对接的出口）。
 * <p>
 * 为什么只在这里碰 KFSendUtil：
 * 1) 统一走 KFTopicUtil.resolve 给短名补前缀，避免各处手拼 topic 时前缀不一致；
 * 2) kafka.enabled=false 时能在一处判定「未接入」，其余业务代码不需要判断环境；
 * 3) 换消息中间件时只改这一个类，生产/补投/重投三条链路不用跟着动。
 * <p>
 * 用 {@link ObjectProvider} 延迟取 {@link KafkaProperties}，并且<b>显式写出单参构造器</b>：
 * 只要构造参数里出现 KafkaProperties，Lombok 就会把它写进构造器，属性 Bean 没注册时
 * 整个应用起不来（报 "required a bean of type 'KafkaProperties' that could not be found"）。
 * 显式构造器只有 ObjectProvider 一个参数，取不到时按「未接入」降级——
 * 「关掉 Kafka 也要能把库跑起来」是本项目现场部署的默认形态，这层兜底必须保住。
 */
@Slf4j
@Component
public class MqDispatchGateway {

    /**
     * 延迟取 KafkaProperties：拿不到就当没接入，不让整个应用起不来。
     */
    private final ObjectProvider<KafkaProperties> kafkaPropertiesProvider;

    public MqDispatchGateway(ObjectProvider<KafkaProperties> kafkaPropertiesProvider) {
        this.kafkaPropertiesProvider = kafkaPropertiesProvider;
    }

    /**
     * 消息队列是否已接入（对应配置文件 kafka.enabled）。
     * <p>
     * 未接入时降级为「只入库不投递」：现场先装库跑业务，Kafka 后补也不影响消息落库。
     *
     * @return 已接入返回 true
     */
    public boolean isAvailable() {
        KafkaProperties properties = kafkaPropertiesProvider.getIfAvailable();
        return properties != null && Boolean.TRUE.equals(properties.getEnabled());
    }

    /**
     * 投递一条消息（消息体就是消息主键）。
     * <p>
     * 队列里只传 id，消费方按 id 回库取报文：这样报文大小不受 MQ 单条消息上限约束，
     * 也能用库里的状态做幂等闸门，而不是依赖「消息只投一次」的假设。
     *
     * @param topicName 管道配置的 Topic 短名
     * @param key       消息键（用消息ID，保证同一消息不乱序）
     * @param value     消息体（消息ID字符串）
     * @throws ServiceException 消息队列未接入时抛出（由调用方决定是否吞掉）
     */
    public void send(String topicName, String key, String value) {
        if (!isAvailable()) {
            throw ServiceException.of("消息队列未接入：请先在配置文件中设置 kafka.enabled=true");
        }
        String resolvedTopic = KFTopicUtil.resolve(topicName);
        KFSendUtil.send(resolvedTopic, key, value);
        log.debug("消息已投递：topic={}, key={}", resolvedTopic, key);
    }
}
