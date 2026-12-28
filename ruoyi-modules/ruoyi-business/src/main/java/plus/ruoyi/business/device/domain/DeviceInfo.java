package plus.ruoyi.business.device.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 设备信息对象 b_device_info
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_device_info")
public class DeviceInfo extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @TableId(value = "id")
    private Long id;

    /** 视频云租户唯一识别码 */
    private String memberKey;

    /** 设备接入编码 */
    private String deviceId;

    /** 设备名称 */
    private String deviceName;

    /** 安装位置(林区/塔杆/卡口等)，便于运维人员现场定位 */
    private String installLocation;

    /** 设备类型(0 IPC 1 Smart 4 NVR 5天翼看家IPC) */
    private Integer deviceType;

    /** 在线状态(0离线 1在线) */
    private Integer onlineStatus;

    /** 设备状态(0禁用 1启用) */
    private Integer deviceStatus;

    /** 所在地区编码 */
    private String areaCode;

    /** 所属分组ID（多对一，一台设备只归属一个分组） */
    private Long groupId;

    /** 设备地址 */
    private String address;

    /** 经度 */
    private BigDecimal longitude;

    /** 纬度 */
    private BigDecimal latitude;

    /** 设备型号 */
    private String deviceModel;

    /** 厂家编码 */
    private String factoryCode;

    /** 厂家名称 */
    private String factoryName;

    /** 备注 */
    private String remark;

    /** 是否删除(0正常 1已删除) */
    @TableLogic
    private String isDeleted;
}
