package plus.ruoyi.business.workorder.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import lombok.Data;
import plus.ruoyi.business.workorder.domain.AlarmTicket;
import plus.ruoyi.business.workorder.domain.bo.AlarmTicketBo;
import plus.ruoyi.common.excel.annotation.ExcelDictFormat;
import plus.ruoyi.common.excel.convert.ExcelDictConvert;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 告警记录视图对象 b_alarm_ticket
 *
 */
@Data
@ExcelIgnoreUnannotated
@AutoMappers({
    @AutoMapper(target = AlarmTicket.class),
    @AutoMapper(target = AlarmTicketBo.class)
})
public class AlarmTicketVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ExcelProperty(value = "主键id")
    private Long id;

    /**
     * 告警编号
     */
    @ExcelProperty(value = "告警编号")
    private String ticketNo;

    /**
     * 通道ID
     */
    @ExcelProperty(value = "通道ID")
    private Long channelId;

    /**
     * 通道编码
     */
    private String channelCode;

    /**
     * 通道名称
     */
    @ExcelProperty(value = "通道名称")
    private String channelName;

    /**
     * 所属区域
     */
    @ExcelProperty(value = "所属区域")
    private String regionName;

    /**
     * 告警时间
     */
    @ExcelProperty(value = "告警时间")
    private Date alarmTime;

    /**
     * 识别算法名称
     */
    @ExcelProperty(value = "识别算法")
    private String algo;

    /**
     * 识别结果编码（如 fire / smoke）
     */
    private String alarmType;

    /**
     * 识别结果中文名，列表页展示该字段，不让用户看到编码
     */
    @ExcelProperty(value = "识别结果")
    private String algoResultName;

    /**
     * 设备分组ID
     */
    private Long groupId;

    /**
     * 设备分组名称
     */
    @ExcelProperty(value = "设备分组")
    private String groupName;

    /**
     * 命中帧编号
     */
    @ExcelProperty(value = "命中帧编号")
    private String frameNo;

    /**
     * 命中帧抽帧时间
     */
    @ExcelProperty(value = "抽帧时间")
    private Date frameTime;

    /**
     * 命中帧存储路径
     */
    private String framePath;

    /**
     * 命中规则名称
     */
    @ExcelProperty(value = "命中规则")
    private String matchRuleName;

    /**
     * 现场图片URL
     */
    @ExcelProperty(value = "现场图片URL")
    private String imageUrl;

    /**
     * AI目标框坐标JSON
     */
    private String bbox;

    /**
     * AI置信度（0-1）
     */
    @ExcelProperty(value = "AI置信度")
    private Double aiConfidence;

    /**
     * AI原始响应
     */
    private String aiResponse;

    /**
     * 告警等级：1一般 2重要 3紧急
     */
    @ExcelProperty(value = "告警等级", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "workorder_alarm_level")
    private String level;

    /**
     * 状态：0待复核 2误报 3已派单 4已闭环
     */
    @ExcelProperty(value = "状态", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "workorder_ticket_status")
    private String status;

    /**
     * 复核人ID
     */
    private Long auditUserId;

    /**
     * 复核人名称
     */
    @ExcelProperty(value = "复核人")
    private String auditUserName;

    /**
     * 复核时间
     */
    @ExcelProperty(value = "复核时间")
    private Date auditTime;

    /**
     * 复核说明
     */
    @ExcelProperty(value = "复核说明")
    private String auditOpinion;

    /**
     * 误报原因
     */
    @ExcelProperty(value = "误报原因")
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
    @ExcelProperty(value = "处置人")
    private String assigneeUserName;

    /**
     * 派单时间
     */
    @ExcelProperty(value = "派单时间")
    private Date assignTime;

    /**
     * 关闭时间
     */
    @ExcelProperty(value = "关闭时间")
    private Date closeTime;

    /**
     * 路由目标值班区域名称
     */
    @ExcelProperty(value = "路由值班区域")
    private String routeAreaName;

    /**
     * 初始路由值班人员id（公共池判定与我的待复核查询用）
     */
    private Long routeUserId;

    /**
     * 初始路由值班人员姓名
     */
    @ExcelProperty(value = "路由值班人员")
    private String routeUserName;

    /**
     * 路由时间
     */
    @ExcelProperty(value = "路由时间")
    private Date routeTime;

    /**
     * 公共池认领人id
     */
    private Long claimUserId;

    /**
     * 公共池标识（0否 1是，查询时按复核超时实时计算）
     */
    @ExcelProperty(value = "公共池")
    private Integer poolFlag;

    /**
     * 公共池认领人姓名
     */
    @ExcelProperty(value = "认领人")
    private String claimUserName;

    /**
     * 公共池认领时间
     */
    @ExcelProperty(value = "认领时间")
    private Date claimTime;

    /**
     * 创建时间
     */
    @ExcelProperty(value = "创建时间")
    private Date createTime;

    /**
     * 更新时间
     */
    @ExcelProperty(value = "更新时间")
    private Date updateTime;

    /**
     * 关联工单编号（已派单后回填，列表页可直接点进工单）
     */
    @ExcelProperty(value = "关联工单")
    private String workOrderNo;

    /**
     * 设备分组未配置负责人标记：1-缺失 0-正常。
     * <p>
     * 只用于列表页在「确认」按钮位置上打一个不可点的红点提示，
     * 不参与任何业务判定，也不进统计口径。
     */
    private Integer groupOwnerMissingFlag;
}
