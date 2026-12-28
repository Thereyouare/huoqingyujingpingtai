package plus.ruoyi.business.framestrategy.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 通道运行态（策略页「运行状态」页签）
 *
 */
@Data
public class FrameChannelStateVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 运行态主键
     */
    private Long id;

    /**
     * 设备主键
     */
    private Long deviceId;

    /**
     * 设备编码
     */
    private String deviceCode;

    /**
     * 设备名称
     */
    private String deviceName;

    /**
     * 设备所属分组（展示用，逗号分隔）
     */
    private String groupNames;

    /**
     * 当前生效策略名称
     */
    private String strategyName;

    /**
     * 运行状态（1正常 2手动停用 3异常暂停）
     */
    private Integer runStatus;

    /**
     * 运行状态中文
     */
    private String runStatusName;

    /**
     * 最后一次抽帧时间
     */
    private Date lastGrabTime;

    /**
     * 最后一次任务号
     */
    private String lastTaskNo;

    /**
     * 最后一次结果摘要
     */
    private String lastResult;

    /**
     * 连续失败次数
     */
    private Integer continuousFail;

    /**
     * 暂停原因
     */
    private String pauseReason;

    /**
     * 设备在线状态（1在线 0离线），来自设备表
     */
    private Integer onlineStatus;
}
