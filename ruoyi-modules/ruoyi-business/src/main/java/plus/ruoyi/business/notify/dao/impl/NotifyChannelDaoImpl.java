package plus.ruoyi.business.notify.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.notify.dao.INotifyChannelDao;
import plus.ruoyi.business.notify.domain.NotifyChannel;
import plus.ruoyi.business.notify.domain.bo.NotifyChannelBo;
import plus.ruoyi.business.notify.mapper.NotifyChannelMapper;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 通知渠道配置数据访问实现
 *
 */
@Repository
public class NotifyChannelDaoImpl extends BaseDaoImpl<NotifyChannelMapper, NotifyChannel> implements INotifyChannelDao {

    /**
     * 根据业务对象构建通知渠道查询条件。
     *
     * @param bo 查询参数，允许各字段为空
     * @return 通知渠道查询条件
     */
    @Override
    public PlusLambdaQuery<NotifyChannel> buildQueryWrapper(NotifyChannelBo bo) {
        PlusLambdaQuery<NotifyChannel> lqw = PlusLambdaQuery.of();
        lqw.eq(NotifyChannel::getId, bo.getId());
        lqw.like(NotifyChannel::getChannelName, bo.getChannelName());
        lqw.eq(NotifyChannel::getChannelType, bo.getChannelType());
        lqw.eq(NotifyChannel::getChannelStatus, bo.getChannelStatus());
        lqw.orderByAsc(NotifyChannel::getDegradeOrder);
        lqw.orderByAsc(NotifyChannel::getId);

        String searchValue = bo.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.and(w -> w
                .like(NotifyChannel::getChannelName, searchValue)
                .or().like(NotifyChannel::getRemark, searchValue)
            );
        }
        return lqw;
    }

    /**
     * 查询启用状态的渠道列表（按降级顺序升序）。
     *
     * @return 启用渠道列表
     */
    @Override
    public List<NotifyChannel> listEnabled() {
        PlusLambdaQuery<NotifyChannel> lqw = PlusLambdaQuery.of();
        lqw.eq(NotifyChannel::getChannelStatus, 1);
        lqw.orderByAsc(NotifyChannel::getDegradeOrder);
        lqw.orderByAsc(NotifyChannel::getId);
        return list(lqw);
    }

    /**
     * 判断渠道名称是否已经存在。
     *
     * @param channelName 渠道名称
     * @param excludeId   修改时需要排除的主键，新增时传null
     * @return 存在返回true，否则返回false
     */
    @Override
    public boolean existsByChannelName(String channelName, Long excludeId) {
        PlusLambdaQuery<NotifyChannel> lqw = PlusLambdaQuery.of();
        lqw.eq(NotifyChannel::getChannelName, channelName);
        if (excludeId != null) {
            lqw.ne(NotifyChannel::getId, excludeId);
        }
        return exists(lqw);
    }

    /**
     * 判断渠道类型是否已经有一行（一种类型只允许一行）。
     *
     * @param channelType 渠道类型
     * @param excludeId   修改时需要排除的主键，新增时传null
     * @return 存在返回true
     */
    @Override
    public boolean existsByChannelType(String channelType, Long excludeId) {
        PlusLambdaQuery<NotifyChannel> lqw = PlusLambdaQuery.of();
        lqw.eq(NotifyChannel::getChannelType, channelType);
        if (excludeId != null) {
            lqw.ne(NotifyChannel::getId, excludeId);
        }
        return exists(lqw);
    }

    /**
     * 按渠道类型取渠道行。
     *
     * @param channelType 渠道类型
     * @return 渠道，不存在返回 null
     */
    @Override
    public NotifyChannel getByType(String channelType) {
        PlusLambdaQuery<NotifyChannel> lqw = PlusLambdaQuery.of();
        lqw.eq(NotifyChannel::getChannelType, channelType);
        List<NotifyChannel> list = list(lqw);
        return list.isEmpty() ? null : list.get(0);
    }
}
