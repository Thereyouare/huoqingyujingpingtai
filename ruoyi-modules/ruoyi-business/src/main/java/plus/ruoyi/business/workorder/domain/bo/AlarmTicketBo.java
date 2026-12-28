package plus.ruoyi.business.workorder.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMappers;
import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;
import plus.ruoyi.business.workorder.domain.AlarmTicket;
import plus.ruoyi.business.workorder.domain.vo.AlarmTicketVo;

/**
 * 告警工单业务对象 b_alarm_ticket（主要用于列表/归档查询条件）
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMappers({
    @AutoMapper(target = AlarmTicket.class, reverseConvertGenerate = false),
    @AutoMapper(target = AlarmTicketVo.class)
})
public class AlarmTicketBo extends BaseEntity {

    /**
     * 主键id
     */
    private Long id;

    /**
     * 工单编号（精确查询）
     */
    private String ticketNo;

    /**
     * 通道名称（模糊查询）
     */
    private String channelName;

    /**
     * 所属区域
     */
    private String regionName;

    /**
     * 识别结果编码（如 fire / smoke），对应 b_alarm_ticket.alarm_type
     */
    private String alarmType;

    /**
     * 识别算法名称
     */
    private String algo;

    /**
     * 设备分组ID
     */
    private Long groupId;

    /**
     * 告警等级：1-一般 2-重要 3-紧急
     */
    private String level;

    /**
     * 状态：0-待复核 2-误报 3-已派单 4-已闭环
     */
    private String status;

    /**
     * 处置责任人ID（M06 我的待办/已办过滤，服务端强制为当前用户）
     */
    private Long assigneeUserId;

    /**
     * 复核范围：mine=我的待复核（路由给我未超时 或 我认领的）；pool=公共池（超时未复核待认领）；空=不过滤
     */
    private String reviewScope;

    /**
     * 误报原因
     */
    private String falseReason;

    /**
     * 告警时间起（含），用于统计与归档按时间筛选
     */
    private String beginTime;

    /**
     * 告警时间止（含）
     */
    private String endTime;
}
