package plus.ruoyi.business.framestrategy.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.util.List;

/**
 * 抽帧策略对象 b_frame_strategy
 * <p>
 * 一条策略覆盖一到多个设备分组（关联关系在 {@code b_frame_strategy_group}）；
 * {@code is_global=1} 的一行（固定 id=1）是全局默认策略，未命中任何分组策略的设备使用它。
 * 策略参数不再「空值继承全局」：分组策略与全局策略都填全套参数，页面用全局值作为新增时的初值，
 * 否则一条策略的有效值要跨两张行拼出来，排障时说不清「这条设备到底用的哪个间隔」。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_frame_strategy")
public class FrameStrategy extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id（全局默认行固定为1） */
    @TableId(value = "id")
    private Long id;

    /** 策略名称，全局唯一（不含已删除） */
    private String strategyName;

    /** 是否全局默认策略：1是 0否（全局行不可删除、不可停用） */
    private Integer isGlobal;

    /** 覆盖分组名称冗余（逗号分隔，列表页展示用，真值在 b_frame_strategy_group） */
    private String groupNames;

    /** 识别算法名称（逗号分隔，展示冗余：保存时后端按 algoIds 回填） */
    private String algos;

    /** 识别算法ID串（逗号分隔，对应算法目录 b_ai_config.id；策略与算法的唯一关联键） */
    private String algoIds;

    /** 绑定的告警规则ID（逗号分隔，白名单语义：空=只识别不告警） */
    private String ruleIds;

    /** 流类型：flv/rtmp/rtsp */
    private String streamType;

    /** 抽帧间隔(秒) */
    private Integer intervalSeconds;

    /** 每次抽帧张数(1~10) */
    private Integer grabCount;

    /** 生效时段开始 HH:mm，空=全天；从开始时刻起持续 24 小时 */
    private String timeStart;

    /** 抽帧图片宽度(像素)，0原始宽度 */
    private Integer imageWidth;

    /** 抽帧图片高度(像素)，0原始高度 */
    private Integer imageHeight;

    /** 图片质量(1-100) */
    private Integer imageQuality;

    /** 拉流连接超时(毫秒) */
    private Integer connectTimeout;

    /** 拉流读取超时(毫秒) */
    private Integer readTimeout;

    /**
     * 算法建连超时(秒，默认 5)
     * <p>
     * 与拉流的 connect_timeout（毫秒）不是一回事：这里限制的是「调算法网关建立连接」的等待上限。
     * 算法平台慢的时候不加限制会把整轮抽帧拖住，所以做成策略级参数，
     * 生成任务时快照进 {@code b_frame_task.ai_connect_timeout_seconds} 交给执行端。
     */
    private Integer aiConnectTimeoutSeconds;

    /** 拉流失败重试次数 */
    private Integer retryCount;

    /** 重试退避间隔(秒) */
    private Integer retryBackoffSeconds;

    /** 最小AI调用间隔(秒)，0=不限制 */
    private Integer aiMinIntervalSeconds;

    /** AI识别并发上限 */
    private Integer aiConcurrency;

    /** AI连续失败N次触发退避 */
    private Integer backoffThreshold;

    /** AI失败退避时长(秒) */
    private Integer backoffSeconds;

    /** 连续失败暂停阈值：连续抽帧失败达到该次数即置设备异常暂停（默认 5） */
    private Integer pauseAfterFail;

    /**
     * 是否复用（1222 起恢复为有效列）：1=开（本策略的抽帧任务「复用取图」，不拉流）、0/空=关（「取流抽帧」）
     * <p>
     * 只决定任务类型，不决定「能不能复用别人的图」的范围（同设备/同分组由执行端自行判断，控制面不参与）；
     * 与 {@link #reuseWindowHours} 相互独立：关开关但复用时间&gt;0 时，本策略产出的图仍可被别人复用。
     */
    private String reuseEnabled;

    /**
     * 复用时间（小时）：本策略产出的图在多少小时内可被「是否复用=开」的任务复用，0 = 我的图不被复用
     * <p>
     * 这是**供给时效**，与本次任务是否复用别人无关，也不参与任务类型判定（1222 BR-03/BR-04）；
     * 复用判定与选图仍由执行端自行完成，控制面只把时长随任务下发。
     */
    private Integer reuseWindowHours;

    /**
     * 图片本地保留天数（默认 7）
     * <p>
     * 图片暂时存执行端本地磁盘，保留多久是业务可调项，所以放在策略页上而不是写在配置文件里；
     * 生成任务时快照进 {@code b_frame_task.image_keep_days}，执行端按任务行上的值清理，改策略不影响已下发的任务。
     */
    private Integer imageKeepDays;

    /** 策略状态：0草稿 1生效 2停用（字典 frame_strategy_status） */
    private Integer status;

    /** 是否删除(0正常 1已删除) */
    @TableLogic
    private String isDeleted;

    /**
     * 覆盖的设备分组ID集合（不落库，仅用于新增/修改与详情回显）
     * <p>
     * 真值在 b_frame_strategy_group 表里，一个分组只能归一条策略。
     */
    @TableField(exist = false)
    private List<Long> groupIds;
}
