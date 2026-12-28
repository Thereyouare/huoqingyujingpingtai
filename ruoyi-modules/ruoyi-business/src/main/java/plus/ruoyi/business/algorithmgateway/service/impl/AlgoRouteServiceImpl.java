package plus.ruoyi.business.algorithmgateway.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.algorithmgateway.domain.AiConfig;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiAuthVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiOutputVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiParamVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AlgoRouteVo;
import plus.ruoyi.business.algorithmgateway.service.IAiAuthService;
import plus.ruoyi.business.algorithmgateway.service.IAiConfigService;
import plus.ruoyi.business.algorithmgateway.service.IAiOutputConfigService;
import plus.ruoyi.business.algorithmgateway.service.IAiParamService;
import plus.ruoyi.business.algorithmgateway.service.IAlgoRouteService;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.MapstructUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 算法路由服务实现
 * <p>
 * 把「算法名称」翻译成一次具体调用所需的全部参数：地址、超时、重试次数、调用方式，
 * 并附上已解密的完整配置。名称与版本的绑定关系由算法目录维护，
 * 这里只负责在调用前做一次存在性判断，取不到就明确报错，不返回半成品。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlgoRouteServiceImpl implements IAlgoRouteService {

    private final IAiConfigService aiConfigService;
    private final IAiParamService aiParamService;
    private final IAiAuthService aiAuthService;
    private final IAiOutputConfigService aiOutputConfigService;

    /**
     * 按算法名称解析出可调用的算法版本
     * <p>
     * 只取启用中的版本；名称为空时回落到全局最近启用的算法。
     * 返回的 config 里 appKey 已解密，调用方不得把它写进日志或返回前端。
     *
     * @param algoName 算法名称，可为空
     * @return 路由信息
     * @throws ServiceException 名称为空且没有启用算法，或该名称下没有启用版本时抛出
     */
    @Override
    public AlgoRouteVo resolve(String algoName) {
        AiConfig config = aiConfigService.getEnabledByName(algoName);
        if (config == null) {
            if (algoName == null) {
                // 名称为空却没有启用算法：这是「没配」而不是「配错」，把话说清楚让人去开
                throw ServiceException.of("未配置启用的算法，请先在「算法目录管理」中启用一个算法版本");
            }
            throw ServiceException.of("算法「" + algoName + "」没有启用中的版本，请先启用后再使用");
        }
        AlgoRouteVo vo = new AlgoRouteVo();
        vo.setId(config.getId());
        vo.setAlgoName(config.getConfigName());
        vo.setAlgoVersion(config.getVersion());
        vo.setPlatform(config.getPlatform());
        vo.setApiUrl(config.getApiUrl());
        vo.setTimeout(config.getTimeout());
        vo.setRetryTimes(config.getRetryTimes());
        vo.setCallMode(config.getCallMode());
        vo.setConfig(config);
        // 参数/鉴权/出参三个键始终写出（空列表、空对象也写），
        // 执行端按固定结构读快照，缺键会被当成老版本配置。
        List<AiParamVo> params = MapstructUtils.convert(
            aiParamService.listByConfigId(config.getId()), AiParamVo.class);
        vo.setParams(params == null ? new ArrayList<>() : params);
        // 鉴权缺失时也给空对象：执行端按固定键读快照，null 会被序列化成缺键
        AiAuthVo auth = aiAuthService.getAuth(config.getId());
        vo.setAuth(auth == null ? new AiAuthVo() : auth);
        List<AiOutputVo> outputs = MapstructUtils.convert(
            aiOutputConfigService.listEntities(config.getId()), AiOutputVo.class);
        vo.setOutputs(outputs == null ? new ArrayList<>() : outputs);
        return vo;
    }
}
