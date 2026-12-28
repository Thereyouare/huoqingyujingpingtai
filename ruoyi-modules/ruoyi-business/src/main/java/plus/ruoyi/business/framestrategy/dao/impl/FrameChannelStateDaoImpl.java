package plus.ruoyi.business.framestrategy.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.framestrategy.dao.IFrameChannelStateDao;
import plus.ruoyi.business.framestrategy.domain.FrameChannelState;
import plus.ruoyi.business.framestrategy.mapper.FrameChannelStateMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Collection;
import java.util.List;

/**
 * 抽帧通道运行态数据访问实现
 * <p>
 * 条件一律先声明带类型的 PlusLambdaQuery 再逐条追加（链式会让泛型推断成 Object）。
 *
 */
@Repository
public class FrameChannelStateDaoImpl extends BaseDaoImpl<FrameChannelStateMapper, FrameChannelState>
    implements IFrameChannelStateDao {

    @Override
    public FrameChannelState getByDeviceId(Long deviceId) {
        PlusLambdaQuery<FrameChannelState> lqw = PlusLambdaQuery.of();
        lqw.eq(FrameChannelState::getDeviceId, deviceId);
        return getOne(lqw, false);
    }

    @Override
    public List<FrameChannelState> listByDeviceIds(Collection<Long> deviceIds) {
        if (deviceIds == null || deviceIds.isEmpty()) {
            return List.of();
        }
        PlusLambdaQuery<FrameChannelState> lqw = PlusLambdaQuery.of();
        lqw.in(FrameChannelState::getDeviceId, deviceIds);
        return list(lqw);
    }

    @Override
    public List<FrameChannelState> listAllState() {
        return listAll();
    }
}
