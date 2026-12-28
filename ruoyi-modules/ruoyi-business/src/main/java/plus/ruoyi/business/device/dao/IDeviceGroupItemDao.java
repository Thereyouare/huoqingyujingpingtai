package plus.ruoyi.business.device.dao;

import plus.ruoyi.business.device.domain.DeviceGroupItem;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Collection;
import java.util.List;

/**
 * 设备分组明细DAO接口
 *
 */
public interface IDeviceGroupItemDao extends IBaseDao<DeviceGroupItem> {

    /**
     * 查询分组下的全部明细。
     *
     * @param groupId 分组id
     * @return 分组明细列表
     */
    List<DeviceGroupItem> listByGroupId(Long groupId);

    /**
     * 查询多个分组下的全部明细。
     *
     * @param groupIds 分组id集合
     * @return 分组明细列表
     */
    List<DeviceGroupItem> listByGroupIds(Collection<Long> groupIds);

    /**
     * 查询分组下已经存在的设备id集合。
     *
     * @param groupId   分组id
     * @param deviceIds 设备id集合
     * @return 已存在的设备id列表
     */
    List<Long> listExistingDeviceIds(Long groupId, Collection<Long> deviceIds);

    /**
     * 查询设备所在的分组明细（告警路由用：设备 → 分组）。
     *
     * @param deviceId 设备主键id
     * @return 该设备所在的分组明细列表
     */
    List<DeviceGroupItem> listByDeviceId(Long deviceId);

    /**
     * 查询多个设备所在的分组明细（设备列表填充所属分组用）。
     *
     * @param deviceIds 设备主键id集合
     * @return 分组明细列表
     */
    List<DeviceGroupItem> listByDeviceIds(Collection<Long> deviceIds);

    /**
     * 删除分组下的全部明细。
     *
     * @param groupIds 分组id集合
     * @return 影响行数
     */
    int deleteByGroupIds(Collection<Long> groupIds);
}
