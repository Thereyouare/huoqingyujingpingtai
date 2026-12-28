package plus.ruoyi.business.framestrategy.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.util.Date;

/**
 * 抽帧任务对象 b_frame_task
 * <p>
 * 调度产生任务、任务投递到队列、执行端按任务号取任务执行——三者都围绕这一行，
 * 「谁在处理、重试几次、失败为什么」全部可查；这也是旧实现「按策略行执行」的最大问题
 * （旧实现没有任务概念，一次失败只能看到策略上的一个摘要）。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_frame_task")
public class FrameTask extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @TableId(value = "id")
    private Long id;

    /** 任务号：FT + yyyyMMdd + 6位 */
    private String taskNo;

    /** 所属轮次号 */
    private String roundNo;

    /** 设备主键 */
    private Long deviceId;

    /** 设备编码 */
    private String deviceCode;

    /** 设备名称 */
    private String deviceName;

    /** 所属分组名称（多分组用逗号连接） */
    private String groupNames;

    /** 生效策略ID */
    private Long strategyId;

    /** 生效策略名称冗余 */
    private String strategyName;

    /** 本次要调的算法名称（逗号分隔） */
    private String algoNames;

    /** 任务类型：1取流抽帧（字典 frame_task_type） */
    private Integer taskType;

    /** 任务状态：0已生成 1已投递 2执行中 3已完成 4已失败 5已跳过 */
    private Integer status;

    /** 跳过原因：1~6（字典 frame_skip_reason） */
    private Integer skipReason;

    /** 投递失败原因：1队列不可用 2消息体积超限 */
    private Integer deliverFailReason;

    /** 执行失败原因 */
    private String failReason;

    /** 抽帧时间：取流任务为实际取图时间 */
    private Date grabTime;

    /** 执行开始时间 */
    private Date beginTime;

    /** 执行结束时间 */
    private Date endTime;

    /** 执行耗时(毫秒) */
    private Long costMs;

    /** 执行节点主键（关联节点注册表，执行端写结果时回填自己的节点） */
    private Long nodeId;

    // ==================== 以下为「任务参数快照」====================
    // 队列里只送信封（msgId/taskId/taskNo/deviceCode/taskType/密钥），
    // 执行端按 task_id 回库读下面这些列。为什么固化在任务行上而不是让执行端去读策略：
    // 执行端不该实现「通道级 > 分组继承 > 全局默认」这套合并规则，
    // 也不该遇到「策略改到一半、参数漂移」的情况——任务生成那一刻的参数就是这次执行的参数。

    /** 流类型：rtsp/rtmp/flv，执行端按它决定取哪一路地址；地址本身由执行端自己换，控制面不保存 */
    private String streamType;

    /** 本次抽几张（1~10） */
    private Integer grabCount;

    /** 生效时段开始时间 HH:mm（起持续 24 小时） */
    private String timeStart;

    /** 图片宽度(像素) */
    private Integer imageWidth;

    /** 图片高度(像素) */
    private Integer imageHeight;

    /** 图片质量(1-100) */
    private Integer imageQuality;

    /** 取流连接超时(秒) */
    private Integer connectTimeoutSeconds;

    /** 取流读超时(秒) */
    private Integer readTimeoutSeconds;

    /** 失败重试次数 */
    private Integer retryCount;

    /** 重试退避基数(秒) */
    private Integer retryBackoffSeconds;

    /** 同一设备两次调 AI 的最小间隔(秒) */
    private Integer aiMinIntervalSeconds;

    /** AI 并发数 */
    private Integer aiConcurrency;

    /** 连续失败多少次开始退避 */
    private Integer backoffThreshold;

    /** 退避时长(秒) */
    private Integer backoffSeconds;

    /** 连续失败多少次后暂停该通道 */
    private Integer pauseAfterFail;

    /** 是否允许复用图(1允许 0不允许)：历史快照列，1207 R2 起不再写入新值 */
    @Deprecated
    private String reuseEnabled;

    /** 复用图的有效时间窗(小时)，0 = 不复用（1207 R1：由分钟改为小时） */
    private Integer reuseWindowHours;

    /** 本次要匹配的告警规则ID串，逗号分隔；空串=只识别不告警 */
    private String ruleIds;

    /** 算法调用参数快照 JSON（不含 appKey，密钥只走队列） */
    private String algoJson;

    /** 算法资产ID列表（逗号分隔，对应 b_algorithm_asset.id，顺序与 algo_json 一致） */
    private String algoIds;

    /** 算法目录ID列表（逗号分隔，对应 b_ai_config.id，顺序与 algo_json 一致；回写时按它把帧记录的算法名称映射成算法ID） */
    private String algoConfigIds;

    /** 算法建连超时(秒，源自抽帧策略)：执行端调算法网关时用，避免慢接口拖住整轮抽帧 */
    private Integer aiConnectTimeoutSeconds;

    /** 图片本地保留天数（执行端据此清理，落盘时用） */
    private Integer imageKeepDays;

    /** 接口调用开始时间（执行端写：第一次调外部接口的时刻） */
    private Date apiBeginTime;

    /** 接口调用结束时间（执行端写：最后一次外部接口返回的时刻） */
    private Date apiEndTime;

    /** 是否删除(0正常 1已删除) */
    @TableLogic
    private String isDeleted;
}
