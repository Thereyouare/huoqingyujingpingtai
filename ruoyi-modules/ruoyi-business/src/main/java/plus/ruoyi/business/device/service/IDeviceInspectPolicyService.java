package plus.ruoyi.business.device.service;

import plus.ruoyi.business.device.domain.bo.DeviceInspectPolicyBo;
import plus.ruoyi.business.device.domain.vo.DeviceGroupVo;
import plus.ruoyi.business.device.domain.vo.DeviceInspectPolicyVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.Collection;
import java.util.List;

/**
 * 设备巡检策略服务接口
 *
 */
public interface IDeviceInspectPolicyService {

    /**
     * 分页查询巡检策略。
     *
     * @param bo        查询条件，字段均可为空
     * @param pageQuery 分页和排序参数
     * @return 巡检策略分页数据，含关联分组与设备数量
     */
    PageResult<DeviceInspectPolicyVo> page(DeviceInspectPolicyBo bo, PageQuery pageQuery);

    /**
     * 获取巡检策略详细信息。
     *
     * @param id 策略主键
     * @return 策略详情，不存在时返回null
     */
    DeviceInspectPolicyVo get(Long id);

    /**
     * 新增巡检策略，并回写关联分组。
     *
     * @param bo 策略信息，groupIds 可空表示暂不关联分组
     * @return 新增策略主键，名称重复时返回业务错误
     */
    Long add(DeviceInspectPolicyBo bo);

    /**
     * 修改巡检策略，并同步关联分组。
     *
     * @param bo 策略信息，主键不能为空
     * @return 影响行数，名称重复时返回业务错误
     */
    int update(DeviceInspectPolicyBo bo);

    /**
     * 批量删除巡检策略，已关联分组的策略不允许删除。
     *
     * @param ids 策略主键集合
     * @return 影响行数
     */
    int batchDelete(Collection<Long> ids);

    /**
     * 查询可被当前策略关联的分组列表。
     * <p>
     * 已关联其他策略的分组不返回；编辑时当前策略已关联的分组会返回。
     *
     * @param policyId 当前策略主键，新增时可为null
     * @return 可用分组列表，含分组名称与设备数量
     */
    List<DeviceGroupVo> listAvailableGroups(Long policyId);

    /**
     * 查询巡检策略已关联的分组列表。
     *
     * @param policyId 策略主键
     * @return 关联分组列表
     */
    List<DeviceGroupVo> listPolicyGroups(Long policyId);

    /**
     * 查询全部已启用的巡检策略（定时任务使用）。
     *
     * @return 启用状态的策略列表
     */
    List<DeviceInspectPolicyVo> listEnabled();
}
