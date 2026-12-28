package plus.ruoyi.business.device.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import plus.ruoyi.business.device.domain.DeviceGroup;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 设备分组视图对象 b_device_group
 *
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = DeviceGroup.class)
public class DeviceGroupVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @ExcelProperty("主键id")
    private Long id;

    /** 分组名称 */
    @ExcelProperty("分组名称")
    private String groupName;

    /** 关联责任人用户ID，逗号分隔 */
    private String ownerUserIds;

    /** 关联责任人名称，逗号分隔（展示用，由服务层填充） */
    @ExcelProperty("关联责任人")
    private String ownerUserNames;

    /** 订阅Topic，逗号分隔 */
    @ExcelProperty("订阅Topic")
    private String topics;

    /** 启用状态(0停用 1启用) */
    @ExcelProperty("启用状态")
    private String status;

    /** 关联的巡检策略ID */
    private Long inspectPolicyId;

    /** 关联的巡检策略名称（展示用，由服务层填充） */
    @ExcelProperty("关联巡检策略")
    private String inspectPolicyName;

    /** 设备数量 */
    @ExcelProperty("设备数量")
    private Integer deviceCount;

    /** 在线设备数 */
    @ExcelProperty("在线设备数")
    private Integer onlineCount;

    /** 离线设备数 */
    @ExcelProperty("离线设备数")
    private Integer offlineCount;

    /** 禁用设备数 */
    @ExcelProperty("禁用设备数")
    private Integer disabledCount;

    /** 创建时间 */
    @ExcelProperty("创建时间")
    private Date createTime;

    /** 更新时间 */
    @ExcelProperty("更新时间")
    private Date updateTime;

    /** 备注 */
    @ExcelProperty("备注")
    private String remark;
}
