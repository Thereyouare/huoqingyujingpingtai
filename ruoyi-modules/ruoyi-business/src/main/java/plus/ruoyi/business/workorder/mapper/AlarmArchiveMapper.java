package plus.ruoyi.business.workorder.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import plus.ruoyi.business.workorder.domain.AlarmArchive;

/**
 * 告警归档 Mapper接口
 * <p>
 * 归档表与告警表物理隔离：告警记录页查 b_alarm_ticket，
 * 归档页只查 b_alarm_archive，两边互不干扰。
 *
 */
public interface AlarmArchiveMapper extends BaseMapper<AlarmArchive> {
}
