package plus.ruoyi.business.device.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.device.dao.IDeviceInspectRecordDao;
import plus.ruoyi.business.device.domain.DeviceInspectRecord;
import plus.ruoyi.business.device.domain.bo.DeviceInspectRecordBo;
import plus.ruoyi.business.device.mapper.DeviceInspectRecordMapper;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 设备巡检记录数据访问实现
 *
 */
@Repository
public class DeviceInspectRecordDaoImpl extends BaseDaoImpl<DeviceInspectRecordMapper, DeviceInspectRecord>
    implements IDeviceInspectRecordDao {

    /**
     * 构建巡检记录查询条件。
     *
     * @param bo 查询参数，允许各字段为空
     * @return 记录查询条件
     */
    @Override
    public PlusLambdaQuery<DeviceInspectRecord> buildQueryWrapper(DeviceInspectRecordBo bo) {
        Map<String, Object> params = bo.getParams();
        PlusLambdaQuery<DeviceInspectRecord> lqw = PlusLambdaQuery.of();
        lqw.eq(DeviceInspectRecord::getPolicyId, bo.getPolicyId());
        lqw.like(DeviceInspectRecord::getPolicyName, bo.getPolicyName());
        lqw.eq(DeviceInspectRecord::getResult, bo.getResult());
        lqw.between(DeviceInspectRecord::getStartTime, params.get("beginTime"), params.get("endTime"));
        lqw.orderByDesc(DeviceInspectRecord::getStartTime);

        String searchValue = bo.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.and(w -> w
                .like(DeviceInspectRecord::getPolicyName, searchValue)
                .or().like(DeviceInspectRecord::getFailReason, searchValue)
            );
        }
        return lqw;
    }

    /**
     * 查询指定策略当天已执行的轮次数（用于计算本轮序号 round_no）。
     *
     * @param policyId 策略ID
     * @param dayStart 当天 00:00:00
     * @param dayEnd   次日 00:00:00
     * @return 当天已执行轮次
     */
    @Override
    public int countTodayRounds(Long policyId, LocalDateTime dayStart, LocalDateTime dayEnd) {
        PlusLambdaQuery<DeviceInspectRecord> lqw = PlusLambdaQuery.of(DeviceInspectRecord.class)
            .eq(DeviceInspectRecord::getPolicyId, policyId)
            .ge(DeviceInspectRecord::getStartTime, dayStart)
            .lt(DeviceInspectRecord::getStartTime, dayEnd);
        Long count = count(lqw);
        return count == null ? 0 : count.intValue();
    }

    /**
     * 查询某策略最近一次成功执行的记录。
     *
     * @param policyId 策略ID
     * @return 最近一条记录，不存在时返回null
     */
    @Override
    public DeviceInspectRecord getLatestByPolicy(Long policyId) {
        PlusLambdaQuery<DeviceInspectRecord> lqw = PlusLambdaQuery.of(DeviceInspectRecord.class)
            .eq(DeviceInspectRecord::getPolicyId, policyId)
            .orderByDesc(DeviceInspectRecord::getStartTime);
        List<DeviceInspectRecord> records = list(lqw);
        return records.isEmpty() ? null : records.get(0);
    }

    /**
     * 查询指定策略在时间范围内的记录（抑制窗口判定用）。
     *
     * @param policyId 策略ID
     * @param from     起始时间（含）
     * @return 记录列表，按开始时间倒序
     */
    @Override
    public List<DeviceInspectRecord> listByPolicySince(Long policyId, LocalDateTime from) {
        PlusLambdaQuery<DeviceInspectRecord> lqw = PlusLambdaQuery.of(DeviceInspectRecord.class)
            .eq(DeviceInspectRecord::getPolicyId, policyId)
            .ge(DeviceInspectRecord::getStartTime, from)
            .orderByDesc(DeviceInspectRecord::getStartTime);
        return list(lqw);
    }
}
