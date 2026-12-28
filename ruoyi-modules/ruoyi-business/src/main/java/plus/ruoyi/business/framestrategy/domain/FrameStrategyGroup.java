package plus.ruoyi.business.framestrategy.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 策略与设备分组的关联对象 b_frame_strategy_group
 * <p>
 * 唯一键 {@code uk_group (group_id, is_deleted)} 保证一个分组只归一条策略：
 * 两条策略覆盖同一分组时，执行时到底用哪条参数是随机的，日志无法解释。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_frame_strategy_group")
public class FrameStrategyGroup extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @TableId(value = "id")
    private Long id;

    /** 策略ID */
    private Long strategyId;

    /** 设备分组ID */
    private Long groupId;

    /** 设备分组名称冗余（列表与冲突文案直接用它，不必再查分组表） */
    private String groupName;

    /** 是否删除(0正常 1已删除) */
    @TableLogic
    private String isDeleted;
}
