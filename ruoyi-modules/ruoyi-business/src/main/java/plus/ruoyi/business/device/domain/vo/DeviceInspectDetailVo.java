package plus.ruoyi.business.device.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import plus.ruoyi.business.device.domain.DeviceInspectDetail;

import java.io.Serial;
import java.io.Serializable;

/**
 * 设备巡检明细视图对象 b_device_inspect_detail
 *
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = DeviceInspectDetail.class)
public class DeviceInspectDetailVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @ExcelProperty("主键id")
    private Long id;

    /** 巡检记录ID */
    private Long recordId;

    /** 设备ID */
    private Long deviceId;

    /** 设备名称 */
    @ExcelProperty("设备名称")
    private String deviceName;

    /** 设备接入编码 */
    @ExcelProperty("设备编码")
    private String deviceCode;

    /** 所属分组ID */
    private Long groupId;

    /** 所属分组名称 */
    @ExcelProperty("所属分组")
    private String groupName;

    /** 巡检时在线状态(1在线 2离线 3异常) */
    @ExcelProperty("在线状态")
    private Integer onlineStatus;

    /** 巡检时连续失败次数 */
    @ExcelProperty("连续失败次数")
    private Integer continuousFail;

    /** 巡检时已离线分钟数 */
    @ExcelProperty("已离线(分钟)")
    private Integer offlineMinutes;

    /** 是否异常(0正常 1异常) */
    @ExcelProperty("是否异常")
    private String abnormal;

    /** 命中原因描述 */
    @ExcelProperty("命中原因")
    private String hitReason;

    /** 是否因抑制窗口跳过(0否 1是) */
    @ExcelProperty("是否抑制跳过")
    private String suppressed;

    /** 生成的工单ID */
    private Long workOrderId;

    /** 生成的工单编号（展示用，由服务层填充） */
    @ExcelProperty("生成工单")
    private String workOrderNo;
}
