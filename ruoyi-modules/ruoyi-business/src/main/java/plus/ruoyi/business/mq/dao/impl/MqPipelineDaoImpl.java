package plus.ruoyi.business.mq.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.mq.dao.IMqPipelineDao;
import plus.ruoyi.business.mq.domain.MqPipeline;
import plus.ruoyi.business.mq.domain.bo.MqPipelineQueryBo;
import plus.ruoyi.business.mq.mapper.MqPipelineMapper;
import plus.ruoyi.common.core.dict.DictEnableStatus;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 消息消费管道数据访问实现。
 *
 */
@Repository
public class MqPipelineDaoImpl extends BaseDaoImpl<MqPipelineMapper, MqPipeline> implements IMqPipelineDao {

    @Override
    public PlusLambdaQuery<MqPipeline> buildQueryWrapper(MqPipelineQueryBo bo) {
        PlusLambdaQuery<MqPipeline> lqw = PlusLambdaQuery.of();
        lqw.eq(MqPipeline::getBizType, bo.getBizType());
        lqw.eq(MqPipeline::getStatus, bo.getStatus());
        // 关键字同时匹配管道名/Topic/消费组：配置页最常见的动作就是「按 Topic 找是哪条管道占了」
        String searchValue = bo.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.and(w -> w.like(MqPipeline::getPipelineName, searchValue)
                    .or().like(MqPipeline::getTopicName, searchValue)
                    .or().like(MqPipeline::getConsumerGroup, searchValue));
        }
        lqw.orderByAsc(MqPipeline::getId);
        return lqw;
    }

    @Override
    public MqPipeline getEnabledByBizType(String bizType) {
        PlusLambdaQuery<MqPipeline> lqw = PlusLambdaQuery.of();
        lqw.eq(MqPipeline::getBizType, bizType);
        lqw.eq(MqPipeline::getStatus, DictEnableStatus.ENABLE.getValue());
        lqw.orderByAsc(MqPipeline::getId);
        // 不用 getOne：配置校验理论上保证同业务类型只有一条启用管道，
        // 但历史脏数据可能违反该约束，这里取第一条而不是抛异常，避免整条生产链路被一条脏配置打挂
        List<MqPipeline> pipelines = list(lqw);
        return pipelines.isEmpty() ? null : pipelines.get(0);
    }

    @Override
    public List<MqPipeline> listEnabled() {
        PlusLambdaQuery<MqPipeline> lqw = PlusLambdaQuery.of();
        lqw.eq(MqPipeline::getStatus, DictEnableStatus.ENABLE.getValue());
        lqw.orderByAsc(MqPipeline::getId);
        return list(lqw);
    }

    @Override
    public boolean existsName(String pipelineName, Long excludeId) {
        PlusLambdaQuery<MqPipeline> lqw = PlusLambdaQuery.of();
        lqw.eq(MqPipeline::getPipelineName, pipelineName);
        if (excludeId != null) {
            lqw.ne(MqPipeline::getId, excludeId);
        }
        return exists(lqw);
    }

    @Override
    public boolean existsEnabledTopic(String topicName, Long excludeId) {
        PlusLambdaQuery<MqPipeline> lqw = PlusLambdaQuery.of();
        lqw.eq(MqPipeline::getTopicName, topicName);
        lqw.eq(MqPipeline::getStatus, DictEnableStatus.ENABLE.getValue());
        if (excludeId != null) {
            lqw.ne(MqPipeline::getId, excludeId);
        }
        return exists(lqw);
    }

    @Override
    public boolean existsEnabledBizType(String bizType, Long excludeId) {
        PlusLambdaQuery<MqPipeline> lqw = PlusLambdaQuery.of();
        lqw.eq(MqPipeline::getBizType, bizType);
        lqw.eq(MqPipeline::getStatus, DictEnableStatus.ENABLE.getValue());
        if (excludeId != null) {
            lqw.ne(MqPipeline::getId, excludeId);
        }
        return exists(lqw);
    }

    @Override
    public boolean existsConsumerGroup(String consumerGroup, Long excludeId) {
        PlusLambdaQuery<MqPipeline> lqw = PlusLambdaQuery.of();
        lqw.eq(MqPipeline::getConsumerGroup, consumerGroup);
        if (excludeId != null) {
            lqw.ne(MqPipeline::getId, excludeId);
        }
        return exists(lqw);
    }
}
