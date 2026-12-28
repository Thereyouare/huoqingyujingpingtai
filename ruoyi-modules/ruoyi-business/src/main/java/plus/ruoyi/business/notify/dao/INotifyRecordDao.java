package plus.ruoyi.business.notify.dao;

import plus.ruoyi.business.notify.domain.NotifyRecord;
import plus.ruoyi.business.notify.domain.bo.NotifyRecordBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Date;

/**
 * 通知发送记录DAO接口
 *
 */
public interface INotifyRecordDao extends IBaseDao<NotifyRecord> {

    /**
     * 根据业务对象构建发送记录查询条件。
     *
     * @param bo 查询参数，允许各字段为空
     * @return 发送记录查询条件
     */
    PlusLambdaQuery<NotifyRecord> buildQueryWrapper(NotifyRecordBo bo);

    /**
     * 判断指定业务对象与渠道在时间点之后是否已有成功的发送记录（去重检查用）。
     *
     * @param eventType 事件类型
     * @param bizId     业务主键
     * @param channelId 渠道id
     * @param after     时间下限（含）
     * @return 存在返回true
     */
    boolean existsSuccessSince(String eventType, Long bizId, Long channelId, Date after);
}
