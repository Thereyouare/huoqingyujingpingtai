package plus.ruoyi.business.device.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.device.dao.IDeviceInspectDetailDao;
import plus.ruoyi.business.device.domain.DeviceInspectDetail;
import plus.ruoyi.business.device.domain.bo.DeviceInspectDetailBo;
import plus.ruoyi.business.device.mapper.DeviceInspectDetailMapper;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 设备巡检明细数据访问实现
 *
 */
@Repository
public class DeviceInspectDetailDaoImpl extends BaseDaoImpl<DeviceInspectDetailMapper, DeviceInspectDetail>
    implements IDeviceInspectDetailDao {

    /**
     * 构建巡检明细查询条件。
     *
     * @param bo 查询参数，允许各字段为空
     * @return 明细查询条件
     */
    @Override
    public PlusLambdaQuery<DeviceInspectDetail> buildQueryWrapper(DeviceInspectDetailBo bo) {
        Map<String, Object> params = bo.getParams();
        PlusLambdaQuery<DeviceInspectDetail> lqw = PlusLambdaQuery.of();
        lqw.eq(DeviceInspectDetail::getRecordId, bo.getRecordId());
        lqw.eq(DeviceInspectDetail::getDeviceId, bo.getDeviceId());
        lqw.eq(DeviceInspectDetail::getAbnormal, bo.getAbnormal());
        lqw.eq(DeviceInspectDetail::getSuppressed, bo.getSuppressed());
        lqw.between(DeviceInspectDetail::getCreateTime, params.get("beginCreateTime"), params.get("endCreateTime"));

        String searchValue = bo.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.and(w -> w
                .like(DeviceInspectDetail::getDeviceName, searchValue)
                .or().like(DeviceInspectDetail::getDeviceCode, searchValue)
                .or().like(DeviceInspectDetail::getGroupName, searchValue)
                .or().like(DeviceInspectDetail::getHitReason, searchValue)
            );
        }
        return lqw;
    }

    /**
     * 查询某条巡检记录下的全部明细。
     *
     * @param recordId 巡检记录ID
     * @return 明细列表
     */
    @Override
    public List<DeviceInspectDetail> listByRecordId(Long recordId) {
        return list(PlusLambdaQuery.of(DeviceInspectDetail.class)
            .eq(DeviceInspectDetail::getRecordId, recordId));
    }

    /**
     * 查询多条巡检记录下的全部明细。
     *
     * @param recordIds 巡检记录ID集合
     * @return 明细列表
     */
    @Override
    public List<DeviceInspectDetail> listByRecordIds(Collection<Long> recordIds) {
        if (recordIds == null || recordIds.isEmpty()) {
            return List.of();
        }
        return list(PlusLambdaQuery.of(DeviceInspectDetail.class)
            .in(DeviceInspectDetail::getRecordId, recordIds));
    }

    /**
     * 查询指定设备集合在时间之后已生成工单的明细（重复抑制窗口判定用）。
     * <p>
     * 只查 work_order_id 非空的明细，即上一轮巡检确实建过单的设备，
     * 这些设备在抑制窗口内不再重复建单。
     *
     * @param deviceIds 设备ID集合
     * @param from      起始时间（含）
     * @return 已生成工单的明细列表
     */
    @Override
    public List<DeviceInspectDetail> listOrderedSince(Collection<Long> deviceIds, LocalDateTime from) {
        if (deviceIds == null || deviceIds.isEmpty()) {
            return List.of();
        }
        PlusLambdaQuery<DeviceInspectDetail> lqw = PlusLambdaQuery.of(DeviceInspectDetail.class)
            .in(DeviceInspectDetail::getDeviceId, deviceIds)
            .ge(DeviceInspectDetail::getCreateTime, from)
            .isNotNull(DeviceInspectDetail::getWorkOrderId);
        return list(lqw);
    }

    /**
     * 查询某设备在指定时间之后的巡检明细（设备维度查执行历史用）。
     *
     * @param deviceId 设备ID
     * @param from     起始时间（含，按明细创建时间）
     * @return 明细列表，按创建时间倒序
     */
    @Override
    public List<DeviceInspectDetail> listByDeviceSince(Long deviceId, LocalDateTime from) {
        if (deviceId == null) {
            return List.of();
        }
        PlusLambdaQuery<DeviceInspectDetail> lqw = PlusLambdaQuery.of(DeviceInspectDetail.class);
        lqw.eq(DeviceInspectDetail::getDeviceId, deviceId);
        lqw.ge(DeviceInspectDetail::getCreateTime, from);
        lqw.orderByDesc(DeviceInspectDetail::getCreateTime);
        return list(lqw);
    }
}
