package plus.ruoyi.business.mq.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 消息详情视图对象（详情弹窗：左报文、右处置留痕）。
 * <p>
 * 完整报文单独放在 payload 字段，和列表用的 MqMessageVo 分开，
 * 这样「列表不查大字段」的约束在结构上就成立，而不是靠人记住别写错 SQL。
 *
 */
@Data
public class MqMessageDetailVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 消息主体（不含 payload） */
    private MqMessageVo message;

    /** 处置留痕（按时间倒序） */
    private List<MqActionLogVo> actions = new ArrayList<>();

    /** 完整报文 */
    private String payload;
}
