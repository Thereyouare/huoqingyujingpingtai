package plus.ruoyi.business.workorder.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import lombok.Data;
import plus.ruoyi.business.workorder.domain.AlarmArchive;
import plus.ruoyi.business.workorder.domain.bo.AlarmArchiveBo;
import plus.ruoyi.common.excel.annotation.ExcelDictFormat;
import plus.ruoyi.common.excel.convert.ExcelDictConvert;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 告警归档视图对象 b_alarm_archive
 *
 */
@Data
@ExcelIgnoreUnannotated
@AutoMappers({
    @AutoMapper(target = AlarmArchive.class),
    @AutoMapper(target = AlarmArchiveBo.class)
})
public class AlarmArchiveVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @ExcelProperty(value = "主键id")
    private Long id;

    /** 来源告警ID */
    private Long ticketId;

    /** 告警编号 */
    @ExcelProperty(value = "告警编号")
    private String ticketNo;

    /** 设备ID */
    private Long channelId;

    /** 设备编码 */
    private String channelCode;

    /** 设备名称 */
    @ExcelProperty(value = "设备名称")
    private String channelName;

    /** 设备分组ID */
    private Long groupId;

    /** 设备分组名称 */
    @ExcelProperty(value = "设备分组")
    private String groupName;

    /** 区域名称 */
    @ExcelProperty(value = "区域")
    private String regionName;

    /** 告警时间 */
    @ExcelProperty(value = "告警时间")
    private Date alarmTime;

    /** 识别算法 */
    @ExcelProperty(value = "识别算法")
    private String algo;

    /** 识别结果编码 */
    private String alarmType;

    /** 识别结果名称 */
    @ExcelProperty(value = "识别结果")
    private String alarmTypeName;

    /** 告警等级(1一般 2重要 3紧急) */
    @ExcelProperty(value = "告警等级", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "workorder_alarm_level")
    private String level;

    /** AI置信度 */
    @ExcelProperty(value = "AI置信度")
    private Double aiConfidence;

    /** 命中帧图片地址 */
    private String imageUrl;

    /** 帧编号 */
    @ExcelProperty(value = "帧编号")
    private String frameNo;

    /** 帧时间 */
    private Date frameTime;

    /** 帧存储路径 */
    private String framePath;

    /** 识别框位置 */
    private String bbox;

    /** 命中的规则ID */
    private Long matchRuleId;

    /** 命中的规则名称 */
    @ExcelProperty(value = "命中规则")
    private String matchRuleName;

    /** 归档类型(1已闭环 2误报) */
    @ExcelProperty(value = "归档类型", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "workorder_archive_type")
    private String archiveType;

    /** 归档时间 */
    @ExcelProperty(value = "归档时间")
    private Date archiveTime;

    /** 复核人ID */
    private Long auditUserId;

    /** 复核人名称 */
    @ExcelProperty(value = "处置人")
    private String auditUserName;

    /** 复核意见 */
    @ExcelProperty(value = "复核意见")
    private String auditOpinion;

    /** 误报原因 */
    @ExcelProperty(value = "误报原因")
    private String falseReason;

    /** 关联工单ID */
    private Long workOrderId;

    /** 关联工单编号 */
    @ExcelProperty(value = "关联工单")
    private String workOrderNo;
}
