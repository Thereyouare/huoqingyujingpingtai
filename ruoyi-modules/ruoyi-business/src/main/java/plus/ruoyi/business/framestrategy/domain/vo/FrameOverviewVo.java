package plus.ruoyi.business.framestrategy.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 抽帧策略总览 VO（一行一台设备）
 * <p>
 * 这张表回答「哪台设备按哪条策略跑、为什么没在抽」，所以每行都带
 * 生效策略 + 来源（分组 / 全局回落）+ 运行状态。
 * 导出列只保留能读懂的部分，ID 类字段一律不导出。
 *
 */
@Data
@ExcelIgnoreUnannotated
public class FrameOverviewVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 设备ID */
    private Long deviceId;

    /** 设备编码 */
    @ExcelProperty("设备编码")
    private String deviceCode;

    /** 设备名称 */
    @ExcelProperty("设备名称")
    private String deviceName;

    /** 所属分组名称（逗号分隔） */
    @ExcelProperty("所属分组")
    private String groupNames;

    /** 生效策略ID */
    private Long strategyId;

    /** 生效策略名称 */
    @ExcelProperty("生效策略")
    private String strategyName;

    /** 策略来源：GROUP 分组策略 / GLOBAL 全局默认 */
    private String strategySource;

    /** 策略来源中文名 */
    @ExcelProperty("策略来源")
    private String strategySourceName;

    /** 抽帧间隔（秒） */
    @ExcelProperty("抽帧间隔(秒)")
    private Integer intervalSeconds;

    /** 运行状态：1正常 2手动停用 3异常暂停 */
    private Integer runStatus;

    /** 运行状态中文名（导出直接写中文，不挂字典转换：这里的值已经是标签） */
    @ExcelProperty("运行状态")
    private String runStatusName;

    /** 最近抽帧时间 */
    @ExcelProperty("最近抽帧时间")
    private Date lastGrabTime;

    /** 最近一次结果摘要 */
    @ExcelProperty("最近结果")
    private String lastResult;
}
