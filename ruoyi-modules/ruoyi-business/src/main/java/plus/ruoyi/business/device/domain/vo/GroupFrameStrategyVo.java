package plus.ruoyi.business.device.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 分组抽帧策略覆盖情况视图
 * <p>
 * 设备分组页的「抽帧策略」页签只回答一个问题：这个分组当前被哪条策略覆盖，用的是哪套参数。
 * 抽帧参数本身在「通道抽帧策略」里配置，这里只读，不做修改入口。
 *
 */
@Data
public class GroupFrameStrategyVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 是否被某条生效策略覆盖（false 时其余字段为 null） */
    private Boolean covered;

    /** 覆盖本分组的策略ID */
    private Long strategyId;

    /** 覆盖本分组的策略名称 */
    private String strategyName;

    /** 抽帧间隔(秒) */
    private Integer intervalSeconds;

    /** 每次抽帧张数，0 表示持续抽帧 */
    private Integer grabCount;

    /** 识别算法名称，逗号分隔 */
    private String algos;

    /** 绑定告警规则名称，逗号分隔；空串表示只识别不告警 */
    private String ruleNames;

    /** 生效时段起点(HH:mm)，策略是从该时间点起持续 24 小时 */
    private String timeStart;

    /** 策略来源：分组绑定 / 全局默认 */
    private String sourceName;
}
