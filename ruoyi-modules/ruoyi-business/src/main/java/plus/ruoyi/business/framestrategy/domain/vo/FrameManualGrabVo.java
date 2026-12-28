package plus.ruoyi.business.framestrategy.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 按策略手动抽帧的执行结果
 * <p>
 * 手动抽帧不落轮次（拍板口径 D10），调度页轮次列表看不到本次触发，
 * 所以生成/投递/失败计数必须由本对象同步返回给页面，作为本次触发的唯一留痕入口。
 * 任务行自身仍落调度明细并可进抽帧详情追溯。
 */
@Data
public class FrameManualGrabVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 策略ID */
    private Long strategyId;

    /** 策略名称 */
    private String strategyName;

    /** 生成任务数（= 本次覆盖设备数；人工停用设备不生成，不计入） */
    private Integer generatedCount;

    /** 投递成功数 */
    private Integer deliveredCount;

    /** 投递失败数（非运行中通道 + 消息投递失败） */
    private Integer failCount;

    /** 投递失败原因汇总，形如 QUEUE:2,STATE:1；无失败为空串 */
    private String failSummary;

    /** 业务提示（如「该策略当前无覆盖设备」）；正常触发为空 */
    private String message;
}
