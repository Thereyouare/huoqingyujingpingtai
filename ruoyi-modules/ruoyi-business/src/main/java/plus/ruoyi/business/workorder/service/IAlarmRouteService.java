package plus.ruoyi.business.workorder.service;

import plus.ruoyi.business.workorder.domain.AlarmTicket;

/**
 * 告警复核路由服务（7.3 + 5.3）
 * <p>
 * 路由链路：告警设备(通道编码) → 设备分组 → 绑定的值班区域(启用) → 当前班次值班人员(主优先、备次之)；
 * 路由失败（设备未入分组/区域未绑定或停用/班次无人）时路由字段留空，告警落入公共池兜底；
 * 待复核告警超过复核时限（默认 15 分钟）未处理时，由查询侧实时判定为公共池告警，任何在岗值班人员可认领后复核。
 *
 */
public interface IAlarmRouteService {

    /**
     * 告警生成后自动路由到值班人员。
     * <p>
     * 任何环节失败均仅记录日志、不抛异常（识别主流程不被联动失败阻塞），
     * 路由字段留空即代表该告警无指定责任人、直接进入公共池。
     *
     * @param ticket 已落库的告警记录（需含 id 与 channelCode）
     */
    void routeOnCreate(AlarmTicket ticket);

    /**
     * 认领公共池告警（7.3：任何在岗值班人员均可认领）。
     *
     * @param ticketId 告警主键
     * @return 影响行数
     */
    int claimFromPool(Long ticketId);

    /**
     * 判断当前登录用户是否在岗值班（任一区域当前班次的主/备值班人员）。
     *
     * @return 在岗返回 true
     */
    boolean isCurrentUserOnDuty();
}
