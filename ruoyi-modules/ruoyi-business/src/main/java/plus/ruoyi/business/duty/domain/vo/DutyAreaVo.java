package plus.ruoyi.business.duty.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import plus.ruoyi.business.duty.domain.DutyArea;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 值班区域视图对象 b_duty_area
 *
 * @author panchuang
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = DutyArea.class)
public class DutyAreaVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @ExcelProperty("主键id")
    private Long id;

    /** 区域名称 */
    @ExcelProperty("区域名称")
    private String areaName;

    /** 区域状态(0禁用 1启用) */
    @ExcelProperty("区域状态")
    private Integer areaStatus;

    /** 绑定分组数量 */
    @ExcelProperty("绑定分组数")
    private Integer groupCount;

    /** 绑定设备数量 */
    @ExcelProperty("绑定设备数")
    private Integer deviceCount;

    /** 绑定摄像头数量（IPC/Smart/天翼看家，不含NVR） */
    @ExcelProperty("摄像头数")
    private Integer cameraCount;

    /** 绑定的设备分组id集合（详情用） */
    private List<Long> groupIds;

    /** 绑定的设备分组名称（列表展示用） */
    private List<String> groupNames;

    /** 创建时间 */
    @ExcelProperty("创建时间")
    private Date createTime;

    /** 更新时间 */
    @ExcelProperty("更新时间")
    private Date updateTime;

    /** 备注 */
    @ExcelProperty("备注")
    private String remark;
}
