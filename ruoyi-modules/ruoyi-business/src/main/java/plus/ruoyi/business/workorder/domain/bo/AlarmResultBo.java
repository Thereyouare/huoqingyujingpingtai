package plus.ruoyi.business.workorder.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * AI告警结果接收对象（供抽帧服务调用）
 * <p>
 * 抽帧服务调算法接口后，把「算法 + 识别结果编码 + 设备信息 + 命中帧」一起推过来，
 * 本系统据此按「算法 + 识别结果」唯一命中一条告警规则，再按设备归属找到分组负责人。
 *
 */
@Data
public class AlarmResultBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 通道ID
     */
    @NotNull(message = "通道ID不能为空")
    private Long channelId;

    /**
     * 通道编码
     */
    private String channelCode;

    /**
     * 通道名称
     */
    private String channelName;

    /**
     * 所属区域
     */
    private String regionName;

    /**
     * 设备ID：优先用该值定位设备与分组；为空时回退用通道ID
     */
    private Long deviceId;

    /**
     * 设备分组ID：算法侧已带出分组时可直接传，为空时由服务端按设备归属查询
     */
    private Long groupId;

    /**
     * 识别算法名称（展示/留痕用；执行端契约保持不变，仍必传）
     */
    @NotBlank(message = "识别算法不能为空")
    private String algo;

    /**
     * 识别算法ID（b_ai_config.id）：规则匹配按它精确进行；为空时控制面按算法名称现查兜底
     */
    private Long algoId;

    /**
     * 识别结果编码（如 fire / smoke）：与告警规则配置里的告警类型一致
     */
    @NotBlank(message = "识别结果编码不能为空")
    private String alarmType;

    /**
     * 识别结果中文名（算法侧返回，用于快照展示）
     */
    private String algoResultName;

    /**
     * 告警时间（AI识别时间，空则取当前时间）
     */
    private Date timestamp;

    /**
     * AI置信度（0-1）
     */
    private Double confidence;

    /**
     * 目标框坐标列表JSON（如 [{x,y,width,height}]）
     */
    private String bboxJson;

    /**
     * 命中帧编号
     */
    private String frameNo;

    /**
     * 命中帧抽帧时间
     */
    private Date frameTime;

    /**
     * 命中帧存储路径
     */
    private String framePath;

    /**
     * 现场图片（demo版BASE64存储：纯BASE64或dataURL均可，服务端自动补前缀；后期优化为OSS地址）
     */
    private String imageUrl;

    /**
     * AI原始响应（保留备查）
     */
    private String rawResponse;

    /**
     * 允许命中的告警规则ID白名单
     * <p>
     * 抽帧策略上的「绑定告警规则」由调用方传进来，只允许这些规则参与匹配。
     * 为 null 表示不限制（老口径：手工调试、接口直调）；不接受空列表（见 IAlarmRuleDao 约定）。
     */
    private List<Long> allowedRuleIds;
}
