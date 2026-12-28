package plus.ruoyi.business.mq.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.mq.dao.IMqActionLogDao;
import plus.ruoyi.business.mq.domain.MqActionLog;
import plus.ruoyi.business.mq.mapper.MqActionLogMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 消息处置留痕数据访问实现。
 *
 */
@Repository
public class MqActionLogDaoImpl extends BaseDaoImpl<MqActionLogMapper, MqActionLog> implements IMqActionLogDao {

    @Override
    public PlusLambdaQuery<MqActionLog> buildQueryWrapper(Long msgId) {
        PlusLambdaQuery<MqActionLog> lqw = PlusLambdaQuery.of();
        lqw.eq(MqActionLog::getMsgId, msgId);
        lqw.orderByDesc(MqActionLog::getCreateTime);
        return lqw;
    }

    @Override
    public List<MqActionLog> listByMsgId(Long msgId, int limit) {
        PlusLambdaQuery<MqActionLog> lqw = buildQueryWrapper(msgId);
        lqw.last("limit " + limit);
        return list(lqw);
    }
}
