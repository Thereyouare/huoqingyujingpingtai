package plus.ruoyi.business.device.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.business.device.domain.DeviceInspectRecord;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

import java.util.Date;

/**
 * 设备巡检记录查询对象 b_device_inspect_record
 * <p>
 * 巡检记录由定时任务写入，页面只做查询，不提供新增/修改。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = DeviceInspectRecord.class, reverseConvertGenerate = false)
public class DeviceInspectRecordBo extends BaseEntity {

    /** 巡检策略ID */
    private Long policyId;

    /** 策略名称（模糊查询） */
    private String policyName;

    /** 执行结果(0失败 1成功) */
    private String result;

    /** 巡检开始时间（查询用，配合查询参数 beginTime/endTime） */
    private Date startTime;
}
