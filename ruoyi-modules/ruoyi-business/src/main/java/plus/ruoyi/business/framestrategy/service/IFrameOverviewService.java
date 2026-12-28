package plus.ruoyi.business.framestrategy.service;

import plus.ruoyi.business.framestrategy.domain.bo.FrameStrategyBo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameOverviewSummaryVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameOverviewVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.List;

/**
 * 抽帧策略总览服务
 * <p>
 * 总览回答的是「哪台设备在用哪条策略、有没有被暂停」，
 * 它是排障的第一屏，所以数据全部按设备粒度拼装，不写复杂 join。
 *
 */
public interface IFrameOverviewService {

    /**
     * 分页查询设备生效策略
     * <p>
     * 一行一台设备，回答「它现在到底在用哪条策略、按什么间隔跑、有没有被暂停」。
     * 没被任何策略覆盖的设备也会出现在列表里（回落全局默认），不会因为查不到策略而消失。
     *
     * @param bo        查询条件（设备编码/设备名称/分组/策略）
     * @param pageQuery 分页
     * @return 分页结果
     */
    PageResult<FrameOverviewVo> pageOverview(FrameStrategyBo bo, PageQuery pageQuery);

    /**
     * 顶部统计卡数据
     * <p>
     * 设备总数、已配置策略数、回落全局默认数、异常暂停数，都从与列表相同的拼装结果里数出来，
     * 保证卡片数字与列表行数对得上。
     *
     * @return 统计
     */
    FrameOverviewSummaryVo getSummary();

    /**
     * 导出总览
     * <p>
     * 导出的是过滤后的全量，不受分页影响。
     *
     * @param bo 查询条件
     * @return 列表
     */
    List<FrameOverviewVo> exportOverview(FrameStrategyBo bo);
}
