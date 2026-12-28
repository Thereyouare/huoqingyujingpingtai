package plus.ruoyi.business.notify.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.notify.dao.INotifyRecordDao;
import plus.ruoyi.business.notify.domain.NotifyRecord;
import plus.ruoyi.business.notify.domain.bo.NotifyRecordBo;
import plus.ruoyi.business.notify.enums.NotifySendStatusEnum;
import plus.ruoyi.business.notify.mapper.NotifyRecordMapper;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Date;
import java.util.List;

/**
 * 通知发送记录数据访问实现
 *
 */
@Repository
public class NotifyRecordDaoImpl extends BaseDaoImpl<NotifyRecordMapper, NotifyRecord> implements INotifyRecordDao {

    /**
     * 根据业务对象构建发送记录查询条件。
     *
     * @param bo 查询参数，允许各字段为空
     * @return 发送记录查询条件
     */
    @Override
    public PlusLambdaQuery<NotifyRecord> buildQueryWrapper(NotifyRecordBo bo) {
        PlusLambdaQuery<NotifyRecord> lqw = PlusLambdaQuery.of();
        lqw.eq(NotifyRecord::getId, bo.getId());
        lqw.eq(NotifyRecord::getEventType, bo.getEventType());
        lqw.eq(NotifyRecord::getBizId, bo.getBizId());
        lqw.like(NotifyRecord::getBizNo, bo.getBizNo());
        lqw.eq(NotifyRecord::getChannelId, bo.getChannelId());
        lqw.eq(NotifyRecord::getChannelType, bo.getChannelType());
        lqw.eq(NotifyRecord::getSendStatus, bo.getSendStatus());
        lqw.between(NotifyRecord::getSendTime, bo.getBeginSendTime(), bo.getEndSendTime());
        lqw.orderByDesc(NotifyRecord::getSendTime);
        lqw.orderByDesc(NotifyRecord::getId);

        String searchValue = bo.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.and(w -> w
                .like(NotifyRecord::getBizNo, searchValue)
                .or().like(NotifyRecord::getChannelName, searchValue)
                .or().like(NotifyRecord::getReceiverInfo, searchValue)
                .or().likeCast(NotifyRecord::getId, searchValue)
            );
        }
        return lqw;
    }

    /**
     * 判断指定业务对象与渠道在时间点之后是否已有成功的发送记录（去重检查用）。
     *
     * @param eventType 事件类型
     * @param bizId     业务主键
     * @param channelId 渠道id
     * @param after     时间下限（含）
     * @return 存在返回true
     */
    @Override
    public boolean existsSuccessSince(String eventType, Long bizId, Long channelId, Date after) {
        PlusLambdaQuery<NotifyRecord> lqw = PlusLambdaQuery.of();
        lqw.eq(NotifyRecord::getEventType, eventType);
        lqw.eq(NotifyRecord::getBizId, bizId);
        lqw.eq(NotifyRecord::getChannelId, channelId);
        lqw.in(NotifyRecord::getSendStatus, List.of(
            NotifySendStatusEnum.SENT.intCode(), NotifySendStatusEnum.DELIVERED.intCode()));
        lqw.ge(NotifyRecord::getSendTime, after);
        return exists(lqw);
    }
}
