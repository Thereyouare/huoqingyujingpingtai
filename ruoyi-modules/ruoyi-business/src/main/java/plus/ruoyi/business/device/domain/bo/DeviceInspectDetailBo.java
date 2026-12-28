package plus.ruoyi.business.device.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.business.device.domain.DeviceInspectDetail;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

/**
 * 设备巡检明细查询对象 b_device_inspect_detail
 * <p>
 * 明细由定时任务写入，页面只做查询，不提供新增/修改。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = DeviceInspectDetail.class, reverseConvertGenerate = false)
public class DeviceInspectDetailBo extends BaseEntity {

    /** 巡检记录ID（必查） */
    private Long recordId;

    /** 设备ID */
    private Long deviceId;

    /** 是否异常(0正常 1异常) */
    private String abnormal;

    /** 是否因抑制窗口跳过(0否 1是) */
    private String suppressed;
}
