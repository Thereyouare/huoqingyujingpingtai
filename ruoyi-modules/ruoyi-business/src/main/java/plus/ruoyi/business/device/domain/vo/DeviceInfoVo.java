package plus.ruoyi.business.device.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import lombok.Data;
import plus.ruoyi.business.device.domain.DeviceInfo;
import plus.ruoyi.business.device.domain.bo.DeviceInfoBo;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 设备信息视图对象 b_device_info
 *
 */
@Data
@ExcelIgnoreUnannotated
@AutoMappers({
    @AutoMapper(target = DeviceInfo.class),
    @AutoMapper(target = DeviceInfoBo.class)
})
public class DeviceInfoVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @ExcelProperty("主键id")
    private Long id;

    /** 视频云租户唯一识别码 */
    @ExcelProperty("视频云租户标识")
    private String memberKey;

    /** 设备接入编码 */
    @ExcelProperty("设备编码")
    private String deviceId;

    /** 设备名称 */
    @ExcelProperty("设备名称")
    private String deviceName;

    /** 安装位置(林区/塔杆/卡口等) */
    @ExcelProperty("安装位置")
    private String installLocation;

    /** 设备类型 */
    @ExcelProperty("设备类型")
    private Integer deviceType;

    /** 在线状态(1在线 2离线 3异常) */
    @ExcelProperty("在线状态")
    private Integer onlineStatus;

    /** 设备状态 */
    @ExcelProperty("设备状态")
    private Integer deviceStatus;

    /** 所在地区编码 */
    @ExcelProperty("地区编码")
    private String areaCode;

    /** 所属分组ID（多对一） */
    private Long groupId;

    /** 所属分组名称（查询后填充，非表字段） */
    @ExcelProperty("所属分组")
    private String groupName;

    /** 设备地址 */
    @ExcelProperty("设备地址")
    private String address;

    /** 经度 */
    @ExcelProperty("经度")
    private BigDecimal longitude;

    /** 纬度 */
    @ExcelProperty("纬度")
    private BigDecimal latitude;

    /** 设备型号 */
    @ExcelProperty("设备型号")
    private String deviceModel;

    /** 厂家编码 */
    @ExcelProperty("厂家编码")
    private String factoryCode;

    /** 厂家名称 */
    @ExcelProperty("厂家名称")
    private String factoryName;

    // ==================== 以下为详情/列表展示用的派生字段，非表字段 ====================

    /** 最近一次抽帧时间（来源于抽帧策略运行态） */
    @ExcelProperty("最近抽帧时间")
    private Date lastGrabTime;

    /** 连续失败次数（来源于抽帧策略运行态） */
    @ExcelProperty("连续失败次数")
    private Integer failCount;

    /** 生效抽帧策略ID（经设备→分组→策略链路解析） */
    private Long effectiveStrategyId;

    /** 生效抽帧策略名称 */
    @ExcelProperty("生效抽帧策略")
    private String effectiveStrategyName;

    /** 生效抽帧策略来源：全局默认 / 分组绑定 */
    @ExcelProperty("策略来源")
    private String effectiveStrategySource;

    /** 当前识别算法名称（经策略绑定算法解析） */
    @ExcelProperty("识别算法")
    private String currentAlgoName;

    /** 是否已被巡检策略覆盖 */
    private Boolean inspected;

    /** 覆盖该设备的巡检策略名称 */
    @ExcelProperty("巡检策略")
    private String inspectedPolicyName;

    /** 已离线分钟数（在线状态为离线时填充） */
    private Long offlineMinutes;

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
