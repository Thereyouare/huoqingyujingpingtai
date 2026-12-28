package plus.ruoyi.business.framestrategy.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 抽帧失败原因统计 VO（观测页失败原因条形图一行）
 * <p>
 * reason 是 error_message 截断后的文本：失败原因千奇百怪，先截 20 字再做分组统计，
 * 否则每条错误信息都带帧号/时间，统计出来全是「唯一原因」。
 *
 */
@Data
public class FrameFailReasonStatVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 失败原因摘要 */
    private String reason;

    /**
     * 调用类型编码
     * <p>
     * 取值来自 {@code b_frame_call_log.call_type}：VIDEO_CLOUD（视频云取地址）/ STREAM（拉流）/
     * GRAB（抽帧）/ FILE（落盘）/ AI（算法）。为空表示这一行是从任务表聚合出来的老口径。
     */
    private String callType;

    /** 调用类型中文名，前端直接展示不必再翻译 */
    private String callTypeName;

    /** 出现次数 */
    private Integer count;

    /** 占比（%），分母为窗口内失败任务总数 */
    private Double ratio;
}
