package plus.ruoyi.business.algorithmgateway.domain.bo;

import io.github.linpeilie.annotations.AutoMappers;
import io.github.linpeilie.annotations.AutoMapper;
import plus.ruoyi.business.algorithmgateway.domain.AiCallLog;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiCallLogVo;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * AI调用日志业务对象 b_ai_call_log
 * <p>
 * 只用于查询与导出：调用记录由系统写入，页面不提供新增与修改。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = AiCallLog.class, reverseConvertGenerate = false),
    @AutoMapper(target = AiCallLogVo.class)
})
public class AiCallLogBo extends BaseEntity {

    /**
     * 主键id
     */
    private Long id;

    /**
     * 调用编号（模糊）
     */
    private String callNo;

    /**
     * 通道ID（=设备主键）
     */
    private Long channelId;

    /**
     * 通道名称（=设备名称，模糊）
     */
    private String channelName;

    /**
     * 设备编号：设备编码 b_device_info.device_id（模糊）
     * <p>不是通道编号。
     */
    private String deviceCode;

    /**
     * 算法名称
     */
    private String algoName;

    /**
     * AI平台任务ID（traceId）
     */
    private String taskId;

    /**
     * 是否告警(0-否 1-是)
     */
    private String hasAlarm;

    /**
     * 告警类型（识别结果编码）
     */
    private String alarmType;

    /**
     * 是否成功(0-失败 1-成功)
     */
    private String success;

    /**
     * 失败原因（字典 ai_fail_reason：1超时 2服务不可达 3返回格式异常 4其他异常）
     */
    private String failReason;

    /**
     * 调用时间范围（开始）
     * <p>
     * 前端直接传 beginTime / endTime（yyyy-MM-dd HH:mm:ss），
     * 不再走 params Map，避免「日期区间」这类常用条件散落在非结构化容器里。
     */
    private Date beginTime;

    /**
     * 调用时间范围（结束）
     */
    private Date endTime;
}
