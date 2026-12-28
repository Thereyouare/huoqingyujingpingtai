package plus.ruoyi.business.framestrategy.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.framestrategy.dao.IFrameCallLogDao;
import plus.ruoyi.business.framestrategy.domain.FrameCallLog;
import plus.ruoyi.business.framestrategy.domain.vo.FrameCallTypeStatVo;
import plus.ruoyi.business.framestrategy.mapper.FrameCallLogMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;

import java.util.Date;
import java.util.List;

/**
 * 抽帧接口调用记录数据层实现
 * <p>
 * 只提供读取能力：这张表由执行端写，控制面写它会出现「两方各写一半」的状态。
 *
 */
@Repository
public class FrameCallLogDaoImpl extends BaseDaoImpl<FrameCallLogMapper, FrameCallLog>
    implements IFrameCallLogDao {

    @Override
    public List<FrameCallTypeStatVo> countFailByCallType(Date begin, Integer limit) {
        int size = limit == null || limit <= 0 ? 10 : limit;
        return baseMapper.countFailByCallType(begin, size);
    }

    @Override
    public FrameCallLog getById(Long id) {
        return id == null ? null : baseMapper.selectById(id);
    }
}
