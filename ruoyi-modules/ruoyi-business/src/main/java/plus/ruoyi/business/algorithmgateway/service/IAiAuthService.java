package plus.ruoyi.business.algorithmgateway.service;

import plus.ruoyi.business.algorithmgateway.domain.AiAuth;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiAuthBo;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiHeaderBo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiAuthVo;

import java.util.List;

/**
 * 算法鉴权与传输配置服务
 * <p>
 * v2 起鉴权只负责自己的读写（一个算法一份）；出参规则与样例拆到
 * {@link IAiOutputConfigService}，接口调试拆到 {@link IAiParamService}。
 */
public interface IAiAuthService {

    /**
     * 读取鉴权配置
     *
     * @param configId 算法主键
     * @return 鉴权视图，未配置时返回一条默认值（不落库）
     */
    AiAuthVo getAuth(Long configId);

    /**
     * 保存鉴权配置（不存在则新增，存在则更新）
     *
     * @param bo 鉴权业务对象
     * @return 影响行数
     */
    int saveAuth(AiAuthBo bo);

    /**
     * 读取鉴权实体（内部用，不做默认值兜底）
     *
     * @param configId 算法主键
     * @return 鉴权实体，未配置返回 null
     */
    AiAuth getAuthEntity(Long configId);

    /**
     * 读取请求头清单（子表 → BO，段列表 JSON 反序列化，变量行在前）
     * <p>
     * 请求预演与接口调试按这份清单逐行求值（AiInvokeSupport）。
     *
     * @param configId 算法主键
     * @return 行清单，无数据返回空列表
     */
    List<AiHeaderBo> getHeaderRows(Long configId);
}
