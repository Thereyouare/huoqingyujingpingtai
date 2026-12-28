package plus.ruoyi.business.workorder.service;

import plus.ruoyi.business.workorder.domain.vo.AlarmGroupStatisticsVo;
import plus.ruoyi.business.workorder.domain.vo.AlarmOverallStatisticsVo;
import plus.ruoyi.business.workorder.domain.vo.AlarmTrendVo;

import java.util.List;

/**
 * 告警统计服务接口（火情告警 > 告警统计）
 * <p>
 * 统计口径固定：只统计正式告警（抑制记录不参与任何统计）；
 * 闭环率与误报率的分母是「已复核」= 已闭环 + 误报。
 *
 */
public interface IAlarmStatService {

    /**
     * 按设备分组统计
     *
     * @param days 统计最近多少天（含今天）
     * @return 每个分组一行，未归属任何分组的告警不出现在这里
     */
    List<AlarmGroupStatisticsVo> getGroupStatistics(Integer days);

    /**
     * 总体统计
     *
     * @param days 统计最近多少天（含今天）
     * @return 顶部指标卡数据
     */
    AlarmOverallStatisticsVo getOverallStatistics(Integer days);

    /**
     * 按天趋势
     *
     * @param days 统计最近多少天（含今天）
     * @return 每天一行，按日期升序
     */
    List<AlarmTrendVo> getAlarmTrend(Integer days);
}
