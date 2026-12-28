package plus.ruoyi.business.fire.frame.domain;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 视频抽帧记录视图对象 b_frame_grab_record
 *
 * @author fire
 */
@Data
@ExcelIgnoreUnannotated
@AutoMappers({
    @AutoMapper(target = FrameGrabRecord.class),
    @AutoMapper(target = FrameGrabRecordBo.class)
})
public class FrameGrabRecordVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @ExcelProperty(value = "主键ID")
    private Long id;

    /**
     * 设备编号
     */
    @ExcelProperty(value = "设备编号")
    private String deviceCode;

    /**
     * 视频流地址
     */
    @ExcelProperty(value = "视频流地址")
    private String streamUrl;

    /**
     * 图片BASE64编码
     */
    private String imageBase64;

    /**
     * 抽帧序号
     */
    @ExcelProperty(value = "抽帧序号")
    private Integer frameNo;

    /**
     * 抽帧时间
     */
    @ExcelProperty(value = "抽帧时间")
    private LocalDateTime grabTime;

    /**
     * 抽帧是否成功(1成功 0失败)
     */
    @ExcelProperty(value = "抽帧是否成功")
    private Integer success;

    /**
     * 是否复用图(1复用 0本次取流)：复用判定下沉采集端后，事实由采集端写帧记录（1217 D2）
     */
    @ExcelProperty(value = "是否复用图")
    private Integer reuseHit;

    /**
     * 复用的源记录ID(b_frame_grab_record.id)
     */
    @ExcelProperty(value = "复用源记录ID")
    private Long reuseOfRecordId;

    /**
     * 失败原因
     */
    @ExcelProperty(value = "失败原因")
    private String errorMessage;

    /**
     * AI识别是否有告警(1有 0无)
     */
    @ExcelProperty(value = "AI告警")
    private Integer aiHasAlarm;

    /**
     * AI告警类型(fire/smoke/light)
     */
    @ExcelProperty(value = "告警类型")
    private String aiAlarmType;

    /**
     * AI识别置信度(0-1)
     */
    @ExcelProperty(value = "置信度")
    private Double aiConfidence;

    /**
     * AI识别是否成功(1成功 0失败)
     */
    @ExcelProperty(value = "AI识别成功")
    private Integer aiSuccess;

    /**
     * AI识别错误信息
     */
    @ExcelProperty(value = "AI错误信息")
    private String aiErrorMsg;

    /**
     * AI识别时间
     */
    @ExcelProperty(value = "AI识别时间")
    private LocalDateTime aiRecognizeTime;
}
