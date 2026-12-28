package plus.ruoyi.business.duty.service;

import plus.ruoyi.business.duty.domain.bo.DutyScheduleBatchBo;
import plus.ruoyi.business.duty.domain.bo.DutyScheduleBo;
import plus.ruoyi.business.duty.domain.bo.DutyScheduleCopyBo;
import plus.ruoyi.business.duty.domain.vo.CurrentDutyVo;
import plus.ruoyi.business.duty.domain.vo.DutyScheduleVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/**
 * 值班排班服务接口
 *
 * @author panchuang
 */
public interface IDutyScheduleService {

    /**
     * 分页查询排班。
     *
     * @param bo        查询条件，字段均可为空
     * @param pageQuery 分页和排序参数
     * @return 排班分页数据，含区域/班次/人员名称
     */
    PageResult<DutyScheduleVo> page(DutyScheduleBo bo, PageQuery pageQuery);

    /**
     * 查询日期范围内的排班（日历视图用）。
     *
     * @param startDate 开始日期(含)
     * @param endDate   结束日期(含)
     * @param areaId    值班区域id，允许为null表示全部区域
     * @return 排班列表
     */
    List<DutyScheduleVo> listByDateRange(LocalDate startDate, LocalDate endDate, Long areaId);

    /**
     * 获取排班详细信息。
     *
     * @param id 排班主键
     * @return 排班详情，不存在时返回null
     */
    DutyScheduleVo get(Long id);

    /**
     * 新增排班，主备人员至少一人，进行跨区域时间冲突检测。
     *
     * @param bo 排班信息
     * @return 新增排班主键
     */
    Long add(DutyScheduleBo bo);

    /**
     * 修改排班，进行跨区域时间冲突检测。
     *
     * @param bo 排班信息，主键不能为空
     * @return 影响行数
     */
    int update(DutyScheduleBo bo);

    /**
     * 批量删除排班。
     *
     * @param ids 排班主键集合
     * @return 影响行数
     */
    int batchDelete(Collection<Long> ids);

    /**
     * 批量排班：日期范围内按星期过滤逐日生成/覆盖排班。
     *
     * @param bo 区域、班次、主备人员、日期范围、星期过滤
     * @return 实际生成的排班天数
     */
    int batchAdd(DutyScheduleBatchBo bo);

    /**
     * 复制排班：将源日期的排班复制到目标日期（覆盖式）。
     *
     * @param bo 源日期、目标日期、区域过滤
     * @return 复制的排班条数
     */
    int copySchedule(DutyScheduleCopyBo bo);

    /**
     * 当前在岗查询：根据当前时间匹配各区域班次（含跨天班次）。
     *
     * @param areaId 值班区域id，允许为null表示全部区域
     * @return 在岗值班信息列表
     */
    List<CurrentDutyVo> getCurrentDuty(Long areaId);
}
