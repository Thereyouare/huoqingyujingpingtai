package plus.ruoyi.business.mq.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import plus.ruoyi.business.mq.domain.MqActionLog;
import plus.ruoyi.common.excel.annotation.ExcelDictFormat;
import plus.ruoyi.common.excel.convert.ExcelDictConvert;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 消息处置留痕视图对象 b_mq_action_log。
 * <p>
 * 只读：留痕一旦写入不允许改，也没有删除接口，否则「谁在什么时候把消息取消掉」就查不清了。
 *
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = MqActionLog.class)
public class MqActionLogVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    private Long id;

    /** 动作类型(字典 mq_message_action) */
    @ExcelProperty(value = "处置动作", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "mq_message_action")
    private String actionType;

    /** 动作名称（派生） */
    private String actionName;

    /** 状态流转描述 */
    @ExcelProperty("状态流转")
    private String transitionDesc;

    /** 处置原因 */
    @ExcelProperty("处置原因")
    private String reason;

    /** 处置结果名称（成功/失败，派生） */
    @ExcelProperty("处置结果")
    private String resultStatus;
    private String resultName;

    /** 失败详情（并发冲突等） */
    @ExcelProperty("失败详情")
    private String failDetail;

    /** 操作人姓名 */
    @ExcelProperty("操作人")
    private String applyUserName;

    /** 操作时间 */
    @ExcelProperty("操作时间")
    private Date createTime;
}
