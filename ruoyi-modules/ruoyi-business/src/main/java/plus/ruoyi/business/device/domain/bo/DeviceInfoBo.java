package plus.ruoyi.business.device.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.business.device.domain.DeviceInfo;
import plus.ruoyi.business.device.domain.vo.DeviceInfoVo;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

import java.math.BigDecimal;

/**
 * 设备信息业务对象 b_device_info
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = DeviceInfo.class, reverseConvertGenerate = false),
    @AutoMapper(target = DeviceInfoVo.class)
})
public class DeviceInfoBo extends BaseEntity {

    /**
     * 所属分组主键（多对一，一台设备只归属一个分组；同时用于按分组筛选）
     */
    private Long groupId;

    /** 主键id */
    @NotNull(message = "主键id不能为空", groups = EditGroup.class)
    private Long id;

    /** 视频云租户唯一识别码 */
    @NotBlank(message = "视频云租户标识不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 64, message = "视频云租户标识长度不能超过64")
    private String memberKey;

    /** 设备接入编码 */
    @NotBlank(message = "设备编码不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 64, message = "设备编码长度不能超过64")
    private String deviceId;

    /** 设备名称 */
    @NotBlank(message = "设备名称不能为空", groups = EditGroup.class)
    @Size(max = 200, message = "设备名称长度不能超过200")
    private String deviceName;

    /** 安装位置(林区/塔杆/卡口等) */
    @Size(max = 255, message = "安装位置长度不能超过255")
    private String installLocation;

    /** 设备类型(0 IPC 1 Smart 4 NVR 5天翼看家IPC) */
    @NotNull(message = "设备类型不能为空", groups = EditGroup.class)
    private Integer deviceType;

    /** 在线状态(0离线 1在线) */
    @NotNull(message = "在线状态不能为空", groups = EditGroup.class)
    @Min(value = 0, message = "在线状态值不正确")
    @Max(value = 1, message = "在线状态值不正确")
    private Integer onlineStatus;

    /** 设备状态(0禁用 1启用) */
    @NotNull(message = "设备状态不能为空", groups = EditGroup.class)
    @Min(value = 0, message = "设备状态值不正确")
    @Max(value = 1, message = "设备状态值不正确")
    private Integer deviceStatus;

    /** 所在地区编码 */
    @Size(max = 32, message = "地区编码长度不能超过32")
    private String areaCode;

    /** 设备地址 */
    @Size(max = 255, message = "设备地址长度不能超过255")
    private String address;

    /** 经度 */
    @DecimalMin(value = "-180", message = "经度不能小于-180")
    @DecimalMax(value = "180", message = "经度不能大于180")
    private BigDecimal longitude;

    /** 纬度 */
    @DecimalMin(value = "-90", message = "纬度不能小于-90")
    @DecimalMax(value = "90", message = "纬度不能大于90")
    private BigDecimal latitude;

    /** 设备型号 */
    @Size(max = 100, message = "设备型号长度不能超过100")
    private String deviceModel;

    /** 厂家编码 */
    @Size(max = 64, message = "厂家编码长度不能超过64")
    private String factoryCode;

    /** 厂家名称 */
    @Size(max = 100, message = "厂家名称长度不能超过100")
    private String factoryName;

    /** 备注 */
    @Size(max = 255, message = "备注长度不能超过255")
    private String remark;
}
