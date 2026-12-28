package plus.ruoyi.business.device.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.device.dao.IDeviceInspectPolicyDao;
import plus.ruoyi.business.device.domain.DeviceInspectPolicy;
import plus.ruoyi.business.device.domain.bo.DeviceInspectPolicyBo;
import plus.ruoyi.business.device.mapper.DeviceInspectPolicyMapper;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 设备巡检策略数据访问实现
 *
 */
@Repository
public class DeviceInspectPolicyDaoImpl extends BaseDaoImpl<DeviceInspectPolicyMapper, DeviceInspectPolicy>
    implements IDeviceInspectPolicyDao {

    /**
     * 构建巡检策略查询条件。
     *
     * @param bo 查询参数，允许各字段为空
     * @return 策略查询条件
     */
    @Override
    public PlusLambdaQuery<DeviceInspectPolicy> buildQueryWrapper(DeviceInspectPolicyBo bo) {
        Map<String, Object> params = bo.getParams();
        PlusLambdaQuery<DeviceInspectPolicy> lqw = PlusLambdaQuery.of();
        lqw.eq(DeviceInspectPolicy::getId, bo.getId());
        lqw.like(DeviceInspectPolicy::getPolicyName, bo.getPolicyName());
        lqw.eq(DeviceInspectPolicy::getJudgeMode, bo.getJudgeMode());
        lqw.eq(DeviceInspectPolicy::getStatus, bo.getStatus());
        lqw.between(DeviceInspectPolicy::getCreateTime, params.get("beginCreateTime"), params.get("endCreateTime"));

        String searchValue = bo.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.and(w -> w
                .like(DeviceInspectPolicy::getPolicyName, searchValue)
                .or().like(DeviceInspectPolicy::getRemark, searchValue)
            );
        }
        return lqw;
    }

    /**
     * 判断策略名称是否已经存在。
     *
     * @param policyName 策略名称
     * @param excludeId  修改时需要排除的主键，新增时传null
     * @return 存在返回true，否则返回false
     */
    @Override
    public boolean existsByPolicyName(String policyName, Long excludeId) {
        PlusLambdaQuery<DeviceInspectPolicy> lqw = PlusLambdaQuery.of(DeviceInspectPolicy.class)
            .eq(DeviceInspectPolicy::getPolicyName, policyName);
        if (excludeId != null) {
            lqw.ne(DeviceInspectPolicy::getId, excludeId);
        }
        return exists(lqw);
    }

    /**
     * 查询全部启用状态的策略（定时任务用）。
     *
     * @return 启用状态的策略列表
     */
    @Override
    public List<DeviceInspectPolicy> listEnabled() {
        return list(PlusLambdaQuery.of(DeviceInspectPolicy.class)
            .eq(DeviceInspectPolicy::getStatus, "1"));
    }

    /**
     * 按主键批量查询策略。
     *
     * @param ids 策略主键集合
     * @return 策略列表
     */
    @Override
    public List<DeviceInspectPolicy> listPoliciesByIds(Collection<Long> ids) {
        return listByIds(ids);
    }
}
