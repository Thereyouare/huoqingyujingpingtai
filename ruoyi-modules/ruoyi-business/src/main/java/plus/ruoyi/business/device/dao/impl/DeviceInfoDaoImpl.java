package plus.ruoyi.business.device.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.device.dao.IDeviceInfoDao;
import plus.ruoyi.business.device.domain.DeviceInfo;
import plus.ruoyi.business.device.domain.bo.DeviceInfoBo;
import plus.ruoyi.business.device.mapper.DeviceInfoMapper;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Map;

/**
 * 设备信息数据访问实现
 *
 */
@Repository
public class DeviceInfoDaoImpl extends BaseDaoImpl<DeviceInfoMapper, DeviceInfo> implements IDeviceInfoDao {

    /**
     * 根据业务对象构建设备查询条件。
     *
     * @param bo 查询参数，允许各字段为空
     * @return 设备查询条件
     */
    @Override
    public PlusLambdaQuery<DeviceInfo> buildQueryWrapper(DeviceInfoBo bo) {
        Map<String, Object> params = bo.getParams();
        PlusLambdaQuery<DeviceInfo> lqw = PlusLambdaQuery.of();
        // 4.1：按设备分组筛选（分组关系子查询）
        if (bo.getGroupId() != null) {
            lqw.inSql(DeviceInfo::getId,
                "SELECT device_id FROM b_device_group_item WHERE group_id = " + bo.getGroupId());
        }
        lqw.eq(DeviceInfo::getId, bo.getId());
        lqw.eq(DeviceInfo::getMemberKey, bo.getMemberKey());
        lqw.like(DeviceInfo::getDeviceId, bo.getDeviceId());
        lqw.like(DeviceInfo::getDeviceName, bo.getDeviceName());
        lqw.eq(DeviceInfo::getDeviceType, bo.getDeviceType());
        lqw.eq(DeviceInfo::getOnlineStatus, bo.getOnlineStatus());
        lqw.eq(DeviceInfo::getDeviceStatus, bo.getDeviceStatus());
        lqw.eq(DeviceInfo::getAreaCode, bo.getAreaCode());
        lqw.like(DeviceInfo::getFactoryName, bo.getFactoryName());
        lqw.between(DeviceInfo::getCreateTime, params.get("beginCreateTime"), params.get("endCreateTime"));

        String searchValue = bo.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.and(w -> w
                .likeCast(DeviceInfo::getId, searchValue)
                .or().like(DeviceInfo::getMemberKey, searchValue)
                .or().like(DeviceInfo::getDeviceId, searchValue)
                .or().like(DeviceInfo::getDeviceName, searchValue)
                .or().like(DeviceInfo::getAreaCode, searchValue)
                .or().like(DeviceInfo::getAddress, searchValue)
                .or().like(DeviceInfo::getDeviceModel, searchValue)
                .or().like(DeviceInfo::getFactoryCode, searchValue)
                .or().like(DeviceInfo::getFactoryName, searchValue)
            );
        }
        return lqw;
    }

    /**
     * 判断视频云租户下的设备编码是否已经存在。
     *
     * @param memberKey 视频云租户唯一识别码
     * @param deviceId  设备编码
     * @param excludeId 修改时需要排除的主键，新增时传null
     * @return 存在返回true，否则返回false
     */
    @Override
    public boolean existsByMemberKeyAndDeviceId(String memberKey, String deviceId, Long excludeId) {
        PlusLambdaQuery<DeviceInfo> lqw = PlusLambdaQuery.of(DeviceInfo.class)
            .eq(DeviceInfo::getMemberKey, memberKey)
            .eq(DeviceInfo::getDeviceId, deviceId);
        if (excludeId != null) {
            lqw.ne(DeviceInfo::getId, excludeId);
        }
        return exists(lqw);
    }
}
