package plus.ruoyi.business.device.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.device.dao.IDeviceGroupDao;
import plus.ruoyi.business.device.domain.DeviceGroup;
import plus.ruoyi.business.device.domain.bo.DeviceGroupBo;
import plus.ruoyi.business.device.mapper.DeviceGroupMapper;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Map;

/**
 * 设备分组数据访问实现
 *
 */
@Repository
public class DeviceGroupDaoImpl extends BaseDaoImpl<DeviceGroupMapper, DeviceGroup> implements IDeviceGroupDao {

    /**
     * 根据业务对象构建设备分组查询条件。
     *
     * @param bo 查询参数，允许各字段为空
     * @return 设备分组查询条件
     */
    @Override
    public PlusLambdaQuery<DeviceGroup> buildQueryWrapper(DeviceGroupBo bo) {
        Map<String, Object> params = bo.getParams();
        PlusLambdaQuery<DeviceGroup> lqw = PlusLambdaQuery.of();
        lqw.eq(DeviceGroup::getId, bo.getId());
        lqw.like(DeviceGroup::getGroupName, bo.getGroupName());
        lqw.between(DeviceGroup::getCreateTime, params.get("beginCreateTime"), params.get("endCreateTime"));

        String searchValue = bo.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.and(w -> w
                .like(DeviceGroup::getGroupName, searchValue)
                .or().like(DeviceGroup::getRemark, searchValue)
            );
        }
        return lqw;
    }

    /**
     * 判断分组名称是否已经存在。
     *
     * @param groupName 分组名称
     * @param excludeId 修改时需要排除的主键，新增时传null
     * @return 存在返回true，否则返回false
     */
    @Override
    public boolean existsByGroupName(String groupName, Long excludeId) {
        PlusLambdaQuery<DeviceGroup> lqw = PlusLambdaQuery.of(DeviceGroup.class)
            .eq(DeviceGroup::getGroupName, groupName);
        if (excludeId != null) {
            lqw.ne(DeviceGroup::getId, excludeId);
        }
        return exists(lqw);
    }
}
