package plus.ruoyi.business.workorder.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.workorder.dao.IAlarmTicketDao;
import plus.ruoyi.business.workorder.domain.AlarmTicket;
import plus.ruoyi.business.workorder.domain.bo.AlarmTicketBo;
import plus.ruoyi.business.workorder.mapper.AlarmTicketMapper;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Map;

/**
 * 告警工单数据访问实现
 *
 */
@Repository
public class AlarmTicketDaoImpl extends BaseDaoImpl<AlarmTicketMapper, AlarmTicket> implements IAlarmTicketDao {

    /**
     * 构建查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    @Override
    public PlusLambdaQuery<AlarmTicket> buildQueryWrapper(AlarmTicketBo bo) {
        Map<String, Object> params = bo.getParams();
        PlusLambdaQuery<AlarmTicket> lqw = PlusLambdaQuery.of();

        lqw.eq(AlarmTicket::getId, bo.getId());
        lqw.eq(AlarmTicket::getTicketNo, bo.getTicketNo());
        lqw.like(AlarmTicket::getChannelName, bo.getChannelName());
        lqw.like(AlarmTicket::getRegionName, bo.getRegionName());
        lqw.eq(AlarmTicket::getAlarmType, bo.getAlarmType());
        lqw.eq(AlarmTicket::getLevel, bo.getLevel());
        lqw.eq(AlarmTicket::getStatus, bo.getStatus());
        // M06：按责任人过滤（我的待办/已办）
        lqw.eq(AlarmTicket::getAssigneeUserId, bo.getAssigneeUserId());
        lqw.between(AlarmTicket::getAlarmTime, params.get("beginAlarmTime"), params.get("endAlarmTime"));
        // M06：已办按处置时间（关闭时间）范围过滤
        lqw.between(AlarmTicket::getCloseTime, params.get("beginCloseTime"), params.get("endCloseTime"));

        // 模糊搜索多字段（工单编号/通道名称/区域/责任人）
        String searchValue = bo.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.and(w -> w
                .like(AlarmTicket::getTicketNo, searchValue)
                .or().like(AlarmTicket::getChannelName, searchValue)
                .or().like(AlarmTicket::getRegionName, searchValue)
                .or().like(AlarmTicket::getAssigneeUserName, searchValue)
            );
        }

        return lqw;
    }
}
