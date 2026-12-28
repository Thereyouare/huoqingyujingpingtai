package plus.ruoyi.business.workorder.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 告警趋势视图对象（按天聚合）
 *
 */
@Data
public class AlarmTrendVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 日期（yyyy-MM-dd） */
    private String statDate;

    /** 当日告警数 */
    private Long alarmCount;

    /** 当日已闭环数 */
    private Long closedCount;

    /** 当日误报数 */
    private Long falseCount;
}
