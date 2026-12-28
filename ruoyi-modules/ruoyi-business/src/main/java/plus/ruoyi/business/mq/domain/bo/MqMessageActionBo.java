package plus.ruoyi.business.mq.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 消息单条处置请求对象（重投 / 取消共用）。
 * <p>
 * 处置原因必须由操作人填写 10~512 字：这两类操作会改变消息状态且不可回滚，
 * 没有原因就无法在事后审计里判断是误操作还是业务需要。
 *
 */
@Data
public class MqMessageActionBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 消息ID */
    @NotNull(message = "消息ID不能为空")
    private Long msgId;

    /** 处置原因（10~512 字） */
    @NotBlank(message = "处置原因不能为空")
    @Size(min = 10, max = 512, message = "处置原因长度必须在10~512字之间")
    private String reason;
}
