package plus.ruoyi.business.framestrategy.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 接口调用失败分类统计 VO（观测页失败原因 Top10 一行）
 * <p>
 * 与 {@link FrameFailReasonStatVo} 的区别：那个按「一句话原因」聚合（给人看现象），
 * 这个按「哪一类接口失败」聚合（给运维看该查什么——是视频云地址问题还是算法侧问题）。
 *
 */
@Data
public class FrameCallTypeStatVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 调用类型编码（VIDEO_CLOUD / STREAM / GRAB / FILE / AI） */
    private String callType;

    /** 失败次数 */
    private Integer failCount;

    /** 该类型最近一条错误信息摘要，便于直接定位 */
    private String lastError;
}
