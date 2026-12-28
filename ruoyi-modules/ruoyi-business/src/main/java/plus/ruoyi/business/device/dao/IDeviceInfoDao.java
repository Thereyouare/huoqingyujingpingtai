package plus.ruoyi.business.device.dao;

import plus.ruoyi.business.device.domain.DeviceInfo;
import plus.ruoyi.business.device.domain.bo.DeviceInfoBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

/**
 * 设备信息DAO接口
 *
 */
public interface IDeviceInfoDao extends IBaseDao<DeviceInfo> {

    /**
     * 根据业务对象构建设备查询条件。
     *
     * @param bo 查询参数，允许各字段为空
     * @return 设备查询条件
     */
    PlusLambdaQuery<DeviceInfo> buildQueryWrapper(DeviceInfoBo bo);

    /**
     * 判断视频云租户下的设备编码是否已经存在。
     *
     * @param memberKey 视频云租户唯一识别码
     * @param deviceId  设备编码
     * @param excludeId 修改时需要排除的主键，新增时传null
     * @return 存在返回true，否则返回false
     */
    boolean existsByMemberKeyAndDeviceId(String memberKey, String deviceId, Long excludeId);
}
