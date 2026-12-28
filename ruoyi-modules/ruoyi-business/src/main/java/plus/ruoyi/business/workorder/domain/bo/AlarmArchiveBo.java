package plus.ruoyi.business.workorder.domain.bo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

import java.util.Date;

/**
 * 告警归档查询对象
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AlarmArchiveBo extends BaseEntity {

    /** 告警ID */
    private Long id;

    /** 告警编号 */
    private String ticketNo;

    /** 设备名称 */
    private String channelName;

    /** 设备分组ID */
    private Long groupId;

    /** 告警等级(1一般 2重要 3紧急) */
    private String level;

    /** 归档类型(1已闭环 2误报) */
    private String archiveType;

    /** 识别算法 */
    private String algo;

    /** 告警发生时间范围-开始 */
    private Date beginTime;

    /** 告警发生时间范围-结束 */
    private Date endTime;
}
