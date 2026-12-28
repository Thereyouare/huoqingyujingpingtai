package plus.ruoyi.business.workorder.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import lombok.Data;
import plus.ruoyi.business.workorder.domain.TicketDisposal;
import plus.ruoyi.business.workorder.domain.bo.TicketDisposalBo;
import plus.ruoyi.common.excel.annotation.ExcelDictFormat;
import plus.ruoyi.common.excel.convert.ExcelDictConvert;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 工单处置记录视图对象 b_ticket_disposal
 *
 */
@Data
@ExcelIgnoreUnannotated
@AutoMappers({
    @AutoMapper(target = TicketDisposal.class),
    @AutoMapper(target = TicketDisposalBo.class)
})
public class TicketDisposalVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ExcelProperty(value = "主键id")
    private Long id;

    /**
     * 工单ID（不是告警ID）
     */
    private Long workOrderId;

    /**
     * 处置人ID
     */
    private Long handlerUserId;

    /**
     * 处置人名称
     */
    @ExcelProperty(value = "处置人")
    private String handlerUserName;

    /**
     * 处置时间
     */
    @ExcelProperty(value = "处置时间")
    private Date handlerTime;

    /**
     * 处置结论：1已扑灭 2已控制 3需支援 4其他
     */
    @ExcelProperty(value = "处置结论", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "workorder_dispose_result")
    private String disposeResult;

    /**
     * 火情现状：1已熄灭 2明火 3阴燃 4无火情
     */
    @ExcelProperty(value = "火情现状", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "workorder_fire_status")
    private String fireStatus;

    /**
     * 过火面积（亩）
     */
    @ExcelProperty(value = "过火面积(亩)")
    private BigDecimal burnedArea;

    /**
     * 处置措施（逗号分隔多选）
     */
    private String disposalAction;

    /**
     * 是否需要增援：0否 1是
     */
    @ExcelProperty(value = "是否需要增援", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "sys_boolean_flag")
    private String needSupport;

    /**
     * 处置结果描述
     */
    @ExcelProperty(value = "处置描述")
    private String handlerResult;

    /**
     * 处置后图片（逗号分隔多张）
     */
    @ExcelProperty(value = "处置图片")
    private String handlerImages;

    /**
     * 处置耗时（分钟）
     */
    @ExcelProperty(value = "处置耗时(分钟)")
    private Integer handlerCost;

    /**
     * 创建时间
     */
    @ExcelProperty(value = "创建时间")
    private Date createTime;
}
