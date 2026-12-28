package plus.ruoyi.business.fire.frame.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 视频抽帧记录对象 b_frame_grab_record
 * <p>
 * 这张表包含「任务维度」与「阶段耗时」两类列：
 * 任务维度让一条记录能反查是哪一轮哪台设备的哪次任务产生的；
 * 阶段耗时让「耗时到底花在取流还是编码」这个问题有答案。
 * 新数据只写 {@code image_url}（对象存储 key），{@code image_base64} 保留列但停止写入。
 *
 * @author fire
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_frame_grab_record")
public class FrameGrabRecord extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 设备主键(b_device_info.id)，复用查询要靠它关联分组 */
    private Long deviceId;

    /** 设备编号 */
    private String deviceCode;

    /** 视频流地址 */
    private String streamUrl;

    /** 设备流类型：flv/rtmp/rtsp（记录当次实际用的流，便于排障） */
    private String streamType;

    /** 抽帧任务号 */
    private String taskNo;

    /** 抽帧序号 */
    private Integer frameNo;

    /** 本次调用的算法名称 */
    private String algoName;

    /** 算法版本 */
    private String algoVersion;

    /** 图片BASE64编码（保留列，新数据不再写入） */
    private String imageBase64;

    /** 图片对象存储 key（新数据写这里） */
    private String imageUrl;

    /** 图片宽度(像素) */
    private Integer imageWidth;

    /** 图片高度(像素) */
    private Integer imageHeight;

    /** 抽帧时间 */
    private LocalDateTime grabTime;

    /** 抽帧是否成功(1成功 0失败) */
    private Integer success;

    /** 失败原因 */
    private String errorMessage;

    /** 是否复用图：1复用 0本次取流 */
    private Integer reuseHit;

    /** 复用的源记录ID */
    private Long reuseOfRecordId;

    /** 取流阶段耗时(毫秒) */
    private Integer stageGrabMs;

    /** 解码阶段耗时(毫秒) */
    private Integer stageDecodeMs;

    /** 编码阶段耗时(毫秒) */
    private Integer stageEncodeMs;

    /** 推送阶段耗时(毫秒) */
    private Integer stagePushMs;

    /** AI识别是否有告警(1有 0无) */
    private Integer aiHasAlarm;

    /** AI告警类型(fire/smoke/light) */
    private String aiAlarmType;

    /** AI识别置信度(0-1) */
    private Double aiConfidence;

    /** AI识别是否成功(1成功 0失败) */
    private Integer aiSuccess;

    /** AI识别错误信息 */
    private String aiErrorMsg;

    /** AI识别时间 */
    private LocalDateTime aiRecognizeTime;
}
