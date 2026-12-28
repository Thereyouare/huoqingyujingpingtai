package plus.ruoyi.business.device.dao;

import plus.ruoyi.business.device.domain.DeviceInspectPolicy;
import plus.ruoyi.business.device.domain.bo.DeviceInspectPolicyBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Collection;
import java.util.List;

/**
 * 设备巡检策略DAO接口
 *
 */
public interface IDeviceInspectPolicyDao extends IBaseDao<DeviceInspectPolicy> {

    /**
     * 构建巡检策略查询条件。
     *
     * @param bo 查询参数，允许各字段为空
     * @return 策略查询条件
     */
    PlusLambdaQuery<DeviceInspectPolicy> buildQueryWrapper(DeviceInspectPolicyBo bo);

    /**
     * 判断策略名称是否已经存在。
     *
     * @param policyName 策略名称
     * @param excludeId  修改时需要排除的主键，新增时传null
     * @return 存在返回true，否则返回false
     */
    boolean existsByPolicyName(String policyName, Long excludeId);

    /**
     * 查询全部启用状态的策略（定时任务用）。
     *
     * @return 启用状态的策略列表
     */
    List<DeviceInspectPolicy> listEnabled();

    /**
     * 按主键批量查询策略。
     *
     * @param ids 策略主键集合
     * @return 策略列表
     */
    List<DeviceInspectPolicy> listPoliciesByIds(Collection<Long> ids);
}
