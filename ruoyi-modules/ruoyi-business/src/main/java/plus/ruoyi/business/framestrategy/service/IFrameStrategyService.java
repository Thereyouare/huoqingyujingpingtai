package plus.ruoyi.business.framestrategy.service;

import plus.ruoyi.business.framestrategy.domain.bo.ChannelStateBo;
import plus.ruoyi.business.framestrategy.domain.bo.FrameStrategyBo;
import plus.ruoyi.business.framestrategy.domain.vo.AlgoReferenceVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameChannelStateVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameStrategyVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.List;

/**
 * 抽帧策略服务
 * <p>
 * 策略以「设备分组」为覆盖单位：一条策略可以覆盖多个分组，同一分组也允许被多条策略覆盖，调度按「命中多条取最早创建」执行。
 * 没被任何策略覆盖的设备回落全局默认策略，所以「策略」这一层永远能给出可执行参数。
 *
 */
public interface IFrameStrategyService {

    /**
     * 分页查询策略（不含全局默认策略，全局行在页面顶部单独展示）
     *
     * @param bo        查询参数
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    PageResult<FrameStrategyVo> pageStrategies(FrameStrategyBo bo, PageQuery pageQuery);

    /**
     * 查询策略详情（含分组、算法、规则的中文回显）
     *
     * @param id 策略ID
     * @return 策略详情
     */
    FrameStrategyVo getStrategy(Long id);

    /**
     * 新增策略
     * <p>
     * 保存时校验名称唯一、算法与告警规则存在；
     * 未指定状态时建为草稿，确认无误后再手动置为生效。
     *
     * @param bo 策略信息
     * @return 新策略ID
     */
    Long addStrategy(FrameStrategyBo bo);

    /**
     * 修改策略
     * <p>
     * 分组关联整体替换。修改只影响之后生成的任务——已投递任务用的是生成当时的参数快照。
     *
     * @param bo 策略信息
     * @return 影响行数
     */
    int updateStrategy(FrameStrategyBo bo);

    /**
     * 删除策略（仍覆盖分组时拒绝）
     * <p>
     * 策略一删，所覆盖分组的设备下一轮就会变成「无策略」而静默停抽，
     * 所以必须先解除分组再删，删除时报错会说明还压着几个分组、几台设备。
     *
     * @param id 策略ID
     * @return 影响行数
     */
    int deleteStrategy(Long id);

    /**
     * 变更策略状态
     * <p>
     * 停用必须有原因（不少于 5 个字），因为停用会让整条策略覆盖的设备回落到全局默认；恢复不需要原因。
     *
     * @param id     策略ID
     * @param status 目标状态（0草稿 1生效 2停用）
     * @param reason 停用原因
     * @return 影响行数
     */
    int changeStrategyStatus(Long id, Integer status, String reason);

    /**
     * 策略下拉选项（只返回启用中的策略：未生效的策略选了也不会执行）
     *
     * @return 策略列表
     */
    List<FrameStrategyVo> listStrategyOptions();

    /**
     * 查询引用了某个算法的策略（算法网关停用/删除前调用）
     *
     * @param algoId 算法ID
     * @return 引用情况
     */
    AlgoReferenceVo listAlgoReferences(Long algoId);

    /**
     * 分页查询通道运行态
     *
     * @param bo        查询参数
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    PageResult<FrameChannelStateVo> pageChannelStates(ChannelStateBo bo, PageQuery pageQuery);

    /**
     * 手动停用某台设备的抽帧
     * <p>
     * 副作用：把通道运行态置为「人工停用」，调度第一道闸门据此跳过该设备，已投递的任务不追回。
     *
     * @param deviceId 设备主键
     * @param reason   停用原因
     * @return 影响行数
     */
    int stopChannel(Long deviceId, String reason);

    /**
     * 恢复某台设备的抽帧（清空连续失败计数）
     * <p>
     * 副作用：解除「人工停用」，并清零连续失败，否则刚恢复会带着历史失败数立刻再次自动暂停。
     *
     * @param deviceId 设备主键
     * @return 影响行数
     * @throws plus.ruoyi.common.core.exception.ServiceException 该设备没有运行态行（从未抽过帧）
     */
    int resumeChannel(Long deviceId);

    /**
     * 批量停用
     * <p>
     * 副作用：逐台置「人工停用」并各记原因，个别设备不存在不影响整批。
     *
     * @param deviceIds 设备主键集合
     * @param reason    停用原因
     * @return 影响行数
     */
    int batchStopChannels(List<Long> deviceIds, String reason);

    /**
     * 批量恢复
     * <p>
     * 副作用：逐台恢复并清零连续失败；跳过从未抽过帧（无运行态行）的设备，不因个别设备中断整批。
     *
     * @param deviceIds 设备主键集合
     * @return 影响行数
     */
    int batchResumeChannels(List<Long> deviceIds);
}
