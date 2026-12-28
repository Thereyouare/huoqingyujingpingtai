package plus.ruoyi.business.notify.service;

import plus.ruoyi.business.notify.domain.bo.NotifyRecordBo;
import plus.ruoyi.business.notify.domain.vo.NotifyRecordVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.List;

/**
 * 通知发送记录服务接口
 *
 */
public interface INotifyRecordService {

    /**
     * 分页查询发送记录。
     *
     * @param bo        查询条件，字段均可为空
     * @param pageQuery 分页和排序参数
     * @return 记录分页数据
     */
    PageResult<NotifyRecordVo> page(NotifyRecordBo bo, PageQuery pageQuery);

    /**
     * 获取记录详细信息。
     *
     * @param id 记录主键
     * @return 记录详情，不存在时返回null
     */
    NotifyRecordVo get(Long id);

    /**
     * 手动重发通知。
     * <p>
     * 只允许「失败 / 重发中」的记录；重发绕过去重窗口，成功后更新原记录的
     * 发送状态、发送次数、送达时间与重发人。
     *
     * @param id 记录主键
     * @return 重发后的结果说明
     */
    String resend(Long id);

    /**
     * 查询导出数据。
     * <p>
     * 导出只覆盖火情告警事件，
     * 服务端强制 {@code eventType=ALARM}，前端即使传了别的事件类型也不生效。
     *
     * @param bo 查询条件
     * @return 导出记录列表
     */
    List<NotifyRecordVo> listForExport(NotifyRecordBo bo);
}
