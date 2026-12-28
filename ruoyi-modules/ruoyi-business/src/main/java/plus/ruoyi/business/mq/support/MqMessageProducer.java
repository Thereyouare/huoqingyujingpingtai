package plus.ruoyi.business.mq.support;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import plus.ruoyi.business.mq.domain.MqPipeline;
import plus.ruoyi.business.mq.enums.MqBizTypeEnum;
import plus.ruoyi.business.mq.service.IMqMessageService;
import plus.ruoyi.business.mq.service.IMqPipelineService;
import plus.ruoyi.common.core.exception.ServiceException;

import java.util.function.Function;

/**
 * 消息生产者（业务侧唯一入口）。
 * <p>
 * 顺序固定为「先入库、再投递」：入库成功就意味着消息不会丢，投递失败下一轮调度会补投；
 * 反过来先投递再入库，一旦入库失败，消费方拿到 id 却查不到报文，只能算一条坏消息。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MqMessageProducer {

    private final IMqPipelineService mqPipelineService;
    private final IMqMessageService mqMessageService;
    private final MqDispatchGateway mqDispatchGateway;

    /**
     * 生产一条消息（报文入库与投递一致）。
     * <p>
     * 适用于报文里没有密钥的业务：库里存什么，队列里就投什么。
     *
     * @param bizType    业务类型
     * @param msgKey     业务键（如 设备编码#帧号），便于排查，可为空
     * @param deviceCode 设备编码，可为空
     * @param payload    完整报文
     * @return 新消息主键
     * @throws ServiceException 业务类型未配置启用管道时抛出（配置缺失属于部署问题，必须让业务方感知）
     */
    public Long produce(MqBizTypeEnum bizType, String msgKey, String deviceCode, String payload) {
        return produce(bizType, msgKey, deviceCode, payload, payload);
    }

    /**
     * 生产一条消息（入库报文与投递报文分开）。
     * <p>
     * 抽帧任务这类报文里带设备密钥与算法 appKey：库里只能存脱敏副本，
     * 否则一个只读数据库的账号就能拿到全部凭证；而消费方拿到的是「能直接用的信封」。
     * 两者形状相同、只有密钥字段不同，所以补投时不必回读原始报文，
     * 由业务方按 <b>新组装一份信封</b> 的方式重投（密钥重新从配置里取）。
     *
     * @param bizType          业务类型
     * @param msgKey           业务键
     * @param deviceCode       设备编码，可为空
     * @param payload          入库报文（脱敏副本）
     * @param dispatchPayload  投递报文（含密钥的完整信封）
     * @return 新消息主键
     * @throws ServiceException 业务类型未配置启用管道时抛出
     */
    public Long produce(MqBizTypeEnum bizType, String msgKey, String deviceCode,
                        String payload, String dispatchPayload) {
        return produce(bizType, msgKey, deviceCode, payload, dispatchPayload, null);
    }

    /**
     * 生产一条消息（投递报文在拿到消息主键后由工厂生成）。
     * <p>
     * 抽帧任务这类报文里带 msgId 字段，而报文组装发生在入库之前（主键尚不存在，只能写占位 0）。
     * 要让首投报文就带上真实主键，替换必须发生在「入库之后、投递之前」——调用方通过工厂声明
     * 「给定 msgId 如何生成投递报文」，由本类在正确时机调用；工厂抛出的异常按投递失败处理，
     * 消息已入库，由补投链路按同一方式重组重投。
     *
     * @param bizType                业务类型
     * @param msgKey                 业务键
     * @param deviceCode             设备编码，可为空
     * @param payload                入库报文（脱敏副本；msgId 占位由调用方事后 patchMsgId 回填）
     * @param dispatchPayloadFactory 投递报文工厂：入参为消息主键，返回带真实主键的完整信封；返回空白时退化为投递主键字符串
     * @return 新消息主键
     * @throws ServiceException 业务类型未配置启用管道时抛出
     */
    public Long produce(MqBizTypeEnum bizType, String msgKey, String deviceCode,
                        String payload, Function<Long, String> dispatchPayloadFactory) {
        return produce(bizType, msgKey, deviceCode, payload, null, dispatchPayloadFactory);
    }

    /**
     * 生产一条消息的公共实现（先入库拿主键，再按真实主键生成投递报文并投递）。
     *
     * @param bizType                业务类型
     * @param msgKey                 业务键
     * @param deviceCode             设备编码，可为空
     * @param payload                入库报文
     * @param dispatchPayload        静态投递报文（工厂为空时使用）
     * @param dispatchPayloadFactory 投递报文工厂（优先于静态报文，可为空）
     * @return 新消息主键
     */
    private Long produce(MqBizTypeEnum bizType, String msgKey, String deviceCode,
                         String payload, String dispatchPayload, Function<Long, String> dispatchPayloadFactory) {
        MqPipeline pipeline = requireEnabledPipeline(bizType);
        Long msgId = mqMessageService.create(pipeline, bizType, msgKey, deviceCode, payload);

        if (!mqDispatchGateway.isAvailable()) {
            // 降级：只入库不投递。消费链路此时也不存在，记一条 warn 便于现场确认配置状态
            log.warn("消息队列未接入，消息仅入库不投递：msgId={}, bizType={}", msgId, bizType.getLabel());
            return msgId;
        }
        try {
            String body;
            if (dispatchPayloadFactory != null) {
                body = dispatchPayloadFactory.apply(msgId);
            } else {
                body = dispatchPayload;
            }
            if (StrUtil.isBlank(body)) {
                body = String.valueOf(msgId);
            }
            mqDispatchGateway.send(pipeline.getTopicName(), String.valueOf(msgId), body);
        } catch (Exception e) {
            // 投递失败不抛出：消息已入库，抛出会让业务方以为消息没产生而重复生产，反而制造重复消息。
            // 这里只记录告警，交给 MqDispatchJob 按 pending 状态补投。
            log.warn("消息投递失败，已入库等待补投：msgId={}, topic={}", msgId, pipeline.getTopicName(), e);
        }
        return msgId;
    }

    /**
     * 取启用的管道，没有就直接失败。
     * <p>
     * 不允许「没有管道就静默丢弃」：静默丢弃会让现场以为消息发出去了，
     * 实际一条都没到节点，排查成本远高于启动时暴露配置缺失。
     *
     * @param bizType 业务类型
     * @return 启用管道
     */
    private MqPipeline requireEnabledPipeline(MqBizTypeEnum bizType) {
        if (bizType == null) {
            throw ServiceException.of("消息业务类型不能为空");
        }
        MqPipeline pipeline = mqPipelineService.getEnabledByBizType(bizType.getCode());
        if (pipeline == null) {
            throw ServiceException.of(StrUtil.format(
                "业务类型「{}」还没有配置消费管道，请先在「消费管道与重投配置」中新增并启用", bizType.getLabel()));
        }
        return pipeline;
    }
}
