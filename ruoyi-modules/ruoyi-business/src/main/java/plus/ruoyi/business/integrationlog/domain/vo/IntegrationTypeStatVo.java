package plus.ruoyi.business.integrationlog.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 接口状态监控-按类型聚合视图
 * <p>
 * SQL 聚合填充基础统计字段，连续失败次数与健康状态由服务层计算。
 *
 * @author fire
 */
@Data
public class IntegrationTypeStatVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 日志类型 */
    private String logType;

    /** 调用总次数 */
    private Long total;

    /** 成功次数 */
    private Long successCount;

    /** 平均耗时(毫秒) */
    private Double avgCostMs;

    /** 最近调用时间 */
    private Date lastCallTime;

    /** 连续失败次数（从最近一次成功之后的失败累计，服务层计算） */
    private Integer consecutiveFails;

    /** 健康状态(normal正常 abnormal异常 silent未调用，服务层计算) */
    private String healthStatus;
}
