package plus.ruoyi.business.nodemanage.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import plus.ruoyi.business.nodemanage.domain.NodeGuardPolicy;
import plus.ruoyi.common.excel.annotation.ExcelDictFormat;
import plus.ruoyi.common.excel.convert.ExcelDictConvert;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 过载保护策略 VO
 *
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = NodeGuardPolicy.class)
public class NodeGuardPolicyVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @ExcelProperty("策略ID")
    private Long id;

    /** 策略名称 */
    @ExcelProperty("策略名称")
    private String policyName;

    /** 关联该策略的节点名称（后端按节点登记的 guard_policy_id 算好） */
    @ExcelProperty("关联节点")
    private String boundNodeNames;

    /** CPU 告警阈值 */
    @ExcelProperty("CPU告警(%)")
    private Integer cpuWarn;

    /** CPU 熔断阈值 */
    @ExcelProperty("CPU熔断(%)")
    private Integer cpuFuse;

    /** 内存告警阈值 */
    @ExcelProperty("内存告警(%)")
    private Integer memWarn;

    /** 内存熔断阈值 */
    @ExcelProperty("内存熔断(%)")
    private Integer memFuse;

    /** CPU 恢复阈值 */
    @ExcelProperty("CPU恢复(%)")
    private Integer cpuRecover;

    /** 内存恢复阈值 */
    @ExcelProperty("内存恢复(%)")
    private Integer memRecover;

    /** 持续判定次数 */
    @ExcelProperty("持续判定次数")
    private Integer continuousCount;

    /** 启用状态 */
    @ExcelProperty(value = "状态", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "sys_enable_status")
    private String status;

    /** 命中该策略的节点数（只读统计） */
    private Long hitNodeCount;

    /** 当前是否有节点正在熔断中（只读统计） */
    private Boolean hasFusingNode;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    @ExcelProperty("创建时间")
    private Date createTime;
}
