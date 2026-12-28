package plus.ruoyi.business.integrationlog.service.impl;

import cn.hutool.core.date.DateUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.integrationlog.dao.IIntegrationLogDao;
import plus.ruoyi.business.integrationlog.domain.IntegrationLog;
import plus.ruoyi.business.integrationlog.domain.bo.IntegrationLogBo;
import plus.ruoyi.business.integrationlog.domain.vo.IntegrationLogVo;
import plus.ruoyi.business.integrationlog.domain.vo.IntegrationTrendVo;
import plus.ruoyi.business.integrationlog.domain.vo.IntegrationTypeStatVo;
import plus.ruoyi.business.integrationlog.util.IntegrationLogHelper;
import plus.ruoyi.business.integrationlog.service.IIntegrationLogService;
import plus.ruoyi.common.core.utils.DateUtils;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 对接日志服务实现
 *
 * @author fire
 */
@Service
@RequiredArgsConstructor
public class IntegrationLogServiceImpl implements IIntegrationLogService {

    /** 监控统计窗口（天） */
    private static final int MONITOR_WINDOW_DAYS = 7;

    /** 连续失败健康阈值：达到该值判定异常并在前端标红 */
    private static final int CONSECUTIVE_FAIL_THRESHOLD = 3;

    private final IIntegrationLogDao integrationLogDao;

    @Override
    public PageResult<IntegrationLogVo> page(IntegrationLogBo bo, PageQuery pageQuery) {
        return integrationLogDao.page(integrationLogDao.buildQueryWrapper(bo), pageQuery)
            .convert(IntegrationLogVo.class);
    }

    @Override
    public IntegrationLogVo get(Long id) {
        return MapstructUtils.convert(integrationLogDao.getById(id), IntegrationLogVo.class);
    }

    @Override
    public List<IntegrationTypeStatVo> monitor() {
        Date since = DateUtil.offsetDay(DateUtils.getNowDate(), -MONITOR_WINDOW_DAYS);
        List<IntegrationTypeStatVo> rows = integrationLogDao.selectTypeStats(since);
        // 组装固定类型顺序，无数据的类型补"未调用"行，健康看板一眼可见全貌
        List<IntegrationTypeStatVo> result = new ArrayList<>();
        for (String logType : IntegrationLogHelper.allLogTypes()) {
            IntegrationTypeStatVo row = rows.stream()
                .filter(r -> logType.equals(r.getLogType()))
                .findFirst()
                .orElseGet(() -> {
                    IntegrationTypeStatVo empty = new IntegrationTypeStatVo();
                    empty.setLogType(logType);
                    empty.setTotal(0L);
                    empty.setSuccessCount(0L);
                    empty.setHealthStatus("silent");
                    empty.setConsecutiveFails(0);
                    return empty;
                });
            if (row.getConsecutiveFails() == null) {
                row.setConsecutiveFails(integrationLogDao.countConsecutiveFails(logType, 20));
                row.setHealthStatus(resolveHealth(row));
            }
            result.add(row);
        }
        return result;
    }

    @Override
    public List<IntegrationTrendVo> trend(Integer days) {
        int window = days == null || days < 1 ? MONITOR_WINDOW_DAYS : Math.min(days, 90);
        Date since = DateUtil.offsetDay(DateUtils.getNowDate(), -window);
        return integrationLogDao.selectTrend(since);
    }

    /**
     * 判定健康状态：窗口内无调用=未调用；连续失败达到阈值=异常；其余=正常。
     */
    private String resolveHealth(IntegrationTypeStatVo row) {
        if (row.getTotal() == null || row.getTotal() == 0) {
            return "silent";
        }
        return row.getConsecutiveFails() != null && row.getConsecutiveFails() >= CONSECUTIVE_FAIL_THRESHOLD
            ? "abnormal" : "normal";
    }
}
