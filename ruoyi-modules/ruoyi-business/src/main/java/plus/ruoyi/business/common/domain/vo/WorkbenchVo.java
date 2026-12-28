package plus.ruoyi.business.common.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 工作台看板数据 VO
 *
 * @author 抓蛙师
 * @date 2026-09-14
 */
@Data
public class WorkbenchVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 核心指标卡片
     */
    private Indicators indicators;

    /**
     * 近7天告警趋势（按级别分线）
     */
    private AlarmTrend alarmTrend;

    /**
     * 近7天工单处置效率（已处置数量/平均处置时长）
     */
    private OrderTrend orderTrend;

    /**
     * 设备状态分布（在线/离线/禁用）
     */
    private List<NameValue> deviceStatusPie;

    /**
     * 待复核告警列表（最新5条）
     */
    private List<TodoReview> todoReviews;

    /**
     * 待处理工单列表（最新5条）
     */
    private List<TodoOrder> todoWorkOrders;


    /**
     * 核心指标卡片
     */
    @Data
    public static class Indicators implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 今日告警总数
         */
        private Long todayAlarmTotal;

        /**
         * 今日紧急告警数（level=3）
         */
        private Long urgentCount;

        /**
         * 今日重要告警数（level=2）
         */
        private Long importantCount;

        /**
         * 今日一般告警数（level=1）
         */
        private Long normalCount;

        /**
         * 今日提示告警数（level=0）
         */
        private Long noticeCount;

        /**
         * 待处理工单数（待接单+处理中）
         */
        private Long pendingWorkOrderCount;


        /**
         * 设备总数
         */
        private Long deviceTotalCount;

        /**
         * 在线设备数（启用且在线）
         */
        private Long deviceOnlineCount;

        /**
         * 设备在线率（百分比，1位小数）
         */
        private Double deviceOnlineRate;

        /**
         * AI识别调用次数（今日）
         */
        private Long aiCallCount;
    }

    /**
     * 告警趋势（近7天，按级别分线）
     */
    @Data
    public static class AlarmTrend implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * X轴日期（MM-dd，近7天升序）
         */
        private List<String> dates;

        /**
         * 各级别折线系列（紧急/重要/一般/提示）
         */
        private List<Series> series;
    }

    /**
     * 工单处置效率趋势（近7天）
     */
    @Data
    public static class OrderTrend implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * X轴日期（MM-dd，近7天升序）
         */
        private List<String> dates;

        /**
         * 每日已处置工单数（处置完成，按完成时间归日）
         */
        private List<Long> finishedCounts;

        /**
         * 每日平均处置时长（分钟，派单→处置完成，按完成时间归日）
         */
        private List<Double> avgDisposalMinutes;
    }

    /**
     * 图表系列
     */
    @Data
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    public static class Series implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 系列名称
         */
        private String name;

        /**
         * 系列数据（与 dates 下标对应）
         */
        private List<Long> data;
    }

    /**
     * 名称数值项（饼图）
     */
    @Data
    public static class NameValue implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 名称
         */
        private String name;

        /**
         * 数量
         */
        private Long value;
    }

    /**
     * 待复核告警项
     */
    @Data
    public static class TodoReview implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 告警ID
         */
        private Long ticketId;

        /**
         * 告警编号
         */
        private String ticketNo;

        /**
         * 通道名称
         */
        private String channelName;

        /**
         * 告警等级：0提示 1一般 2重要 3紧急
         */
        private String level;

        /**
         * 告警时间
         */
        private Date alarmTime;

        /**
         * 路由值班区域名称
         */
        private String routeAreaName;

        /**
         * 公共池标识（0否 1是）
         */
        private Integer poolFlag;

    }

    /**
     * 待处理工单项
     */
    @Data
    public static class TodoOrder implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 工单ID
         */
        private Long orderId;

        /**
         * 工单编号
         */
        private String orderNo;

        /**
         * 通道名称
         */
        private String channelName;

        /**
         * 告警等级：0提示 1一般 2重要 3紧急
         */
        private String level;

        /**
         * 状态：0待接单 1处理中
         */
        private String status;

        /**
         * 派单时间
         */
        private Date dispatchTime;


    }
}
