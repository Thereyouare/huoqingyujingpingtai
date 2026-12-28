package plus.ruoyi.business.duty.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalTime;
import java.util.List;

/**
 * 当前在岗值班视图对象
 *
 * @author panchuang
 */
@Data
public class CurrentDutyVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 值班区域id */
    private Long areaId;

    /** 值班区域名称 */
    private String areaName;

    /** 班次id */
    private Long shiftId;

    /** 班次名称 */
    private String shiftName;

    /** 班次开始时间 */
    private LocalTime startTime;

    /** 班次结束时间 */
    private LocalTime endTime;

    /** 是否跨天(0否 1是) */
    private Integer crossDay;

    /** 主值班人员id */
    private Long primaryUserId;

    /** 主值班人员姓名 */
    private String primaryUserName;

    /** 备值班人员id */
    private Long backupUserId;

    /** 备值班人员姓名 */
    private String backupUserName;

    /** 在岗人员姓名列表(主+备去重，供公共池认领判断使用) */
    private List<String> dutyUserNames;
}
