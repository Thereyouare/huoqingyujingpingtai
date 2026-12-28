package plus.ruoyi.business.mq.dao;

import plus.ruoyi.business.mq.domain.MqActionLog;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 消息处置留痕数据访问接口。
 * <p>
 * 留痕只增不改：没有 update/delete 方法，避免有人在业务代码里「顺手」改掉历史记录。
 *
 */
public interface IMqActionLogDao extends IBaseDao<MqActionLog> {

    /**
     * 构造留痕查询条件（详情弹窗按消息ID查一条时间轴）。
     *
     * @param msgId 消息ID
     * @return 组装好的查询条件（按操作时间倒序）
     */
    PlusLambdaQuery<MqActionLog> buildQueryWrapper(Long msgId);

    /**
     * 查询某条消息的处置留痕（按时间倒序）。
     *
     * @param msgId 消息ID
     * @param limit 最多返回条数（详情弹窗只展示最近若干条）
     * @return 留痕列表
     */
    List<MqActionLog> listByMsgId(Long msgId, int limit);
}
