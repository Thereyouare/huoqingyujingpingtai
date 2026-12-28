package plus.ruoyi.business.notify.dao;

import plus.ruoyi.business.notify.domain.NotifyChannel;
import plus.ruoyi.business.notify.domain.bo.NotifyChannelBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 通知渠道配置DAO接口
 *
 */
public interface INotifyChannelDao extends IBaseDao<NotifyChannel> {

    /**
     * 根据业务对象构建通知渠道查询条件。
     *
     * @param bo 查询参数，允许各字段为空
     * @return 通知渠道查询条件
     */
    PlusLambdaQuery<NotifyChannel> buildQueryWrapper(NotifyChannelBo bo);

    /**
     * 查询启用状态的渠道列表（按降级顺序升序）。
     *
     * @return 启用渠道列表
     */
    List<NotifyChannel> listEnabled();

    /**
     * 判断渠道名称是否已经存在。
     *
     * @param channelName 渠道名称
     * @param excludeId   修改时需要排除的主键，新增时传null
     * @return 存在返回true，否则返回false
     */
    boolean existsByChannelName(String channelName, Long excludeId);

    /**
     * 判断渠道类型是否已经有一行（一种类型只允许一行）。
     *
     * @param channelType 渠道类型
     * @param excludeId   修改时需要排除的主键，新增时传null
     * @return 存在返回true
     */
    boolean existsByChannelType(String channelType, Long excludeId);

    /**
     * 按渠道类型取渠道行。
     *
     * @param channelType 渠道类型
     * @return 渠道，不存在返回 null
     */
    NotifyChannel getByType(String channelType);
}
