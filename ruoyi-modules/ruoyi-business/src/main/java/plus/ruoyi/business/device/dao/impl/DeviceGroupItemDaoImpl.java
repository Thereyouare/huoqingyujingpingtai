package plus.ruoyi.business.device.dao.impl;

import cn.hutool.core.collection.CollUtil;
import org.springframework.stereotype.Repository;
import plus.ruoyi.business.device.dao.IDeviceGroupItemDao;
import plus.ruoyi.business.device.domain.DeviceGroupItem;
import plus.ruoyi.business.device.mapper.DeviceGroupItemMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Collection;
import java.util.List;

/**
 * 设备分组明细数据访问实现
 *
 */
@Repository
public class DeviceGroupItemDaoImpl extends BaseDaoImpl<DeviceGroupItemMapper, DeviceGroupItem> implements IDeviceGroupItemDao {

    /**
     * 查询分组下的全部明细。
     *
     * @param groupId 分组id
     * @return 分组明细列表
     */
    @Override
    public List<DeviceGroupItem> listByGroupId(Long groupId) {
        return list(PlusLambdaQuery.of(DeviceGroupItem.class)
            .eq(DeviceGroupItem::getGroupId, groupId));
    }

    /**
     * 查询多个分组下的全部明细。
     *
     * @param groupIds 分组id集合
     * @return 分组明细列表
     */
    @Override
    public List<DeviceGroupItem> listByGroupIds(Collection<Long> groupIds) {
        if (CollUtil.isEmpty(groupIds)) {
            return List.of();
        }
        return list(PlusLambdaQuery.of(DeviceGroupItem.class)
            .in(DeviceGroupItem::getGroupId, groupIds));
    }

    /**
     * 查询分组下已经存在的设备id集合。
     *
     * @param groupId   分组id
     * @param deviceIds 设备id集合
     * @return 已存在的设备id列表
     */
    @Override
    public List<Long> listExistingDeviceIds(Long groupId, Collection<Long> deviceIds) {
        if (CollUtil.isEmpty(deviceIds)) {
            return List.of();
        }
        return mapList(PlusLambdaQuery.of(DeviceGroupItem.class)
            .select(DeviceGroupItem::getDeviceId)
            .eq(DeviceGroupItem::getGroupId, groupId)
            .in(DeviceGroupItem::getDeviceId, deviceIds), obj -> (Long) obj);
    }

    /**
     * 查询设备所在的分组明细（告警路由用：设备 → 分组）。
     *
     * @param deviceId 设备主键id
     * @return 该设备所在的分组明细列表
     */
    @Override
    public List<DeviceGroupItem> listByDeviceId(Long deviceId) {
        if (deviceId == null) {
            return List.of();
        }
        return list(PlusLambdaQuery.of(DeviceGroupItem.class)
            .eq(DeviceGroupItem::getDeviceId, deviceId));
    }

    /**
     * 查询多个设备所在的分组明细（设备列表填充所属分组用）。
     *
     * @param deviceIds 设备主键id集合
     * @return 分组明细列表
     */
    @Override
    public List<DeviceGroupItem> listByDeviceIds(Collection<Long> deviceIds) {
        if (CollUtil.isEmpty(deviceIds)) {
            return List.of();
        }
        return list(PlusLambdaQuery.of(DeviceGroupItem.class)
            .in(DeviceGroupItem::getDeviceId, deviceIds));
    }

    /**
     * 删除分组下的全部明细。
     *
     * @param groupIds 分组id集合
     * @return 影响行数
     */
    @Override
    public int deleteByGroupIds(Collection<Long> groupIds) {
        if (CollUtil.isEmpty(groupIds)) {
            return 0;
        }
        return delete(PlusLambdaQuery.of(DeviceGroupItem.class)
            .in(DeviceGroupItem::getGroupId, groupIds));
    }
}
