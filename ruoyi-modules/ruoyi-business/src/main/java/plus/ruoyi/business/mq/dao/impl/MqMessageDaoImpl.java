package plus.ruoyi.business.mq.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.mq.dao.IMqMessageDao;
import plus.ruoyi.business.mq.domain.MqMessage;
import plus.ruoyi.business.mq.domain.bo.MqMessageBo;
import plus.ruoyi.business.mq.enums.MqFailReasonEnum;
import plus.ruoyi.business.mq.enums.MqMessageStatusEnum;
import plus.ruoyi.business.mq.mapper.MqMessageMapper;
import plus.ruoyi.common.core.utils.DateUtils;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaUpdate;

import java.util.Date;
import java.util.List;

/**
 * 消息主表数据访问实现。
 *
 */
@Repository
public class MqMessageDaoImpl extends BaseDaoImpl<MqMessageMapper, MqMessage> implements IMqMessageDao {

    @Override
    public PlusLambdaQuery<MqMessage> buildQueryWrapper(MqMessageBo bo) {
        PlusLambdaQuery<MqMessage> lqw = PlusLambdaQuery.of();
        lqw.eq(MqMessage::getId, bo.getId());
        lqw.eq(MqMessage::getPipelineId, bo.getPipelineId());
        lqw.eq(MqMessage::getBizType, bo.getBizType());
        lqw.eq(MqMessage::getMsgStatus, bo.getMsgStatus());
        lqw.eq(MqMessage::getFailReason, bo.getFailReason());
        lqw.like(MqMessage::getTopicName, bo.getTopicName());
        lqw.like(MqMessage::getDeviceCode, bo.getDeviceCode());
        lqw.like(MqMessage::getMsgKey, bo.getMsgKey());
        // 生产时间范围是必填条件（服务层已校验），这里直接下推 between，避免先查全量再内存过滤
        lqw.between(MqMessage::getProduceTime, bo.getBeginTime(), bo.getEndTime());
        String searchValue = bo.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.and(w -> w.like(MqMessage::getDeviceCode, searchValue)
                    .or().like(MqMessage::getMsgKey, searchValue)
                    .or().like(MqMessage::getPayloadPreview, searchValue));
        }
        lqw.orderByDesc(MqMessage::getProduceTime);
        return lqw;
    }

    @Override
    public long countPending(Long pipelineId) {
        PlusLambdaQuery<MqMessage> lqw = PlusLambdaQuery.of();
        lqw.eq(MqMessage::getPipelineId, pipelineId);
        lqw.in(MqMessage::getMsgStatus, MqMessageStatusEnum.pendingCodes());
        return nvl(count(lqw));
    }

    @Override
    public long countPendingByTopic(String topicName) {
        PlusLambdaQuery<MqMessage> lqw = PlusLambdaQuery.of();
        lqw.eq(MqMessage::getTopicName, topicName);
        lqw.in(MqMessage::getMsgStatus, MqMessageStatusEnum.pendingCodes());
        return nvl(count(lqw));
    }

    @Override
    public long countPendingAll() {
        PlusLambdaQuery<MqMessage> lqw = PlusLambdaQuery.of();
        lqw.in(MqMessage::getMsgStatus, MqMessageStatusEnum.pendingCodes());
        return nvl(count(lqw));
    }

    @Override
    public long countByStatus(Long pipelineId, String status) {
        PlusLambdaQuery<MqMessage> lqw = PlusLambdaQuery.of();
        lqw.eq(MqMessage::getPipelineId, pipelineId);
        lqw.eq(MqMessage::getMsgStatus, status);
        return nvl(count(lqw));
    }

    @Override
    public long countConsumedSince(Long pipelineId, Date since) {
        PlusLambdaQuery<MqMessage> lqw = PlusLambdaQuery.of();
        lqw.eq(MqMessage::getPipelineId, pipelineId);
        lqw.eq(MqMessage::getMsgStatus, MqMessageStatusEnum.CONSUMED.getCode());
        lqw.ge(MqMessage::getConsumeTime, since);
        return nvl(count(lqw));
    }

    @Override
    public long countFinalFailedSince(Long pipelineId, Date since) {
        PlusLambdaQuery<MqMessage> lqw = PlusLambdaQuery.of();
        lqw.eq(MqMessage::getPipelineId, pipelineId);
        lqw.eq(MqMessage::getMsgStatus, MqMessageStatusEnum.FINAL_FAILED.getCode());
        lqw.ge(MqMessage::getConsumeTime, since);
        return nvl(count(lqw));
    }

    @Override
    public long countConsumedSinceAll(Date since) {
        PlusLambdaQuery<MqMessage> lqw = PlusLambdaQuery.of();
        lqw.eq(MqMessage::getMsgStatus, MqMessageStatusEnum.CONSUMED.getCode());
        lqw.ge(MqMessage::getConsumeTime, since);
        return nvl(count(lqw));
    }

    @Override
    public long countFinalFailedSinceAll(Date since) {
        PlusLambdaQuery<MqMessage> lqw = PlusLambdaQuery.of();
        lqw.eq(MqMessage::getMsgStatus, MqMessageStatusEnum.FINAL_FAILED.getCode());
        lqw.ge(MqMessage::getConsumeTime, since);
        return nvl(count(lqw));
    }

    @Override
    public boolean existsPendingBefore(Long pipelineId, Date before) {
        PlusLambdaQuery<MqMessage> lqw = PlusLambdaQuery.of();
        lqw.eq(MqMessage::getPipelineId, pipelineId);
        lqw.in(MqMessage::getMsgStatus, MqMessageStatusEnum.pendingCodes());
        lqw.lt(MqMessage::getProduceTime, before);
        return exists(lqw);
    }

    @Override
    public Date earliestPendingTime(Long pipelineId) {
        PlusLambdaQuery<MqMessage> lqw = PlusLambdaQuery.of();
        lqw.select(MqMessage::getProduceTime);
        lqw.eq(MqMessage::getPipelineId, pipelineId);
        lqw.in(MqMessage::getMsgStatus, MqMessageStatusEnum.pendingCodes());
        lqw.orderByAsc(MqMessage::getProduceTime);
        lqw.last("limit 1");
        List<MqMessage> messages = list(lqw);
        return messages.isEmpty() ? null : messages.get(0).getProduceTime();
    }

    @Override
    public Date lastConsumeTime(Long pipelineId) {
        PlusLambdaQuery<MqMessage> lqw = PlusLambdaQuery.of();
        lqw.select(MqMessage::getConsumeTime);
        lqw.eq(MqMessage::getPipelineId, pipelineId);
        lqw.eq(MqMessage::getMsgStatus, MqMessageStatusEnum.CONSUMED.getCode());
        lqw.orderByDesc(MqMessage::getConsumeTime);
        lqw.last("limit 1");
        List<MqMessage> messages = list(lqw);
        return messages.isEmpty() ? null : messages.get(0).getConsumeTime();
    }

    @Override
    public Date lastConsumeTimeByTopic(String topicName) {
        PlusLambdaQuery<MqMessage> lqw = PlusLambdaQuery.of();
        lqw.select(MqMessage::getConsumeTime);
        lqw.eq(MqMessage::getTopicName, topicName);
        lqw.eq(MqMessage::getMsgStatus, MqMessageStatusEnum.CONSUMED.getCode());
        lqw.orderByDesc(MqMessage::getConsumeTime);
        lqw.last("limit 1");
        List<MqMessage> messages = list(lqw);
        return messages.isEmpty() ? null : messages.get(0).getConsumeTime();
    }

    @Override
    public Date lastProduceTime(Long pipelineId) {
        PlusLambdaQuery<MqMessage> lqw = PlusLambdaQuery.of();
        lqw.select(MqMessage::getProduceTime);
        lqw.eq(MqMessage::getPipelineId, pipelineId);
        lqw.orderByDesc(MqMessage::getProduceTime);
        lqw.last("limit 1");
        List<MqMessage> messages = list(lqw);
        return messages.isEmpty() ? null : messages.get(0).getProduceTime();
    }

    @Override
    public boolean markConsuming(Long id) {
        Date now = DateUtils.getNowDate();
        PlusLambdaUpdate<MqMessage> lu = lambdaUpdate();
        lu.set(MqMessage::getMsgStatus, MqMessageStatusEnum.CONSUMING.getCode());
        lu.set(MqMessage::getConsumeStartTime, now);
        lu.set(MqMessage::getUpdateTime, now);
        lu.eq(MqMessage::getId, id);
        // 幂等闸门：只有仍处于「待消费」的消息才能被领取，重复投递的队列消息在这里被挡掉
        lu.eq(MqMessage::getMsgStatus, MqMessageStatusEnum.PENDING.getCode());
        return lu.update() > 0;
    }

    @Override
    public int markConsumed(Long id) {
        Date now = DateUtils.getNowDate();
        PlusLambdaUpdate<MqMessage> lu = lambdaUpdate();
        lu.set(MqMessage::getMsgStatus, MqMessageStatusEnum.CONSUMED.getCode());
        lu.set(MqMessage::getConsumeTime, now);
        lu.set(MqMessage::getUpdateTime, now);
        // 成功就清掉失败信息，否则页面会看到「已消费」却还挂着失败原因
        lu.set(MqMessage::getFailReason, null);
        lu.set(MqMessage::getFailDetail, null);
        lu.set(MqMessage::getNextRetryTime, null);
        lu.eq(MqMessage::getId, id);
        lu.eq(MqMessage::getMsgStatus, MqMessageStatusEnum.CONSUMING.getCode());
        return lu.update();
    }

    @Override
    public int markFinalFailed(Long id, MqFailReasonEnum failReason, String failDetail) {
        Date now = DateUtils.getNowDate();
        PlusLambdaUpdate<MqMessage> lu = lambdaUpdate();
        lu.set(MqMessage::getMsgStatus, MqMessageStatusEnum.FINAL_FAILED.getCode());
        lu.set(MqMessage::getFailReason, failReason.getCode());
        lu.set(MqMessage::getFailDetail, failDetail);
        lu.set(MqMessage::getConsumeTime, now);
        lu.set(MqMessage::getUpdateTime, now);
        // 已进入最终失败就不再等下一次重投，清掉到期时间避免调度还去捞它
        lu.set(MqMessage::getNextRetryTime, null);
        lu.eq(MqMessage::getId, id);
        lu.eq(MqMessage::getMsgStatus, MqMessageStatusEnum.CONSUMING.getCode());
        return lu.update();
    }

    @Override
    public int markRetryOrFail(Long id, MqFailReasonEnum failReason, String failDetail,
                               Date nextRetryTime, int retryCount) {
        Date now = DateUtils.getNowDate();
        PlusLambdaUpdate<MqMessage> lu = lambdaUpdate();
        lu.set(MqMessage::getMsgStatus, MqMessageStatusEnum.RETRY.getCode());
        lu.set(MqMessage::getFailReason, failReason.getCode());
        lu.set(MqMessage::getFailDetail, failDetail);
        lu.set(MqMessage::getNextRetryTime, nextRetryTime);
        lu.set(MqMessage::getRetryCount, retryCount);
        lu.set(MqMessage::getUpdateTime, now);
        lu.eq(MqMessage::getId, id);
        lu.eq(MqMessage::getMsgStatus, MqMessageStatusEnum.CONSUMING.getCode());
        return lu.update();
    }

    @Override
    public int markDispatched(Long id) {
        PlusLambdaUpdate<MqMessage> lu = lambdaUpdate();
        lu.setIncrBy(true, MqMessage::getDispatchCount, 1);
        lu.set(MqMessage::getLastDispatchTime, DateUtils.getNowDate());
        lu.set(MqMessage::getUpdateTime, DateUtils.getNowDate());
        lu.eq(MqMessage::getId, id);
        return lu.update();
    }

    @Override
    public int markRetryToPending(Long id) {
        PlusLambdaUpdate<MqMessage> lu = lambdaUpdate();
        lu.set(MqMessage::getMsgStatus, MqMessageStatusEnum.PENDING.getCode());
        lu.set(MqMessage::getNextRetryTime, null);
        lu.set(MqMessage::getUpdateTime, DateUtils.getNowDate());
        lu.eq(MqMessage::getId, id);
        lu.eq(MqMessage::getMsgStatus, MqMessageStatusEnum.RETRY.getCode());
        return lu.update();
    }

    @Override
    public List<MqMessage> listDispatchable(Long pipelineId, int limit) {
        PlusLambdaQuery<MqMessage> lqw = PlusLambdaQuery.of();
        // 只取投递需要的字段：队列里传的是 id，不需要把 payload 读出来再丢掉
        lqw.select(MqMessage::getId, MqMessage::getPipelineId, MqMessage::getTopicName, MqMessage::getMsgKey);
        lqw.eq(MqMessage::getPipelineId, pipelineId);
        lqw.eq(MqMessage::getMsgStatus, MqMessageStatusEnum.PENDING.getCode());
        lqw.orderByAsc(MqMessage::getProduceTime);
        lqw.last("limit " + limit);
        return list(lqw);
    }

    @Override
    public List<MqMessage> listDueRetry(Long pipelineId, Date now, int limit) {
        PlusLambdaQuery<MqMessage> lqw = PlusLambdaQuery.of();
        lqw.select(MqMessage::getId, MqMessage::getPipelineId, MqMessage::getTopicName, MqMessage::getMsgKey);
        lqw.eq(MqMessage::getPipelineId, pipelineId);
        lqw.eq(MqMessage::getMsgStatus, MqMessageStatusEnum.RETRY.getCode());
        lqw.le(MqMessage::getNextRetryTime, now);
        lqw.orderByAsc(MqMessage::getNextRetryTime);
        lqw.last("limit " + limit);
        return list(lqw);
    }

    @Override
    public int replayOne(Long id) {
        PlusLambdaUpdate<MqMessage> lu = lambdaUpdate();
        lu.set(MqMessage::getMsgStatus, MqMessageStatusEnum.PENDING.getCode());
        lu.set(MqMessage::getRetryCount, 0);
        lu.set(MqMessage::getFailReason, null);
        lu.set(MqMessage::getFailDetail, null);
        lu.set(MqMessage::getNextRetryTime, null);
        lu.set(MqMessage::getConsumeStartTime, null);
        lu.set(MqMessage::getConsumeTime, null);
        lu.set(MqMessage::getUpdateTime, DateUtils.getNowDate());
        lu.eq(MqMessage::getId, id);
        lu.eq(MqMessage::getMsgStatus, MqMessageStatusEnum.FINAL_FAILED.getCode());
        return lu.update();
    }

    @Override
    public int deleteExpiredFinal(Long pipelineId, Date before) {
        PlusLambdaQuery<MqMessage> lqw = PlusLambdaQuery.of();
        lqw.eq(MqMessage::getPipelineId, pipelineId);
        lqw.in(MqMessage::getMsgStatus, MqMessageStatusEnum.finalCodes());
        lqw.lt(MqMessage::getProduceTime, before);
        // @TableLogic 会把 delete 变成逻辑删除：保留 is_deleted=1 的痕迹便于事后追溯，
        // 真正回收磁盘空间由 DBA 归档脚本负责，应用层不物理删除业务数据
        return delete(lqw);
    }

    @Override
    public List<MqMessage> listConsumedDurations(Date begin, Date end) {
        PlusLambdaQuery<MqMessage> lqw = PlusLambdaQuery.of();
        lqw.select(MqMessage::getConsumeStartTime, MqMessage::getConsumeTime);
        lqw.eq(MqMessage::getMsgStatus, MqMessageStatusEnum.CONSUMED.getCode());
        lqw.between(MqMessage::getConsumeTime, begin, end);
        return list(lqw);
    }

    @Override
    public List<MqMessage> listProduceTimes(Long pipelineId, Date begin, Date end) {
        PlusLambdaQuery<MqMessage> lqw = PlusLambdaQuery.of();
        lqw.select(MqMessage::getProduceTime);
        lqw.eq(MqMessage::getPipelineId, pipelineId);
        lqw.between(MqMessage::getProduceTime, begin, end);
        return list(lqw);
    }

    @Override
    public List<MqMessage> listConsumeTimes(Long pipelineId, Date begin, Date end) {
        PlusLambdaQuery<MqMessage> lqw = PlusLambdaQuery.of();
        lqw.select(MqMessage::getConsumeTime);
        lqw.eq(MqMessage::getPipelineId, pipelineId);
        lqw.eq(MqMessage::getMsgStatus, MqMessageStatusEnum.CONSUMED.getCode());
        lqw.between(MqMessage::getConsumeTime, begin, end);
        return list(lqw);
    }

    /**
     * count 返回包装类型，这里统一兜底为 0，避免调用方到处判空。
     */
    private static long nvl(Long value) {
        return value == null ? 0L : value;
    }
}
