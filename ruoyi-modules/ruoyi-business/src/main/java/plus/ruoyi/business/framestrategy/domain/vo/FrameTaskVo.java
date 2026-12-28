package plus.ruoyi.business.framestrategy.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import lombok.Data;
import plus.ruoyi.common.excel.annotation.ExcelDictFormat;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 抽帧任务 VO（调度明细一行）
 * <p>
 * 调度页的明细表要能回答「这台设备这一轮为什么没跑」，
 * 所以 status / skipReason / deliverFailReason / failReason 四个字段并存：
 * 已跳过看 skipReason，投递失败看 deliverFailReason，执行失败看 failReason，三者不互相覆盖。
 *
 */
@Data
@ExcelIgnoreUnannotated
public class FrameTaskVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 任务号 */
    @ExcelProperty("任务号")
    private String taskNo;

    /** 轮次号 */
    @ExcelProperty("轮次号")
    private String roundNo;

    /** 设备ID */
    private Long deviceId;

    /** 设备编码 */
    @ExcelProperty("设备编码")
    private String deviceCode;

    /** 设备名称 */
    @ExcelProperty("设备名称")
    private String deviceName;

    /** 所属分组 */
    @ExcelProperty("所属分组")
    private String groupNames;

    /** 生效策略名称 */
    @ExcelProperty("生效策略")
    private String strategyName;

    /** 本次要调的算法 */
    @ExcelProperty("识别算法")
    private String algoNames;

    /** 任务类型：1取流抽帧 */
    private Integer taskType;

    /** 任务类型中文名 */
    @ExcelProperty("任务类型")
    private String taskTypeName;

    /** 任务状态：0已生成 1已投递 2执行中 3已完成 4已失败 5已跳过 */
    private Integer status;

    /** 任务状态中文名 */
    @ExcelProperty("任务状态")
    private String statusName;

    /** 跳过原因码 */
    private Integer skipReason;

    /** 跳过原因中文名 */
    @ExcelProperty("跳过原因")
    private String skipReasonName;

    /** 投递失败原因码 */
    private Integer deliverFailReason;

    /** 投递失败原因中文名 */
    @ExcelProperty("投递失败原因")
    private String deliverFailReasonName;

    /** 执行失败原因 */
    @ExcelProperty("失败原因")
    private String failReason;


    /** 抽帧时间（复用任务为源记录的抽帧时间） */
    @ExcelProperty("抽帧时间")
    private Date grabTime;

    /** 执行开始时间 */
    private Date beginTime;

    /** 执行结束时间 */
    private Date endTime;

    /** 执行耗时（毫秒） */
    @ExcelProperty("耗时(毫秒)")
    private Long costMs;

    /** 执行节点主键（关联节点注册表；旧数据或节点已删除时可能关联不到名称） */
    private Long nodeId;

    /** 执行节点名称（按主键关联展示，节点已删除展示「-」；历史数据无主键时为空） */
    @ExcelProperty("执行节点")
    private String nodeName;

    /** 复用图帧数（该任务已回写的帧中 reuse_hit=1 的数量；帧记录未回写时为 null） */
    @ExcelProperty("复用图帧数")
    private Integer reuseFrames;

    /** 本次取流帧数（该任务已回写的帧中 reuse_hit=0 的数量；帧记录未回写时为 null） */
    @ExcelProperty("本次取流帧数")
    private Integer grabbedFrames;
}
