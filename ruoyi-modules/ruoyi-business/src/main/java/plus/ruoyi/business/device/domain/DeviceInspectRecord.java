package plus.ruoyi.business.device.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 设备巡检记录对象 b_device_inspect_record
 * <p>
 * 每执行一轮巡检写入一条记录，记录全部保留，不做归档清理。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_device_inspect_record")
public class DeviceInspectRecord extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @TableId(value = "id")
    private Long id;

    /** 巡检策略ID */
    private Long policyId;

    /** 策略名称（冗余，策略删除后仍可查） */
    private String policyName;

    /** 本轮序号（当天第几次巡检） */
    private Integer roundNo;

    /** 巡检开始时间 */
    private LocalDateTime startTime;

    /** 巡检结束时间 */
    private LocalDateTime endTime;

    /** 巡检设备总数 */
    private Integer totalCount;

    /** 异常设备数 */
    private Integer abnormalCount;

    /** 实际生成工单数（扣除抑制窗口内的重复设备） */
    private Integer hitCount;

    /** 因抑制窗口跳过数 */
    private Integer suppressCount;

    /** 执行结果(0失败 1成功) */
    private String result;

    /** 失败原因 */
    private String failReason;

    /** 是否删除(0正常 1已删除) */
    @TableLogic
    private String isDeleted;
}
