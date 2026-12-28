package plus.ruoyi.business.workorder.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 工单统计视图对象（6.5：按状态统计、按处置人统计、平均处置时长）
 *
 */
@Data
public class WorkOrderStatisticsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 按状态统计数量：key=状态(0待接单/1处理中/2已完成/3已关闭)
     */
    private Map<String, Long> statusCounts;

    /**
     * 按处置人统计（已完成+已关闭工单）：处置人名称、处置数量、平均处置时长(分钟)
     */
    private List<AssigneeStat> assigneeStats;

    /**
     * 平均处置时长（分钟，派单→处置完成，全部已完成/已关闭工单）
     */
    private Double avgDisposalMinutes;


    /**
     * 按处置人统计项
     */
    @Data
    public static class AssigneeStat implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 处置人名称
         */
        private String assigneeUserName;

        /**
         * 处置工单数（已完成+已关闭）
         */
        private Long totalCount;

        /**
         * 平均处置时长（分钟，派单→处置完成）
         */
        private Double avgDisposalMinutes;
    }
}
