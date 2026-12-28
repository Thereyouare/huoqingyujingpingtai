package plus.ruoyi.business.framestrategy.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 设备生效策略 VO
 * <p>
 * 调度器与总览页都用它回答同一个问题：这台设备这一轮到底按谁跑。
 * source 区分「命中分组策略」与「回落全局默认」；同一分组被多条策略覆盖属正常配置，
 * 调度按策略 id 升序取最早创建的一条，本 VO 只携带最终生效的那条。
 *
 */
@Data
public class EffectiveStrategyVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 策略ID */
    private Long strategyId;

    /** 策略名称 */
    private String strategyName;

    /** 是否全局默认策略 */
    private Integer isGlobal;

    /** 命中来源：GLOBAL 全局默认 / GROUP 分组策略 */
    private String source;

    /** 命中的分组名称（多个时逗号分隔） */
    private String matchedGroupNames;

    /** 策略状态 */
    private String status;

    /** 连续失败暂停阈值 */
    private Integer pauseAfterFail;

    /** 抽帧间隔（秒） */
    private Integer intervalSeconds;

    /** 每次抽帧张数 */
    private Integer grabCount;

    /** 生效时段开始 HH:mm */
    private String timeStart;

    /** 流类型 */
    private String streamType;

    /** 图片宽度 */
    private Integer imageWidth;

    /** 图片高度 */
    private Integer imageHeight;

    /** 图片质量 */
    private Integer imageQuality;

    /** 拉流连接超时（毫秒） */
    private Integer connectTimeout;

    /** 拉流读取超时（毫秒） */
    private Integer readTimeout;

    /** 算法建连超时（秒，生成任务时快照进 b_frame_task.ai_connect_timeout_seconds） */
    private Integer aiConnectTimeoutSeconds;

    /** 重试次数 */
    private Integer retryCount;

    /** 重试退避（秒） */
    private Integer retryBackoffSeconds;

    /** 最小识别间隔（秒） */
    private Integer aiMinIntervalSeconds;

    /** 识别并发 */
    private Integer aiConcurrency;

    /** 识别失败退避阈值 */
    private Integer backoffThreshold;

    /** 识别失败退避时长（秒） */
    private Integer backoffSeconds;

    /** 复用时间（小时），0 = 不复用，随任务下发采集端（复用窗口时长） */
    private Integer reuseWindowHours;

    /** 图片本地保留天数（生成任务时快照进 b_frame_task.image_keep_days） */
    private Integer imageKeepDays;

    /** 识别算法名称（逗号分隔，展示冗余） */
    private String algos;

    /** 识别算法ID串（逗号分隔，生成任务快照用，对应 b_ai_config.id） */
    private String algoIds;

    /** 绑定告警规则ID（逗号分隔，空=不告警） */
    private String ruleIds;
}
