package plus.ruoyi.business.algorithmgateway.service;

import plus.ruoyi.business.algorithmgateway.domain.AiOutput;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiOutputConfigBo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiOutputConfigVo;

import java.util.List;

/**
 * 算法输出参数与样例服务
 * <p>
 * 出参规则整批替换，样例原文一条配置一份（b_ai_output_sample 的 config_id 唯一）。
 */
public interface IAiOutputConfigService {

    /**
     * 读取出参配置（规则 + 样例）
     *
     * @param configId 算法主键
     * @return 出参配置
     */
    AiOutputConfigVo getOutputConfig(Long configId);

    /**
     * 整批保存出参配置
     *
     * @param bo 出参配置
     */
    void saveOutputConfig(AiOutputConfigBo bo);

    /**
     * 取出参规则实体（调用拼装与解析用）
     *
     * @param configId 算法主键
     * @return 规则实体列表
     */
    List<AiOutput> listEntities(Long configId);
}
