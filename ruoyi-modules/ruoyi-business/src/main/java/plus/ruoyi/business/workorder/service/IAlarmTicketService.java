package plus.ruoyi.business.workorder.service;

import plus.ruoyi.business.workorder.domain.bo.AlarmResultBo;
import plus.ruoyi.business.workorder.domain.bo.AlarmTicketBo;
import plus.ruoyi.business.workorder.domain.bo.TicketAuditBo;
import plus.ruoyi.business.workorder.domain.vo.AlarmConfirmDefaultVo;
import plus.ruoyi.business.workorder.domain.vo.AlarmReceiveResultVo;
import plus.ruoyi.business.workorder.domain.vo.AlarmTicketVo;
import plus.ruoyi.business.workorder.domain.vo.TicketStatisticsVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.List;

/**
 * 告警记录服务接口
 * <p>
 * 告警是识别结果经过规则判定后的产物，一张告警要回答三个问题：是不是真火（复核）、
 * 谁去处理（派单）、处理完没有（闭环）。对外提供的动作就是围绕这三问展开的：
 * 接收（识别结果进门）、确认（派单）、标记误报（不入现场流程直接归档）、认领（公共池兜底）、统计。
 * <p>
 * 状态机：待复核(0) → 确认即派单(3) → 工单关闭后自动闭环(4)；
 * 待复核(0) → 误报(2，终态)。确认不再需要单独一步派单，也不支持撤销。
 * <p>
 * 抑制记录（未达到连续命中次数的中间结果）也会入库，但不出现在任何列表与统计里。
 */
public interface IAlarmTicketService {

    /**
     * 分页查询告警列表（实时告警/全部状态查询共用，按 bo.status 区分）
     * <p>
     * 抑制记录不会出现在这里，见 SuppressedFlagEnum 的说明。
     *
     * @param bo        查询参数
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    PageResult<AlarmTicketVo> page(AlarmTicketBo bo, PageQuery pageQuery);

    /**
     * 根据ID查询告警详情
     *
     * @param id 主键ID
     * @return 视图对象
     */
    AlarmTicketVo get(Long id);

    /**
     * 取「确认火情」弹窗的默认处置人（1207 告警管理 R2）
     * <p>
     * 只读、无副作用：按告警所在设备分组取第一位「存在且启用」的负责人作为默认处置人，
     * 分组缺失 / 未配负责人 / 负责人全部不可用时返回带提示语的空默认值，不抛异常，
     * 由页面提示用户手动指定。真正的派发校验仍在 {@link #confirmFire} 里。
     *
     * @param ticketId 告警ID
     * @return 默认值视图对象
     */
    AlarmConfirmDefaultVo getConfirmDefault(Long ticketId);

    /**
     * 接收AI告警结果，自动生成告警记录（核心入口）
     * <p>
     * 处理流程：按「算法 + 识别结果」唯一匹配规则 → 置信度校验 → 连续命中判定 →
     * 达标落正式告警、未达标落抑制记录 → 去重检查 → 设备与分组定位 → 派单到人 → 通知。
     *
     * @param bo AI告警结果
     * @return 生成结果（重复告警、被抑制时都返回主告警信息或空标识，不抛异常）
     */
    AlarmReceiveResultVo receiveAlarm(AlarmResultBo bo);

    /**
     * 按必要参数直接接收告警并生成告警记录（供其他 Service 内部调用，无需组装 Bo）
     *
     * @param channelId   通道ID（必填，图片来源摄像头标识，用于去重与设备定位）
     * @param channelCode 通道唯一编码（选填）
     * @param algoId      识别算法ID（必填）
     * @param alarmType   识别结果编码（必填）
     * @param imageBase64 现场图片BASE64数据（选填；服务端自动补 dataURL 前缀）
     * @param confidence  AI置信度 0-1（选填）
     * @return 生成结果（重复告警时返回主告警信息，isDuplicate=true）
     */
    AlarmReceiveResultVo receiveAlarm(Long channelId, String channelCode, Long algoId,
                                      String alarmType, String imageBase64, Double confidence);

    /**
     * 按必要参数直接接收告警，并限制只能命中给定的告警规则（供抽帧任务调用）
     * <p>
     * 抽帧策略上勾选的「绑定告警规则」通过 ruleIds 传进来：只有这些规则参与匹配，
     * 传空集合表示策略没绑规则——识别结果只留痕、不产生告警。
     *
     * @param channelId   通道ID（必填，图片来源摄像头标识）
     * @param channelCode 通道唯一编码（选填）
     * @param algoId      识别算法ID（必填）
     * @param alarmType   识别结果编码（必填）
     * @param imageBase64 现场图片BASE64数据（选填）
     * @param confidence  AI置信度 0-1（选填）
     * @param ruleIds     允许命中的规则ID集合；null 表示不限制，空集合表示一条都不允许
     * @return 生成结果（重复告警时返回主告警信息，isDuplicate=true）
     */
    AlarmReceiveResultVo receiveAlarm(Long channelId, String channelCode, Long algoId,
                                      String alarmType, String imageBase64, Double confidence,
                                      List<Long> ruleIds);

    /**
     * 确认告警并直接派发工单
     * <p>
     * 状态 0待复核 → 3已派单，同事务内生成工单并派给设备分组负责人。
     * 校验不过直接拦截，不生成无人认领的工单：
     * 分组不存在、分组未配负责人、负责人账号停用，三种情况都抛业务异常。
     *
     * @param bo 复核操作（确认意见必填，不少于 5 字）
     * @return 生成的工单ID
     */
    Long confirmFire(TicketAuditBo bo);

    /**
     * 标记误报（状态 0待复核 → 2误报，误报原因必填，不派单直接进入归档）
     *
     * @param bo 复核操作（误报原因必填）
     * @return 影响行数
     */
    int markFalse(TicketAuditBo bo);

    /**
     * 批量标记误报
     * <p>
     * 非待复核状态的告警跳过，全部处理失败时抛异常。
     *
     * @param bo 批量操作（ticketIds 与误报原因必填）
     * @return 实际标记误报的条数
     */
    int batchMarkFalse(TicketAuditBo bo);

    /**
     * 获取告警/工单统计（供大屏 / 管理端展示）
     * <p>
     * 统计口径只算正式告警，抑制记录不参与任何分子分母。
     *
     * @return 统计结果
     */
    TicketStatisticsVo getStatistics();

    /**
     * 认领公共池告警（任何在岗值班人员均可认领，认领后进行复核）
     * <p>
     * 公共池是路由不到具体值班人时的兜底：没有通道编码、设备未分组、区域未绑定或当班无人，
     * 告警都会留在池里等有资格的人认领，不会被静默丢弃。
     *
     * @param ticketId 告警主键
     * @return 影响行数
     */
    int claimFromPool(Long ticketId);
}
