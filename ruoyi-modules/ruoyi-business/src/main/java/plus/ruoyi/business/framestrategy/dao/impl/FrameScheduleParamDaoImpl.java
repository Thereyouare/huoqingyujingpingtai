package plus.ruoyi.business.framestrategy.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.framestrategy.dao.IFrameScheduleParamDao;
import plus.ruoyi.business.framestrategy.domain.FrameScheduleParam;
import plus.ruoyi.business.framestrategy.mapper.FrameScheduleParamMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;

/**
 * 抽帧调度参数数据访问实现
 *
 */
@Repository
public class FrameScheduleParamDaoImpl extends BaseDaoImpl<FrameScheduleParamMapper, FrameScheduleParam>
    implements IFrameScheduleParamDao {

    /**
     * 单行表固定主键
     */
    private static final long PARAM_ID = 1L;

    @Override
    public FrameScheduleParam getParam() {
        FrameScheduleParam param = getById(PARAM_ID);
        if (param != null) {
            return param;
        }
        FrameScheduleParam fresh = new FrameScheduleParam();
        fresh.setId(PARAM_ID);
        fresh.setEnabled("0");
        fresh.setDetailKeepDays(7);
        fresh.setTrendKeepRounds(24);
        fresh.setFailRateThreshold(5);
        save(fresh);
        return fresh;
    }
}
