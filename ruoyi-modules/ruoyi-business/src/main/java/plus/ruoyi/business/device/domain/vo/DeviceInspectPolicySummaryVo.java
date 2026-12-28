package plus.ruoyi.business.device.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 设备巡检策略执行汇总视图对象（非表字段）
 * <p>
 * 巡检页「策略详情与执行信息」顶部的三张统计卡与最近一次执行信息都从这里取，
 * 数据全部来自库里已落盘的巡检记录，不做实时推算——页面上看到的数字必然是某一次真实巡检的结果。
 *
 */
@Data
public class DeviceInspectPolicySummaryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 策略ID */
    private Long policyId;

    /** 关联分组数量 */
    private Integer groupCount;

    /** 覆盖设备数量（关联分组下设备并集） */
    private Integer deviceCount;

    /**
     * 最近一次执行的异常设备数。
     * <p>
     * 取值口径是「最近一条巡检记录里的异常设备数」而不是实时状态，
     * 因此策略从未执行过时为 null，页面显示「—」而不是 0。
     */
    private Integer abnormalCount;

    /** 最近一次执行的记录ID，无执行记录时为 null */
    private Long latestRecordId;

    /** 最近一次执行开始时间 */
    private LocalDateTime latestStartTime;

    /** 最近一次执行结束时间 */
    private LocalDateTime latestEndTime;

    /** 最近一次执行耗时（毫秒），起止时间缺一则为 null */
    private Long latestCostMs;

    /** 最近一次执行生成的工单数 */
    private Integer latestHitCount;

    /** 最近一次执行因抑制窗口跳过的设备数 */
    private Integer latestSuppressCount;

    /** 最近一次执行结果(0失败 1成功)，无执行记录时为 null */
    private String latestResult;

    /** 最近一次执行的失败原因 */
    private String latestFailReason;
}
