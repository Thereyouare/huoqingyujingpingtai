package plus.ruoyi.business.framestrategy.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 通道健康度 VO（观测页「通道健康度」页签一行）
 * <p>
 * 健康度判定：异常 = 运行态已是异常暂停，或窗口内成功率为 0；
 * 亚健康 = 成功率低于 90%，或平均取流耗时高于全平台均值 3 倍；其余正常。
 * 判定理由写在 mainFailReason 与 pauseReason 上，避免页面只给一个红点说不出原因。
 *
 */
@Data
public class FrameChannelHealthVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 设备ID */
    private Long deviceId;

    /** 设备编码 */
    private String deviceCode;

    /** 设备名称 */
    private String deviceName;

    /** 所属分组名称 */
    private String groupNames;

    /** 生效策略名称 */
    private String strategyName;

    /** 运行状态：1正常 2手动停用 3异常暂停 */
    private Integer runStatus;

    /** 运行状态中文名 */
    private String runStatusName;

    /** 窗口内成功率（%），无样本时为 null */
    private Double successRate;

    /** 平均取流耗时（毫秒） */
    private Long avgGrabCostMs;

    /** 窗口内失败次数 */
    private Integer failCount;

    /** 最近抽帧时间 */
    private Date lastGrabTime;

    /** 健康度：1正常 2亚健康 3异常 */
    private Integer healthStatus;

    /** 健康度中文名 */
    private String healthStatusName;

    /** 主要失败原因（取出现次数最多的 error_message 前 20 字） */
    private String mainFailReason;

    /** 暂停原因（运行态为异常暂停时非空） */
    private String pauseReason;
}
