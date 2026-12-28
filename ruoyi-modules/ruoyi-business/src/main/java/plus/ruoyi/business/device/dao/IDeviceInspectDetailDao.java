package plus.ruoyi.business.device.dao;

import plus.ruoyi.business.device.domain.DeviceInspectDetail;
import plus.ruoyi.business.device.domain.bo.DeviceInspectDetailBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * 设备巡检明细DAO接口
 *
 */
public interface IDeviceInspectDetailDao extends IBaseDao<DeviceInspectDetail> {

    /**
     * 构建巡检明细查询条件。
     *
     * @param bo 查询参数，允许各字段为空
     * @return 明细查询条件
     */
    PlusLambdaQuery<DeviceInspectDetail> buildQueryWrapper(DeviceInspectDetailBo bo);

    /**
     * 查询某条巡检记录下的全部明细。
     *
     * @param recordId 巡检记录ID
     * @return 明细列表
     */
    List<DeviceInspectDetail> listByRecordId(Long recordId);

    /**
     * 查询多条巡检记录下的全部明细。
     *
     * @param recordIds 巡检记录ID集合
     * @return 明细列表
     */
    List<DeviceInspectDetail> listByRecordIds(Collection<Long> recordIds);

    /**
     * 查询某设备在指定时间之后已生成工单的明细（重复抑制窗口判定用）。
     *
     * @param deviceIds 设备ID集合（同一策略覆盖的设备）
     * @param from      起始时间（含）
     * @return 已生成工单的明细列表
     */
    List<DeviceInspectDetail> listOrderedSince(Collection<Long> deviceIds, LocalDateTime from);

    /**
     * 查询某设备在指定时间之后的巡检明细（设备维度查执行历史用）。
     * <p>
     * 巡检记录本身是按策略+轮次存的，设备视角只能从明细这一侧反查：
     * 明细里每台设备每轮一条，「这台设备被巡检过哪些轮次」就是明细的 recordId 集合。
     * 只按 createTime 过滤不按结束状态过滤——记录还在执行中也要能被设备看到。
     *
     * @param deviceId 设备ID
     * @param from     起始时间（含，按明细创建时间）
     * @return 明细列表，按创建时间倒序
     */
    List<DeviceInspectDetail> listByDeviceSince(Long deviceId, LocalDateTime from);
}
