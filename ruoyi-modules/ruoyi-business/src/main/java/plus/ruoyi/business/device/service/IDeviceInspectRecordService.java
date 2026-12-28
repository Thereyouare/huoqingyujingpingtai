package plus.ruoyi.business.device.service;

import plus.ruoyi.business.device.domain.vo.DeviceInspectDetailVo;
import plus.ruoyi.business.device.domain.vo.DeviceInspectPolicySummaryVo;
import plus.ruoyi.business.device.domain.vo.DeviceInspectRecordVo;

import java.util.List;

/**
 * 设备巡检记录查询服务接口（只读）
 * <p>
 * 巡检记录与明细由设备自动巡检任务写入，页面只做查询，因此本接口不提供任何写方法。
 * 之所以单独拆一个服务而不并进策略服务：策略是「怎么巡」的配置，记录是「巡了什么」的证据，
 * 两者的读模型、权限点、后续演进（比如记录归档）都不同，混在一起会让策略服务越长越杂。
 *
 */
public interface IDeviceInspectRecordService {

    /**
     * 查询某策略最近若干天的执行记录。
     *
     * @param policyId 策略主键，不能为空
     * @param days     回溯天数，小于 1 按 1 处理；为避免一次拉全量历史，上限 31 天
     * @return 执行记录列表，按开始时间倒序
     */
    List<DeviceInspectRecordVo> listRecentRecords(Long policyId, Integer days);

    /**
     * 查询某台设备最近若干天被巡检过的轮次（设备维度看执行历史）。
     * <p>
     * 巡检记录是按「策略 + 轮次」落库的，设备视角只能从明细反查：
     * 先取该设备在时间窗内的明细，再用明细的 recordId 反查轮次头。
     * 换策略后历史仍然看得到——记录属于当时执行的策略，与当前绑定的策略无关。
     *
     * @param deviceId 设备主键，不能为空
     * @param days     回溯天数，小于 1 按 1 处理，上限 31 天
     * @return 执行记录列表，按开始时间倒序；设备未被巡检过时返回空列表
     */
    List<DeviceInspectRecordVo> listRecentRecordsByDevice(Long deviceId, Integer days);

    /**
     * 查询某一条巡检记录下的设备级明细。
     *
     * @param recordId 巡检记录主键，不能为空
     * @return 明细列表，按异常优先、设备名称排序
     */
    List<DeviceInspectDetailVo> listDetails(Long recordId);

    /**
     * 查询策略的执行汇总（统计卡与最近一次执行信息）。
     *
     * @param policyId 策略主键，不能为空
     * @return 汇总数据；策略从未执行过时 recent 相关字段为 null
     */
    DeviceInspectPolicySummaryVo getSummary(Long policyId);
}
