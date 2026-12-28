package plus.ruoyi.business.framestrategy.dao;

import plus.ruoyi.business.framestrategy.domain.FrameChannelState;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;

import java.util.Collection;
import java.util.List;

/**
 * 抽帧通道运行态数据访问接口
 *
 */
public interface IFrameChannelStateDao extends IBaseDao<FrameChannelState> {

    /**
     * 按设备主键取运行态
     *
     * @param deviceId 设备主键
     * @return 运行态，不存在返回 null
     */
    FrameChannelState getByDeviceId(Long deviceId);

    /**
     * 批量取运行态（调度预取用）
     *
     * @param deviceIds 设备主键集合
     * @return 运行态列表
     */
    List<FrameChannelState> listByDeviceIds(Collection<Long> deviceIds);

    /**
     * 取全部运行态（总览 / 调度页一次性加载）
     *
     * @return 运行态列表
     */
    List<FrameChannelState> listAllState();
}
