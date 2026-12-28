package plus.ruoyi.business.device.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 设备巡检明细对象 b_device_inspect_detail
 * <p>
 * 每轮巡检中每台设备写入一行，明细全部保留，不做归档清理。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_device_inspect_detail")
public class DeviceInspectDetail extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @TableId(value = "id")
    private Long id;

    /** 巡检记录ID */
    private Long recordId;

    /** 设备ID */
    private Long deviceId;

    /** 设备名称（冗余） */
    private String deviceName;

    /** 设备接入编码（冗余） */
    private String deviceCode;

    /** 所属分组ID（冗余） */
    private Long groupId;

    /** 所属分组名称（冗余） */
    private String groupName;

    /** 巡检时在线状态(1在线 2离线 3异常) */
    private Integer onlineStatus;

    /** 巡检时连续失败次数 */
    private Integer continuousFail;

    /** 巡检时已离线分钟数 */
    private Integer offlineMinutes;

    /** 是否异常(0正常 1异常) */
    private String abnormal;

    /** 命中原因描述 */
    private String hitReason;

    /** 是否因抑制窗口跳过(0否 1是) */
    private String suppressed;

    /** 生成的工单ID（未生成时为空） */
    private Long workOrderId;

    /** 是否删除(0正常 1已删除) */
    @TableLogic
    private String isDeleted;
}
