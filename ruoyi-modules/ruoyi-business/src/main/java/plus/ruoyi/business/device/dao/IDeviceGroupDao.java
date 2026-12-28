package plus.ruoyi.business.device.dao;

import plus.ruoyi.business.device.domain.DeviceGroup;
import plus.ruoyi.business.device.domain.bo.DeviceGroupBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

/**
 * 设备分组DAO接口
 *
 */
public interface IDeviceGroupDao extends IBaseDao<DeviceGroup> {

    /**
     * 根据业务对象构建设备分组查询条件。
     *
     * @param bo 查询参数，允许各字段为空
     * @return 设备分组查询条件
     */
    PlusLambdaQuery<DeviceGroup> buildQueryWrapper(DeviceGroupBo bo);

    /**
     * 判断分组名称是否已经存在。
     *
     * @param groupName 分组名称
     * @param excludeId 修改时需要排除的主键，新增时传null
     * @return 存在返回true，否则返回false
     */
    boolean existsByGroupName(String groupName, Long excludeId);
}
