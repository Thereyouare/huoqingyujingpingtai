package plus.ruoyi.business.algorithmgateway.domain;

import plus.ruoyi.common.tenant.core.TenantEntity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * AI接口配置对象 b_ai_config
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_ai_config")
public class AiConfig extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 配置名称（即算法名称，展示用）
     * <p>
     * 与 version 组合构成唯一键，同一名称下可登记多个版本便于灰度；
     * 下游（抽帧策略、算法结果、告警规则）一律按本表主键 id 关联，名称不再作为匹配键。
     */
    private String configName;

    /**
     * 算法版本（如 1.0.0）
     * <p>
     * 「名称 + 版本」唯一；同一算法名称下同一时刻只允许一个版本处于启用状态，
     * 否则「算法ID → 告警规则」就没有唯一指向。
     */
    private String version;

    /**
     * 适用场景（字典 algo_scene，多选时逗号拼接，如 "1,3"）
     * <p>
     * 只作选算法的参考信息，不参与识别链路的路由判断。
     */
    private String sceneTags;

    /**
     * AI平台编码（字典 fire_ai_platform，如 tele 电信星河，用于策略路由）
     */
    private String platform;

    /**
     * 接口地址
     */
    private String apiUrl;

    /**
     * 电信星河 X-APP-ID（账号ID）
     */
    private String appId;

    /**
     * 电信星河 X-APP-KEY（AES加密存储）
     */
    private String appKey;

    /**
     * 区域（省份拼音缩写，如 BJ/HE）
     */
    private String region;

    /**
     * 设备uuid（Device-Uuid 请求头）
     */
    private String deviceUuid;

    /**
     * 超时时间（秒，5-60）
     */
    private Integer timeout;

    /**
     * 重试次数（0-5）
     */
    private Integer retryTimes;

    /**
     * 调用方式（字典 algo_call_mode：0同步 1异步）
     * <p>
     * 现网两家平台都是同步 HTTP，异步目前只落库留痕；
     * 真正的异步识别由「消息中枢」的消费者驱动，不配回调地址。
     */
    private String callMode;

    /**
     * 状态（字典 algo_status：0草稿 1启用 2停用），同一算法名称下仅一个版本启用
     */
    private String status;

    /**
     * 备注
     */
    private String remark;

    /**
     * 是否删除
     */
    @TableLogic
    private String isDeleted;
}
