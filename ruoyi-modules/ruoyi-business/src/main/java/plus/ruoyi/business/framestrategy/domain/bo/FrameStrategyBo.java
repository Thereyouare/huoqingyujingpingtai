package plus.ruoyi.business.framestrategy.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.business.framestrategy.domain.FrameStrategy;
import plus.ruoyi.business.framestrategy.domain.vo.FrameStrategyVo;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

import java.util.List;

/**
 * 抽帧策略 BO（新增 / 修改 / 查询共用）
 * <p>
 * 为什么查询条件也放在这里：策略页的查询项（strategyName 模糊、groupName、algoId、status、searchValue）
 * 与保存字段完全同域，单拆一个 Query 类会出现「保存校验加在 Query 上」这种错位引用。
 * searchValue 覆盖 strategy_name / group_names / algos（来自 BaseEntity，algos 为按 ID 回填的名称冗余列）。
 * <p>
 * groupIds 只在保存时使用（一次覆盖多个设备分组），列表回显走 FrameStrategyVo.groupIds。
 * 全局默认策略固定 id=1、isGlobal=1，保存时忽略 groupIds（保留全局默认策略行）。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = FrameStrategy.class),
    @AutoMapper(target = FrameStrategyVo.class)
})
public class FrameStrategyBo extends BaseEntity {

    /** 主键ID（修改必填） */
    @NotNull(message = "策略ID不能为空", groups = {EditGroup.class})
    private Long id;

    /** 策略名称，全局唯一 */
    @NotBlank(message = "策略名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 64, message = "策略名称不能超过 64 个字符")
    private String strategyName;

    /** 是否全局默认策略（仅查询与详情回显用，新增时由后端强制） */
    private Integer isGlobal;

    /** 覆盖的设备分组（"请至少选择一个设备分组"由 Service 校验，不用 @NotEmpty，全局策略允许为空） */
    private List<Long> groupIds;

    /** 识别算法ID串，逗号分隔（多算法各调一次，对应算法目录 b_ai_config.id） */
    @NotBlank(message = "请至少选择一个识别算法", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 500, message = "识别算法ID串不能超过 500 个字符")
    private String algoIds;

    /** 绑定的告警规则ID，逗号分隔；空表示只识别不告警 */
    @Size(max = 255, message = "绑定规则不能超过 255 个字符")
    private String ruleIds;

    /** 流类型：flv / rtmp / rtsp */
    @NotBlank(message = "流类型不能为空", groups = {AddGroup.class, EditGroup.class})
    @Pattern(regexp = "^(flv|rtmp|rtsp)$", message = "流类型只能是 flv / rtmp / rtsp")
    private String streamType;

    /** 抽帧间隔（秒） */
    @NotNull(message = "抽帧间隔不能为空", groups = {AddGroup.class, EditGroup.class})
    @Min(value = 5, message = "抽帧间隔最小为 5 秒")
    @Max(value = 3600, message = "抽帧间隔最大为 3600 秒")
    private Integer intervalSeconds;

    /** 每次抽帧张数 */
    @NotNull(message = "抽帧张数不能为空", groups = {AddGroup.class, EditGroup.class})
    @Min(value = 1, message = "抽帧张数最小为 1")
    @Max(value = 10, message = "抽帧张数最大为 10")
    private Integer grabCount;

    /** 生效时段开始 HH:mm，空表示全天；从开始起持续 24 小时 */
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "生效时段开始时间格式应为 HH:mm")
    private String timeStart;

    /** 图片宽度（像素），0 表示保持原始宽度 */
    @Min(value = 0, message = "图片宽度不能为负数")
    @Max(value = 4096, message = "图片宽度不能超过 4096")
    private Integer imageWidth;

    /** 图片高度（像素），0 表示保持原始高度 */
    @Min(value = 0, message = "图片高度不能为负数")
    @Max(value = 4096, message = "图片高度不能超过 4096")
    private Integer imageHeight;

    /** 图片质量 1~100 */
    @Min(value = 1, message = "图片质量最小为 1")
    @Max(value = 100, message = "图片质量最大为 100")
    private Integer imageQuality;

    /**
     * 图片本地保留天数
     * <p>
     * 图片暂存执行端本地磁盘，超过这个天数的文件由执行端自己清理。
     * 放在策略里而不是控制面全局配置：不同场景的取证需求不一样，
     * 一张火点图可能需要留满 30 天，而某台调试用的设备只留 1 天。
     */
    @Min(value = 1, message = "图片保留天数最小为 1 天")
    @Max(value = 365, message = "图片保留天数不能超过 365 天")
    private Integer imageKeepDays;

    /** 拉流连接超时（毫秒） */
    private Integer connectTimeout;

    /** 拉流读取超时（毫秒） */
    private Integer readTimeout;

    /** 算法建连超时（秒，默认 5）：限制调算法网关的等待上限，避免慢接口拖住整轮抽帧 */
    @Min(value = 1, message = "算法建连超时最小为 1 秒")
    @Max(value = 60, message = "算法建连超时不能超过 60 秒")
    private Integer aiConnectTimeoutSeconds;

    /** 拉流失败重试次数 */
    @Min(value = 0, message = "重试次数不能为负数")
    @Max(value = 10, message = "重试次数不能超过 10")
    private Integer retryCount;

    /** 重试退避间隔（秒） */
    private Integer retryBackoffSeconds;

    /** 最小 AI 调用间隔（秒），0 表示不限制 */
    private Integer aiMinIntervalSeconds;

    /** AI 识别并发上限 */
    private Integer aiConcurrency;

    /** AI 连续失败 N 次触发退避 */
    private Integer backoffThreshold;

    /** AI 失败退避时长（秒） */
    private Integer backoffSeconds;

    /** 连续失败暂停阈值：连续失败达到该次数即置设备异常暂停 */
    private Integer pauseAfterFail;

    /**
     * 是否复用：1 开（本策略任务「复用取图」，不拉流）/ 0 关（「取流抽帧」）
     * <p>
     * 只决定任务类型；复用范围由执行端自行判断，控制面不参与。
     */
    @Pattern(regexp = "^[01]$", message = "是否复用只能是 1（开）或 0（关）")
    private String reuseEnabled;

    /**
     * 复用时间（小时），0 表示不复用，随任务下发采集端（复用窗口时长）
     * <p>
     * 1222 口径：这是「本策略产出的图可被别人复用多久」的供给时效，与是否复用开关相互独立；
     * 复用判定已下沉采集端，控制面只把窗口时长作为参数下发。
     */
    @Min(value = 0, message = "复用时间不能小于 0 小时")
    @Max(value = 168, message = "复用时间最大为 168 小时")
    private Integer reuseWindowHours;

    /** 策略状态：0草稿 1生效 2停用 */
    @Pattern(regexp = "^[0-2]$", message = "策略状态只能是 0草稿 / 1生效 / 2停用")
    private String status;

    /** 分组名称（查询用，模糊） */
    private String groupName;

    /** 算法ID（查询用，精确匹配 algo_ids 逗号串） */
    private Long algoId;

    /** 备注 */
    @Size(max = 500, message = "备注不能超过 500 个字符")
    private String remark;
}
