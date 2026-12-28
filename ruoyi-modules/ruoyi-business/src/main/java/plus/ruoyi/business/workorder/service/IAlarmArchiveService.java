package plus.ruoyi.business.workorder.service;

import plus.ruoyi.business.workorder.domain.AlarmTicket;
import plus.ruoyi.business.workorder.domain.WorkOrder;
import plus.ruoyi.business.workorder.domain.bo.AlarmArchiveBo;
import plus.ruoyi.business.workorder.domain.vo.AlarmArchiveVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.List;

/**
 * 告警归档服务接口（火情告警 > 告警归档）
 * <p>
 * 归档表 b_alarm_archive 与告警表 b_alarm_ticket 物理隔离：
 * 告警记录页只查告警表，归档页只查归档表，两边互不干扰。
 * 归档<b>不删除</b>原告警记录，只是让它在记录列表里不再出现。
 *
 */
public interface IAlarmArchiveService {

    /**
     * 分页查询归档记录
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    PageResult<AlarmArchiveVo> page(AlarmArchiveBo bo, PageQuery pageQuery);

    /**
     * 查询归档详情
     *
     * @param id 归档记录ID
     * @return 归档详情
     */
    AlarmArchiveVo get(Long id);

    /**
     * 归档一张「已闭环」的告警
     * <p>
     * 由工单关闭时触发。同一张告警重复归档是幂等的，第二次直接跳过。
     *
     * @param ticket 告警（状态必须为已闭环）
     * @param order  触发归档的工单
     */
    void archiveClosed(AlarmTicket ticket, WorkOrder order);

    /**
     * 归档一张「误报」的告警
     * <p>
     * 由告警标记误报时触发。同一张告警重复归档是幂等的，第二次直接跳过。
     *
     * @param ticket 告警（状态必须为误报）
     */
    void archiveFalse(AlarmTicket ticket);

    /**
     * 判断某张告警是否已归档
     *
     * @param ticketId 告警ID
     * @return 已归档返回 true
     */
    boolean isArchived(Long ticketId);

    /**
     * 导出归档记录（不分页）
     *
     * @param bo 查询条件
     * @return 全部匹配记录
     */
    List<AlarmArchiveVo> listForExport(AlarmArchiveBo bo);
}
