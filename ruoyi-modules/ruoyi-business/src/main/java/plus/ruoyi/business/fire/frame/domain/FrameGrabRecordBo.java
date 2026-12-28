package plus.ruoyi.business.fire.frame.domain;

import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

import java.util.Date;

/**
 * 视频抽帧记录业务对象 b_frame_grab_record
 *
 * @author fire
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = FrameGrabRecord.class, reverseConvertGenerate = false),
    @AutoMapper(target = FrameGrabRecordVo.class)
})
public class FrameGrabRecordBo extends BaseEntity {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 设备编号
     */
    private String deviceCode;

    /**
     * 视频流地址
     */
    private String streamUrl;

    /**
     * 抽帧是否成功(1成功 0失败)
     */
    private Integer success;

    /**
     * AI识别是否有告警(1有 0无)
     */
    private Integer aiHasAlarm;

    /**
     * AI告警类型(fire/smoke/light)
     */
    private String aiAlarmType;

    /**
     * AI识别是否成功(1成功 0失败)
     */
    private Integer aiSuccess;

    /**
     * 抽帧时间-开始(含)
     */
    private Date beginGrabTime;

    /**
     * 抽帧时间-结束(含)
     */
    private Date endGrabTime;
}
