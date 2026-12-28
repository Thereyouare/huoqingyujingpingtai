package plus.ruoyi.business.device.dao;

import plus.ruoyi.business.device.domain.DeviceInspectRecord;
import plus.ruoyi.business.device.domain.bo.DeviceInspectRecordBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 设备巡检记录DAO接口
 *
 */
public interface IDeviceInspectRecordDao extends IBaseDao<DeviceInspectRecord> {

    /**
     * 构建巡检记录查询条件。
     *
     * @param bo 查询参数，允许各字段为空
     * @return 记录查询条件
     */
    PlusLambdaQuery<DeviceInspectRecord> buildQueryWrapper(DeviceInspectRecordBo bo);

    /**
     * 查询指定策略当天已执行的轮次数（用于计算本轮序号 round_no）。
     *
     * @param policyId 策略ID
     * @param dayStart 当天 00:00:00
     * @param dayEnd   次日 00:00:00
     * @return 当天已执行轮次
     */
    int countTodayRounds(Long policyId, LocalDateTime dayStart, LocalDateTime dayEnd);

    /**
     * 查询某策略最近一次成功执行的记录。
     *
     * @param policyId 策略ID
     * @return 最近一条记录，不存在时返回null
     */
    DeviceInspectRecord getLatestByPolicy(Long policyId);

    /**
     * 查询指定策略在时间范围内的记录（抑制窗口判定用）。
     *
     * @param policyId 策略ID
     * @param from     起始时间（含）
     * @return 记录列表，按开始时间倒序
     */
    List<DeviceInspectRecord> listByPolicySince(Long policyId, LocalDateTime from);
}
