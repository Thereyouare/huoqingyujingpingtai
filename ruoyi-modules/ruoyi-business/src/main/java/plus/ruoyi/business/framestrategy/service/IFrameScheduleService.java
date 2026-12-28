package plus.ruoyi.business.framestrategy.service;

import plus.ruoyi.business.framestrategy.domain.bo.FrameScheduleParamBo;
import plus.ruoyi.business.framestrategy.domain.bo.FrameTaskQuery;
import plus.ruoyi.business.framestrategy.domain.vo.FrameManualGrabVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameScheduleParamVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameScheduleRoundVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiCallLogVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameStrategyDrillDownVo;
import plus.ruoyi.business.framestrategy.domain.vo.FrameTaskVo;
import plus.ruoyi.business.fire.frame.domain.FrameGrabRecordVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.List;

/**
 * 抽帧调度服务（定时任务调度页）
 * <p>
 * 一轮调度要回答三件事：这一轮该给谁发任务、发出去没有、发不出去为什么。
 * 所以每轮都会留一条轮次记录（含跳过原因汇总），页面据此看趋势与明细。
 *
 */
public interface IFrameScheduleService {

    /**
     * 查询调度参数（含上一轮与下一轮时间）
     * <p>
     * 只读、无副作用。「下一轮时间」是上一轮开始时间加固定触发周期推算，仅用于判断调度是否存活，不作为业务依据。
     *
     * @return 调度参数（从未调度过时不含上一轮信息）
     */
    FrameScheduleParamVo getScheduleParam();

    /**
     * 保存调度参数
     * <p>
     * 副作用：写参数表，下一轮即生效，不中断正在进行的一轮；触发周期固定在调度器上，不从此处改。
     *
     * @param bo 参数
     * @return 是否成功
     */
    boolean updateScheduleParam(FrameScheduleParamBo bo);

    /**
     * 执行一轮调度
     *
     * @param manual 是否手动触发（手动触发在任何时候都允许，方便现场验证配置）
     * @return 本轮汇总，被分布式锁挡下时返回 null
     */
    FrameScheduleRoundVo runRound(boolean manual);

    /**
     * 按策略手动抽帧（抽帧策略配置页「抽帧」按钮）
     * <p>
     * 只对「生效中」策略开放；覆盖设备按当前绑定实时展开（分组策略取绑定分组设备、
     * 全局默认策略取未被分组策略覆盖的设备），每台设备生成一条与自动调度同构的快照任务并投递。
     * 与自动调度的三处拍板差异：绕过调度总开关；不写轮次汇总（调度页轮次列表不出现本次记录，
     * 结果以返回值体现）；不获取调度互斥锁（与定时轮并发执行，任务号当日唯一索引兜底，
     * 同号冲突时整体报业务错误提示稍后重试，定时轮不受影响）。
     * <p>
     * 前置条件：策略存在且生效中。
     * 后置条件：每台覆盖设备（人工停用除外）落库一条任务；运行中通道投递，非运行中标失败。
     * 异常语义：策略不存在/非生效/无覆盖设备（空态返回不报错）/任务号冲突（业务错误）。
     * 副作用：写任务、投递消息；不写轮次、不改策略与总开关。
     * 能力边界：只决定「立即抽一次、抽什么参数」并投递；不取流、不调 AI。
     *
     * @param strategyId 策略ID（必填）
     * @return 本次生成/投递/失败计数与失败原因摘要
     */
    FrameManualGrabVo manualGrab(Long strategyId);

    /**
     * 分页查询调度轮次
     * <p>
     * 只读、无副作用；每轮一条汇总行，携带跳过原因与投递失败原因的计数串。
     *
     * @param pageQuery 分页
     * @return 分页结果（无数据返回空记录）
     */
    PageResult<FrameScheduleRoundVo> pageRound(PageQuery pageQuery);

    /**
     * 查询最近若干轮（趋势图）
     * <p>
     * 只读、无副作用；不传或传非法值按默认轮数兜底。
     *
     * @param count 轮数
     * @return 轮次列表（时间正序）
     */
    List<FrameScheduleRoundVo> listRecentRounds(Integer count);

    /**
     * 分页查询调度明细（任务）
     * <p>
     * 只读、无副作用；任务行是生成时刻的参数快照，改策略不影响已生成任务。
     *
     * @param query     查询条件
     * @param pageQuery 分页
     * @return 分页结果（无数据返回空记录）
     */
    PageResult<FrameTaskVo> pageTask(FrameTaskQuery query, PageQuery pageQuery);

    /**
     * 查询任务详情
     * <p>
     * 只读、无副作用。
     *
     * @param id 任务主键
     * @return 任务，不存在时返回 null
     */
    FrameTaskVo getTask(Long id);

    /**
     * 导出调度明细
     * <p>
     * 只读、无副作用；与分页查询共用查询条件，一次性取过滤后的全量。
     *
     * @param query 查询条件
     * @return 列表（无数据返回空列表）
     */
    List<FrameTaskVo> exportTask(FrameTaskQuery query);

    /**
     * 查询策略抽帧详情
     * <p>
     * 任务归属按生成时刻快照（strategyId）；名下任务支持按任务号、状态过滤，
     * taskQuery 中的 strategyId 不生效，防止请求串改归属。
     *
     * @param strategyId 策略主键
     * @param taskQuery  名下任务过滤条件（taskNo/status 等）
     * @param pageQuery  分页参数
     * @return 详情视图
     */
    FrameStrategyDrillDownVo getStrategyDrillDown(Long strategyId, FrameTaskQuery taskQuery, PageQuery pageQuery);

    /**
     * 查询任务帧内容
     *
     * @param id 任务主键
     * @return 帧记录列表
     */
    List<FrameGrabRecordVo> getTaskFrames(Long id);

    /**
     * 查询任务的 AI 调用记录（每帧 × 每算法一条）
     * <p>
     * 第二层帧详情展示用的数据源：算法名、调用时间、耗时、入参、出参齐全，
     * 图片按 grab_record_id 回溯帧记录并填到 imageBase64。
     *
     */
    List<AiCallLogVo> getTaskAiLogs(Long id);
}

