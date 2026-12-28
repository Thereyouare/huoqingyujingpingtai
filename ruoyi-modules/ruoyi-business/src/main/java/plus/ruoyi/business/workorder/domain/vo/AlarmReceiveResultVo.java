package plus.ruoyi.business.workorder.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI告警接收结果视图对象（API-M04-01 响应，供 M03 调用）
 *
 */
@Data
public class AlarmReceiveResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 工单ID（重复告警时为主工单ID）
     */
    private Long ticketId;

    /**
     * 工单编号（重复告警时为主工单编号）
     */
    private String ticketNo;

    /**
     * 工单状态
     */
    private String status;

    /**
     * 是否重复告警（true-被去重合并，未生成新工单）
     */
    private Boolean isDuplicate;
}
