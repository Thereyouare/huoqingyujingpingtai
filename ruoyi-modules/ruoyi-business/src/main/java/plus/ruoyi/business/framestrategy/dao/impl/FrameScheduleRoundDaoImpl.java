package plus.ruoyi.business.framestrategy.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.framestrategy.dao.IFrameScheduleRoundDao;
import plus.ruoyi.business.framestrategy.domain.FrameScheduleRound;
import plus.ruoyi.business.framestrategy.mapper.FrameScheduleRoundMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 抽帧调度轮次数据访问实现
 *
 */
@Repository
public class FrameScheduleRoundDaoImpl extends BaseDaoImpl<FrameScheduleRoundMapper, FrameScheduleRound>
    implements IFrameScheduleRoundDao {

    @Override
    public FrameScheduleRound getLast() {
        PlusLambdaQuery<FrameScheduleRound> lqw = PlusLambdaQuery.of();
        lqw.orderByDesc(FrameScheduleRound::getId);
        return getOne(lqw, false);
    }

    @Override
    public List<FrameScheduleRound> listRecent(int count) {
        // 轮次表只保留几十行，直接全量倒序后截前 N 条再翻成正序（趋势图按时间正序画）
        int kept = Math.max(count, 1);
        PlusLambdaQuery<FrameScheduleRound> lqw = PlusLambdaQuery.of();
        lqw.orderByDesc(FrameScheduleRound::getId);
        List<FrameScheduleRound> desc = list(lqw);
        List<FrameScheduleRound> head = desc.size() > kept ? new ArrayList<>(desc.subList(0, kept)) : desc;
        List<FrameScheduleRound> asc = new ArrayList<>(head);
        Collections.reverse(asc);
        return asc;
    }

    @Override
    public int deleteBeyond(int keep) {
        PlusLambdaQuery<FrameScheduleRound> lqw = PlusLambdaQuery.of();
        lqw.orderByDesc(FrameScheduleRound::getId);
        List<FrameScheduleRound> all = list(lqw);
        if (all.size() <= keep) {
            return 0;
        }
        List<Long> ids = all.subList(keep, all.size()).stream().map(FrameScheduleRound::getId).toList();
        baseMapper.deleteByIds(ids);
        return ids.size();
    }
}
