package plus.ruoyi.business.device.service;

import plus.ruoyi.business.device.domain.bo.DeviceGroupAssignBo;
import plus.ruoyi.business.device.domain.bo.DeviceGroupBo;
import plus.ruoyi.business.device.domain.vo.DeviceGroupVo;
import plus.ruoyi.business.device.domain.vo.DeviceInfoVo;
import plus.ruoyi.business.device.domain.vo.GroupFrameStrategyVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.Collection;
import java.util.List;

/**
 * 设备分组服务接口
 *
 */
public interface IDeviceGroupService {

    /**
     * 分页查询设备分组。
     *
     * @param bo        查询条件，字段均可为空
     * @param pageQuery 分页和排序参数
     * @return 设备分组分页数据，含每组设备数量
     */
    PageResult<DeviceGroupVo> page(DeviceGroupBo bo, PageQuery pageQuery);

    /**
     * 获取设备分组详细信息。
     *
     * @param id 分组主键
     * @return 分组详情，不存在时数据为null
     */
    DeviceGroupVo get(Long id);

    /**
     * 查询全部分组列表（下拉选择用）。
     *
     * @return 全部分组列表，含每组设备数量
     */
    List<DeviceGroupVo> list();

    /**
     * 新增设备分组。
     *
     * @param bo 分组信息
     * @return 新增分组主键，名称重复时返回业务错误
     */
    Long add(DeviceGroupBo bo);

    /**
     * 修改设备分组。
     *
     * @param bo 分组信息，主键不能为空
     * @return 修改状态，分组不存在或名称重复时返回业务错误
     */
    int update(DeviceGroupBo bo);

    /**
     * 批量删除设备分组，同时移除分组下全部设备关联。
     *
     * @param ids 分组主键集合
     * @return 影响行数
     */
    int batchDelete(Collection<Long> ids);

    /**
     * 查询分组下的设备列表。
     *
     * @param groupId 分组主键
     * @return 分组内设备列表，含每台设备的生效抽帧策略与来源
     */
    List<DeviceInfoVo> listGroupDevices(Long groupId);

    /**
     * 查询覆盖某分组的抽帧策略。
     * <p>
     * 口径与调度一致：分组挂了生效策略则取最早创建的那条，否则回落全局默认策略。
     *
     * @param groupId 分组主键
     * @return 覆盖情况；连全局策略都没有时 covered=false
     */
    GroupFrameStrategyVo getFrameStrategy(Long groupId);

    /**
     * 批量添加设备到分组。
     *
     * @param bo 分组id和设备id集合
     * @return 实际新增关联数量
     */
    int addDevices(DeviceGroupAssignBo bo);

    /**
     * 从分组批量移除设备。
     *
     * @param bo 分组id和设备id集合
     * @return 实际移除关联数量
     */
    int removeDevices(DeviceGroupAssignBo bo);
}
