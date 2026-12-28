package plus.ruoyi.business.workorder.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.util.Date;

/**
 * 告警记录对象 b_alarm_ticket（AI告警生成后等待人工复核，确认后派单生成工单，5.1）
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_alarm_ticket")
public class AlarmTicket extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 告警编号（ALM+YYYYMMDD+3位序号）
     */
    private String ticketNo;

    /**
     * 通道ID
     */
    private Long channelId;

    /**
     * 通道编码
     */
    private String channelCode;

    /**
     * 通道名称（冗余）
     */
    private String channelName;

    /**
     * 所属区域（冗余）
     */
    private String regionName;

    /**
     * 告警时间
     */
    private Date alarmTime;

    /**
     * 识别算法名称（规则命中时快照，展示用）
     */
    private String algo;

    /**
     * 识别算法ID（规则命中时快照，b_ai_config.id）
     */
    private Long algoId;

    /**
     * 识别结果编码（规则命中时快照，如 fire / smoke）
     */
    private String alarmType;

    /**
     * 识别结果中文名（规则命中时快照，避免存量数据因字典调整显示空白）
     */
    private String algoResultName;

    /**
     * 设备分组ID：告警产生时按设备归属快照，用于确认派发找负责人与按分组统计
     */
    private Long groupId;

    /**
     * 设备分组名称（快照）
     */
    private String groupName;

    /**
     * 命中帧编号
     */
    private String frameNo;

    /**
     * 命中帧抽帧时间
     */
    private Date frameTime;

    /**
     * 命中帧存储路径
     */
    private String framePath;

    /**
     * 命中规则ID（快照）
     */
    private Long matchRuleId;

    /**
     * 命中规则名称（快照）
     */
    private String matchRuleName;

    /**
     * 判定时已累计的连续命中次数（含本次）
     */
    private Integer hitCount;

    /**
     * 抑制标记：0-正常告警 1-仅计入连续命中的中间命中。
     * <p>
     * <b>纯后端内部字段</b>，任何接口都不返回，界面无任何痕迹，见 SuppressedFlagEnum。
     */
    private Integer suppressed;

    /**
     * 现场图片URL（本地缓存路径）
     */
    private String imageUrl;

    /**
     * AI返回的目标框坐标JSON
     */
    private String bbox;

    /**
     * AI置信度（0-1）
     */
    private Double aiConfidence;

    /**
     * AI原始响应（保留备查）
     */
    private String aiResponse;

    /**
     * 告警等级：1一般 2重要 3紧急，见 AlarmLevelEnum
     */
    private String level;

    /**
     * 状态：0待复核 2误报 3已派单 4已闭环，见 AlarmTicketStatusEnum
     */
    private String status;

    /**
     * 复核人ID
     */
    private Long auditUserId;

    /**
     * 复核人名称
     */
    private String auditUserName;

    /**
     * 复核时间
     */
    private Date auditTime;

    /**
     * 复核说明
     */
    private String auditOpinion;

    /**
     * 误报原因
     */
    private String falseReason;

    /**
     * 关联工单ID（派单后回填）
     */
    private Long workOrderId;

    /**
     * 处置人ID（派单后冗余记录）
     */
    private Long assigneeUserId;

    /**
     * 处置人名称（派单后冗余记录）
     */
    private String assigneeUserName;

    /**
     * 派单时间
     */
    private Date assignTime;

    /**
     * 关闭时间
     */
    private Date closeTime;

    /**
     * 路由目标值班区域id（7.3：告警生成时按设备分组→值班区域路由）
     */
    private Long routeAreaId;

    /**
     * 路由目标值班区域名称（冗余）
     */
    private String routeAreaName;

    /**
     * 初始路由值班人员id
     */
    private Long routeUserId;

    /**
     * 初始路由值班人员姓名（冗余）
     */
    private String routeUserName;

    /**
     * 路由时间
     */
    private Date routeTime;

    /**
     * 公共池认领人id（复核超时转公共池后被认领时记录）
     */
    private Long claimUserId;

    /**
     * 公共池认领人姓名（冗余）
     */
    private String claimUserName;

    /**
     * 公共池认领时间
     */
    private Date claimTime;

    /**
     * 是否删除(0正常 1已删除)
     */
    @TableLogic
    private String isDeleted;
}
