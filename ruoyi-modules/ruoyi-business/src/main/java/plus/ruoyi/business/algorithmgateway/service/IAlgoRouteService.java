package plus.ruoyi.business.algorithmgateway.service;

import plus.ruoyi.business.algorithmgateway.domain.vo.AlgoRouteVo;

/**
 * 算法路由服务接口
 * <p>
 * 只做一件事：按「算法名称」解析出此刻应该调用哪个算法版本。
 * 之所以提供这一层而不再各处直接取配置，是为了让识别链路与配置存储解耦：
 * 算法目录的表结构或缓存策略变化时，只需改这里。
 */
public interface IAlgoRouteService {

    /**
     * 按算法名称解析出可调用的算法版本
     * <p>
     * 名称为空时回落到当前最近启用的算法；
     * 名称非空但该算法没有启用版本时抛业务异常，不静默切换到别的算法
     * ——换算法会让「算法名称 + 识别结果」的告警规则匹配失效，宁可失败也不误报。
     *
     * @param algoName 算法名称，可为空
     * @return 算法路由结果（含解密后的配置实体，仅供内部使用）
     */
    AlgoRouteVo resolve(String algoName);
}
