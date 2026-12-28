package plus.ruoyi.business.workorder.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 告警分组统计视图对象
 * <p>
 * 一行一个设备分组。统计口径固定为：
 * <ul>
 *   <li>告警数 = 该分组在统计区间内的正式告警条数（不含抑制记录）；</li>
 *   <li>已复核 = 已闭环 + 误报；</li>
 *   <li>闭环率 = 已闭环 ÷ 已复核，误报率 = 误报 ÷ 已复核；</li>
 *   <li>分母不含待复核与已派单：它们还没出结论，计入分母会把口径整体拉低。</li>
 * </ul>
 *
 */
@Data
@ExcelIgnoreUnannotated
public class AlarmGroupStatisticsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 设备分组ID */
    @ExcelProperty("分组ID")
    private Long groupId;

    /** 设备分组名称 */
    @ExcelProperty("设备分组")
    private String groupName;

    /** 分组负责人名称（多个用顿号连接，未配置时为空） */
    @ExcelProperty("分组负责人")
    private String ownerNames;

    /** 分组下设备数 */
    @ExcelProperty("设备数")
    private Long deviceCount;

    /** 告警数 */
    @ExcelProperty("告警数")
    private Long alarmCount;

    /** 已复核数（已闭环 + 误报） */
    @ExcelProperty("已复核")
    private Long reviewedCount;

    /** 已闭环数 */
    @ExcelProperty("已闭环")
    private Long closedCount;

    /** 误报数 */
    @ExcelProperty("误报")
    private Long falseCount;

    /** 待复核数 */
    @ExcelProperty("待复核")
    private Long pendingCount;

    /** 已派单数 */
    @ExcelProperty("已派单")
    private Long dispatchedCount;

    /** 闭环率（百分比，保留两位小数） */
    @ExcelProperty("闭环率(%)")
    private Double closeRate;

    /** 误报率（百分比，保留两位小数） */
    @ExcelProperty("误报率(%)")
    private Double falseRate;

    /**
     * 是否为「未归属分组」的汇总行
     * <p>
     * 这类告警的设备没有归属任何分组，无法按分组归属，页面据此单独提示，
     * 导出时不带该行。
     */
    private Boolean excluded;
}
