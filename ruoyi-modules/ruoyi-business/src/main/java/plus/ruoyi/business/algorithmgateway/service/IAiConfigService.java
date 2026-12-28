package plus.ruoyi.business.algorithmgateway.service;

import plus.ruoyi.business.algorithmgateway.domain.AiConfig;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiConfigBo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiAuthVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiConfigVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiOutputVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiParamVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AlgoOptionVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.Collection;
import java.util.List;

/**
 * 算法目录（AI接口配置）服务接口
 * <p>
 * b_ai_config 记录的是算法目录：一条记录 = 一个算法版本，带着调用地址、鉴权参数、
 * 超时与重试、输入输出约定。识别链路到这里取用，主键 id 成为
 * 抽帧策略、告警规则、算法结果共用的业务外键。
 * <p>
 * 三条约束：名称 + 版本唯一；同一名称下同一时刻只允许一个版本启用（保证算法ID到告警规则是单值指向）；
 * 被抽帧策略、算法结果、告警规则引用时不能停用或删除。
 * <p>
 * 所有对外的查询方法都会把 appKey 换成掩码；只有 {@link #getEnabled()} 与
 * {@link #getEnabledByName(String)} 返回解密后的明文，供内部发起调用使用。
 */
public interface IAiConfigService {

    /**
     * 根据ID查询（appKey 脱敏为掩码，附带引用次数与结果条数）
     *
     * @param id 主键
     * @return 算法详情
     */
    AiConfigVo get(Long id);

    /**
     * 查询列表（appKey 脱敏）
     *
     * @param bo 查询参数
     * @return 算法列表
     */
    List<AiConfigVo> list(AiConfigBo bo);

    /**
     * 分页查询（appKey 脱敏，附带引用次数与结果条数）
     *
     * @param bo        查询参数
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    PageResult<AiConfigVo> page(AiConfigBo bo, PageQuery pageQuery);

    /**
     * 新增算法（校验名称+版本唯一；启用时同名称其它版本自动停用）
     *
     * @param bo 算法数据
     * @return 新增ID
     */
    Long add(AiConfigBo bo);

    /**
     * 修改算法（appKey 为空或掩码时保留原密文）
     *
     * @param bo 算法数据
     * @return 影响行数
     */
    int update(AiConfigBo bo);

    /**
     * 批量删除（被抽帧策略引用、存在算法结果、被告警规则引用时拒绝）
     *
     * @param ids 主键集合
     * @return 影响行数
     */
    int batchDelete(Collection<Long> ids);

    /**
     * 启用算法（同名称其它版本自动停用）
     *
     * @param id 主键
     * @return 影响行数
     */
    int enable(Long id);

    /**
     * 停用算法（被抽帧策略引用时拒绝）
     *
     * @param id 主键
     * @return 影响行数
     */
    int disable(Long id);

    /**
     * 获取当前启用的配置实体（appKey 已解密，仅供内部调用）
     * <p>
     * 调用方没有指定算法名称时回落到这里，取最近更新的一条启用版本。
     *
     * @return 启用配置，无启用配置返回 null
     */
    AiConfig getEnabled();

    /**
     * 按算法名称取启用中的版本（appKey 已解密，仅供内部调用）
     *
     * @param algoName 算法名称
     * @return 启用配置，无启用版本返回 null
     */
    AiConfig getEnabledByName(String algoName);

    /**
     * 按主键取启用中的版本（appKey 已解密，仅供内部调用）
     *
     * @param id 算法主键
     * @return 启用配置，不存在或未启用返回 null
     */
    AiConfig getEnabledById(Long id);

    /**
     * 取算法目录用于生成任务的标识快照
     * <p>
     * 抽帧任务要同时写下算法名称、算法目录ID与算法资产 ID：执行端按 b_frame_task.algo_ids 的位置去
     * b_algorithm_asset 取接口地址，所以这里的顺序就是 algo_json 的顺序，且不能遗漏、
     * 不能重复。查不到对应资产的算法仍然出现在结果里（资产 ID 为 null），
     * 让执行端按「该位置无资产」处理，而不是把后面的算法错位。
     *
     * @param algoIds 策略里的算法ID串（逗号分隔，对应 b_ai_config.id）
     * @return 与 algoIds 中有效项一一对应、顺序一致的快照；无有效算法返回空集合
     */
    List<AlgoSnapshot> resolveAlgoSnapshots(String algoIds);

    /**
     * 算法目录快照（供生成任务时写 b_frame_task.algo_names / algo_ids）
     *
     * @param name     算法名称（b_ai_config.config_name，展示用）
     * @param platform 所属平台（fire_ai_platform 字典）
     * @param configId 算法目录主键（b_ai_config.id，写进任务 algo_config_ids 供回写按ID匹配规则）
     */
    record AlgoSnapshot(String name, String platform, Long configId,
                        List<AiParamVo> params, AiAuthVo auth, List<AiOutputVo> outputs) {
    }

    /**
     * 测试指定算法连通性
     *
     * @param id 主键
     * @return 测试结果描述
     */
    String testConnection(Long id);

    /**
     * 查询选项列表（含停用项，供告警规则等按 status 自行过滤）
     *
     * @return 算法选项
     */
    List<AiConfigVo> listForOption();

    /**
     * 查询可用算法下拉（只含启用中的算法）
     * <p>
     * value 是算法ID（b_ai_config.id）：抽帧策略与告警规则都按 ID 关联算法。
     *
     * @return 算法下拉选项
     */
    List<AlgoOptionVo> listAlgoOptions();

    /**
     * 统计算法被通道抽帧策略引用的次数
     * <p>
     * 只统计触发调用的引用方（b_frame_strategy.algo_ids）；
     * 算法结果被告警规则引用另算「关联规则数」，两者不合并——一个用来看运行负载，一个用来看告警配置。
     *
     * @param id 主键
     * @return 引用次数
     */
    Long countReferences(Long id);

    /**
     * 校验「算法名称 + 版本」唯一
     *
     * @param configName 算法名称
     * @param version    版本
     * @param excludeId  排除主键（编辑时排除自身，新增传 null）
     */
    void checkNameVersionUnique(String configName, String version, Long excludeId);
}
