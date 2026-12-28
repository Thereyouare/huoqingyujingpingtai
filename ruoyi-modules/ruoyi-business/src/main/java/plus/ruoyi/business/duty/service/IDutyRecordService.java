package plus.ruoyi.business.duty.service;

import plus.ruoyi.business.duty.domain.bo.DutyHandoverBo;
import plus.ruoyi.business.duty.domain.bo.DutyRecordBo;
import plus.ruoyi.business.duty.domain.vo.DutyHandoverVo;
import plus.ruoyi.business.duty.domain.vo.DutyRecordVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.List;

/**
 * 值班记录服务接口
 * <p>
 * 值班记录由排班数据投影实时聚合生成（记录 = 排班 + 值班期间复核统计），
 * 不物理落表；交接班记录独立落表。
 *
 * @author panchuang
 * @date 2026-09-14
 */
public interface IDutyRecordService {

    /**
     * 分页查询值班记录（按日期倒序）。
     *
     * @param bo        查询条件：日期范围/区域/值班人员
     * @param pageQuery 分页参数
     * @return 值班记录分页（含复核统计与交接次数）
     */
    PageResult<DutyRecordVo> page(DutyRecordBo bo, PageQuery pageQuery);

    /**
     * 查询值班记录详情（含交接班记录列表）。
     *
     * @param scheduleId 排班id
     * @return 值班记录详情
     */
    DutyRecordVo get(Long scheduleId);

    /**
     * 查询值班记录列表（导出用，不分页）。
     *
     * @param bo 查询条件
     * @return 值班记录列表（按日期倒序）
     */
    List<DutyRecordVo> listForExport(DutyRecordBo bo);

    /**
     * 登记交接班。
     * 校验当前用户为该排班的主/备值班人员。
     *
     * @param bo 交接班数据（排班id + 交接说明）
     * @return 交接记录主键
     */
    Long addHandover(DutyHandoverBo bo);
}
