package plus.ruoyi.business.framestrategy.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 单台设备的窗口统计（内部聚合结果，健康度由服务层再套阈值判定）
 *
 */
@Data
public class FrameDeviceStatVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 设备主键
     */
    private Long deviceId;

    /**
     * 计入失败率分母的任务数（只含已完成 + 已失败）
     */
    private Long countedCount;

    /**
     * 已完成任务数
     */
    private Long doneCount;

    /**
     * 已失败任务数
     */
    private Long failCount;


    /**
     * 平均任务总耗时（毫秒）
     */
    private Long avgCostMs;

    /**
     * 平均取流耗时（毫秒）
     */
    private Long avgGrabCostMs;

    /**
     * 最后一次任务时间
     */
    private Date lastTaskTime;

    /**
     * 主要失败原因（失败次数最多的那条，截断后）
     */
    private String mainFailReason;
}
