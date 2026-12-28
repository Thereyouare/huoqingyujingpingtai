package plus.ruoyi.business.workorder.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import plus.ruoyi.business.workorder.domain.vo.AlarmGroupStatisticsVo;
import plus.ruoyi.business.workorder.domain.vo.AlarmOverallStatisticsVo;
import plus.ruoyi.business.workorder.domain.vo.AlarmTrendVo;

import java.util.Date;
import java.util.List;

/**
 * 告警统计 Mapper（纯聚合查询，无实体映射）
 * <p>
 * SQL 见 resources/mapper/workorder/AlarmStatMapper.xml。
 * 所有统计口径固定为「只算正式告警（suppressed = 0），闭环率分母为已复核」。
 *
 */
@Mapper
public interface AlarmStatMapper {

    /**
     * 按设备分组统计告警处理情况
     *
     * @param beginTime 统计开始时间
     * @param endTime   统计结束时间
     * @return 每行一个分组的统计结果
     */
    List<AlarmGroupStatisticsVo> selectGroupStatistics(@Param("beginTime") Date beginTime,
                                                       @Param("endTime") Date endTime);

    /**
     * 总体统计（顶部指标卡）
     *
     * @param beginTime 统计开始时间
     * @param endTime   统计结束时间
     * @return 总体统计结果
     */
    AlarmOverallStatisticsVo selectOverallStatistics(@Param("beginTime") Date beginTime,
                                                      @Param("endTime") Date endTime);

    /**
     * 按天统计告警趋势
     *
     * @param beginTime 统计开始时间
     * @param endTime   统计结束时间
     * @return 每天一行
     */
    List<AlarmTrendVo> selectAlarmTrend(@Param("beginTime") Date beginTime,
                                        @Param("endTime") Date endTime);
}
