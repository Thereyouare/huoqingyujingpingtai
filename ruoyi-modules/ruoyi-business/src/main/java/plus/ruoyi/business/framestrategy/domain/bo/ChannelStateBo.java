package plus.ruoyi.business.framestrategy.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.business.framestrategy.domain.FrameChannelState;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

import java.util.List;

/**
 * 设备运行态 BO（查询 / 停用 / 恢复共用）
 * <p>
 * 停用与恢复都要求填原因：观测页上「为什么停了」必须能答上来。
 * reason 由 Service 校验长度（≥5 字），不用 @NotBlank——查询场景不带它。
 * 原因写入：停用写 pauseReason，恢复写 lastResult。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = FrameChannelState.class)
public class ChannelStateBo extends BaseEntity {

    /** 设备ID（停用/恢复必填，Service 校验） */
    private Long deviceId;

    /** 设备编码（查询用，模糊） */
    private String deviceCode;

    /** 设备名称（查询用，模糊） */
    private String deviceName;

    /** 分组名称（查询用，模糊） */
    private String groupName;

    /** 运行状态：1正常 2手动停用 3异常暂停 */
    @Pattern(regexp = "^[123]$", message = "运行状态只能是 1正常 / 2手动停用 / 3异常暂停")
    private String runStatus;

    /** 操作原因（停用必填，至少 5 个字） */
    @Size(max = 500, message = "原因不能超过 500 个字符")
    private String reason;

    /** 批量操作时的设备ID集合 */
    private List<Long> deviceIds;
}
