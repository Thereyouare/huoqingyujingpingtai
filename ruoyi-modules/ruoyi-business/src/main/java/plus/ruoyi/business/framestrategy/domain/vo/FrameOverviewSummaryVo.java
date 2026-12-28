package plus.ruoyi.business.framestrategy.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 抽帧策略总览统计 VO
 * <p>
 * 总览页顶部的 4 张卡：设备总数、已配置策略、回落全局、异常暂停。
 * 「已配置」只算真正被分组策略覆盖的设备，回落全局的不算配置过——否则永远等于设备总数，看不出缺口。
 *
 */
@Data
public class FrameOverviewSummaryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 设备总数 */
    private Integer totalDevices;

    /** 已配置策略（命中分组策略）的设备数 */
    private Integer configuredCount;

    /** 未配置（回落全局默认策略）的设备数 */
    private Integer globalCount;

    /** 异常暂停的设备数 */
    private Integer pausedCount;
}
