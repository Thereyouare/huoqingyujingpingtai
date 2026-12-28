package plus.ruoyi.business.framestrategy.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import plus.ruoyi.business.framestrategy.domain.FrameStrategy;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 抽帧策略 VO
 * <p>
 * 除实体字段外，列表还要三样东西：分组 ID 与名称（编辑回显与列表折叠展示）、
 * 算法/规则的名称（后端按 ID 回填，页面不直接展示裸 ID）、覆盖设备数（删除拦截与停用提示都要说「多少台设备」）。
 * ruleNames 里查不到的规则显式写成「已删除规则#12」，避免页面出现空白行让人以为没绑。
 *
 */
@Data
@AutoMapper(target = FrameStrategy.class)
public class FrameStrategyVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 策略名称 */
    private String strategyName;

    /** 是否全局默认策略：1是 0否 */
    private Integer isGlobal;

    /** 覆盖的设备分组ID（编辑回显用） */
    private List<Long> groupIds;

    /** 覆盖的分组名称，逗号分隔（列表展示，超过 3 个由页面折叠） */
    private String groupNames;

    /** 识别算法ID串，逗号分隔（存储值，对应算法目录 b_ai_config.id） */
    private String algoIds;

    /** 识别算法名称数组（页面回显用，后端按 algoIds 回填） */
    private List<String> algoNames;

    /** 绑定的告警规则ID，逗号分隔（存储值） */
    private String ruleIds;

    /** 绑定的告警规则名称数组（空表示只识别不告警） */
    private List<String> ruleNames;

    /** 绑定规则数量（列表里为 0 时显红色「未绑定」） */
    private Integer ruleCount;

    /** 覆盖设备数（删除拦截、停用提示用） */
    private Integer deviceCount;

    /** 流类型：flv/rtmp/rtsp */
    private String streamType;

    /** 抽帧间隔（秒） */
    private Integer intervalSeconds;

    /** 每次抽帧张数 */
    private Integer grabCount;

    /** 生效时段开始 HH:mm，空表示全天 */
    private String timeStart;

    /** 图片宽度（像素） */
    private Integer imageWidth;

    /** 图片高度（像素） */
    private Integer imageHeight;

    /** 图片质量 */
    private Integer imageQuality;

    /** 图片本地保留天数 */
    private Integer imageKeepDays;

    /** 拉流连接超时（毫秒） */
    private Integer connectTimeout;

    /** 拉流读取超时（毫秒） */
    private Integer readTimeout;

    /** 算法建连超时（秒，源自抽帧策略，生成任务时快照进 b_frame_task.ai_connect_timeout_seconds） */
    private Integer aiConnectTimeoutSeconds;

    /** 拉流失败重试次数 */
    private Integer retryCount;

    /** 重试退避间隔（秒） */
    private Integer retryBackoffSeconds;

    /** 最小 AI 调用间隔（秒） */
    private Integer aiMinIntervalSeconds;

    /** AI 识别并发上限 */
    private Integer aiConcurrency;

    /** AI 连续失败 N 次触发退避 */
    private Integer backoffThreshold;

    /** AI 失败退避时长（秒） */
    private Integer backoffSeconds;

    /** 连续失败暂停阈值：连续失败达到该次数即置设备异常暂停 */
    private Integer pauseAfterFail;

    /** 是否复用：1 开（复用取图）/ 0 关（取流抽帧），1222 起有效 */
    private String reuseEnabled;

    /** 复用时间（小时），0 表示不复用，随任务下发采集端（复用窗口时长） */
    private Integer reuseWindowHours;

    /** 策略状态：0草稿 1生效 2停用 */
    private String status;

    /** 策略状态中文名 */
    private String statusName;

    /** 运行状态摘要：如「3 台正常 / 1 台异常暂停」，列表一列看全局 */
    private String runStatusSummary;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;
}
