package plus.ruoyi.business.nodemanage.service;

import plus.ruoyi.business.nodemanage.domain.FrameNode;
import plus.ruoyi.business.nodemanage.domain.NodeGuardPolicy;
import plus.ruoyi.business.nodemanage.domain.bo.NodeGuardPolicyBo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeGuardPolicyVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.Collection;
import java.util.List;

/**
 * 节点过载保护服务
 * <p>
 * 职责是「自保」：指标超阈值先告警、连续超熔断阈值才熔断，熔断期间不领取新任务
 * （任务留在队列，不标失败）。「找人」的负载派单已按用户要求删除。
 *
 */
public interface INodeGuardService {

    PageResult<NodeGuardPolicyVo> page(NodeGuardPolicyBo bo, PageQuery pageQuery);

    NodeGuardPolicyVo get(Long id);

    Long add(NodeGuardPolicyBo bo);

    int update(NodeGuardPolicyBo bo);

    int batchDelete(Collection<Long> ids);

    /**
     * 启用/停用策略
     *
     * @param id     策略ID
     * @param status 1启用 0停用
     * @return 影响条数
     */
    int changeStatus(Long id, String status);

    /**
     * 节点登记页可选的策略清单（只给启用中的，带「关联节点数」）
     *
     * @return 可选策略
     */
    List<NodeGuardPolicyVo> listOptions();

    /**
     * 校验策略能否被节点关联：必须存在且处于启用状态
     *
     * @param policyId 策略ID
     * @return 策略名称
     */
    String checkAssignable(Long policyId);

    /**
     * 统计当前绑定该策略的节点数（未删除的节点）
     * <p>
     * 停用 / 删除策略前用它判断是否还有节点在用：被占用的策略不允许停用或删除，
     * 否则这些节点会悄悄失去过载保护。
     *
     * @param policyId 策略ID
     * @return 绑定节点数；policyId 为空时返回 0
     */
    long countBoundNodes(Long policyId);

    /**
     * 列出当前绑定该策略的节点名称，用于提示「先在这些节点上改绑」
     *
     * @param policyId 策略ID
     * @param limit    最多返回的节点名数量（不超过 0 时按 1 处理）
     * @return 节点名称列表；没有绑定节点或 policyId 为空时返回空列表
     */
    List<String> listBoundNodeNames(Long policyId, int limit);

    /**
     * 取策略名称，仅供页面回显（策略已删除时返回「已删除策略」）
     *
     * @param policyId 策略ID
     * @return 策略名称，policyId 为空时返回 null
     */
    String policyNameOf(Long policyId);

    /**
     * 取某节点当前生效的过载保护策略
     * <p>
     * 过载保护策略不带「生效范围」，由节点登记时选择；只有绑定了策略、且策略仍存在并启用中的节点
     * 才参与过载判定。节点未绑定、绑定策略已停用或已删除时返回 null，
     * 调用方按「本轮跳过判定」处理，不再有任何内置默认阈值兜底。
     *
     * @param nodeId 节点ID
     * @return 生效策略；没有可用的返回 null（调用方按「不判定」处理）
     */
    NodeGuardPolicy resolve(Long nodeId);

    /**
     * 取某节点用于**展示**的策略
     * <p>
     * 与 {@link #resolve(Long)} 的区别：关联策略被停用也照样回显。
     * 判定链路不能用停用策略的阈值压节点，但节点详情页必须让用户看出「它绑的是哪条策略、
     * 阈值是多少」，否则页面只会显示一排「—」。绑定策略已被删除时返回 null。
     *
     * @param nodeId 节点ID
     * @return 展示用策略，没有返回 null
     */
    NodeGuardPolicy resolveDisplay(Long nodeId);

    /**
     * 某节点当前是否处于熔断：执行端领取任务前由控制面判定
     *
     * @param nodeId 节点ID
     * @return true=熔断中，不要领取任务
     */
    boolean isFusable(Long nodeId);

    /**
     * 判定所有启用节点的告警 / 熔断 / 恢复
     * <p>
     * 熔断判定由执行端自判（阈值由控制面 H1 下发），控制面不再判定；
     * 本方法只保留「按策略把状态写回」的兜底能力，正常链路不再调用。
     *
     * @return 状态变更的节点数
     */
    int judge();

    /**
     * 把某节点的过载阈值下发给执行端（H1）
     *
     * @param nodeId 节点ID
     * @return true=下发成功
     */
    boolean pushPolicy(Long nodeId);

    /**
     * 把启用节点里「策略或地址有变化」的阈值批量下发（nodeOfflineJob 每轮顺带调用）
     *
     * @return 下发成功数
     */
    int pushChangedPolicies();

    /**
     * 当前生效的并发上限（恢复中按一半）
     *
     * @param node 节点
     * @return 生效并发
     */
    Integer effectiveConcurrency(FrameNode node);
}
