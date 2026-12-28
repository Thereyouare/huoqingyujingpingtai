package plus.ruoyi.business.nodemanage.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 节点过载保护策略（表 b_node_guard_policy）
 * <p>
 * 一条策略就是一组「资源水位阈值」：CPU 与内存各有告警、熔断、恢复三个水位，
 * 外加一个连续命中次数——连续命中够次数才真的熔断，避免单次抖动就停掉节点。
 * <p>
 * 生效顺序：节点登记时选定的策略 &gt; 库里 id=1 的默认策略 &gt; 都不存在则不判定。
 * 策略本身不带生效范围，节点用哪条策略由节点登记页决定。
 * 恢复阈值必须分 CPU 与内存两项：两者回落速度不同，合成一个总阈值会让「CPU 已降、内存仍高」的节点被误判为已恢复。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_node_guard_policy")
public class NodeGuardPolicy extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 策略名称 */
    private String policyName;

    /** 生效范围：1节点分组 2单节点。策略改为按节点关联后不再有生效范围语义，该列只为兼容存量数据保留，代码不做读写 */
    private String scopeType;

    /** 生效分组ID（单个）。分组维度的生效范围方案已被节点关联方案取代，代码不读写 */
    private Long groupId;

    /** 生效节点ID（单个）。节点维度的生效范围方案已被节点关联方案取代，代码不读写 */
    private Long nodeId;

    /** 生效分组ID集合（逗号分隔）。分组维度多选方案已被节点关联方案取代，代码不读写 */
    private String groupIds;

    /** 生效节点ID集合（逗号分隔）。节点维度多选方案已被节点关联方案取代，代码不读写 */
    private String nodeIds;

    /** CPU 告警阈值(%)，只提醒不暂停 */
    private Integer cpuWarn;

    /** CPU 熔断阈值(%) */
    private Integer cpuFuse;

    /** 内存告警阈值(%) */
    private Integer memWarn;

    /** 内存熔断阈值(%) */
    private Integer memFuse;

    /** CPU 恢复阈值(%)，CPU 低于它才考虑解除熔断 */
    private Integer cpuRecover;

    /** 内存恢复阈值(%)，内存低于它才考虑解除熔断 */
    private Integer memRecover;

    /** 持续判定次数 1~20，连续命中才熔断 */
    private Integer continuousCount;

    /** 启用状态：1启用 0停用 */
    private String status;

    /** 备注 */
    private String remark;

    /** 是否删除 */
    @TableLogic
    private String isDeleted;
}
