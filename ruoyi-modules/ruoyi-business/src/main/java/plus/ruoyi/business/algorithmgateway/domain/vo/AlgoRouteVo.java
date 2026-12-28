package plus.ruoyi.business.algorithmgateway.domain.vo;

import plus.ruoyi.business.algorithmgateway.domain.AiConfig;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 算法路由结果视图对象
 * <p>
 * 识别链路的入口产物：给定算法名称，解析出「本次要用哪一条算法配置」。
 * 控制面不做主备切换，因此这里没有备份算法、熔断、配额相关字段。
 *
 */
@Data
public class AlgoRouteVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 命中的算法配置主键
     */
    private Long id;

    /**
     * 算法名称（= b_ai_config.config_name）
     */
    private String algoName;

    /**
     * 算法版本
     */
    private String algoVersion;

    /**
     * AI平台编码
     */
    private String platform;

    /**
     * 接口地址
     */
    private String apiUrl;

    /**
     * 超时时间（秒）
     */
    private Integer timeout;

    /**
     * 重试次数
     */
    private Integer retryTimes;

    /**
     * 调用方式（0同步 1异步）
     */
    private String callMode;

    /**
     * 解密的算法配置实体（仅供服务内部调用，不参与序列化、不返回前端）
     */
    private transient AiConfig config;

    /**
     * 输入参数树（平铺；执行端按 parentId 组树）
     */
    private List<AiParamVo> params = new ArrayList<>();

    /**
     * 鉴权与传输配置（无配置时为空对象，保证键始终存在）
     */
    private AiAuthVo auth = new AiAuthVo();

    /**
     * 输出解析规则
     */
    private List<AiOutputVo> outputs = new ArrayList<>();
}
