package plus.ruoyi.business.framestrategy.dao;

import plus.ruoyi.business.framestrategy.domain.FrameScheduleRound;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;

import java.util.List;

/**
 * 抽帧调度轮次数据访问接口
 *
 */
public interface IFrameScheduleRoundDao extends IBaseDao<FrameScheduleRound> {

    /**
     * 取最近一轮（调度参数卡展示「上一轮时间」）
     *
     * @return 最近一轮，没有返回 null
     */
    FrameScheduleRound getLast();

    /**
     * 取最近 N 轮（趋势图，按时间正序返回，便于直接画图）
     *
     * @param count 轮数
     * @return 轮次列表
     */
    List<FrameScheduleRound> listRecent(int count);

    /**
     * 只保留最近 N 轮，多余的物理删除（轮次表会无限增长）
     *
     * @param keep 保留轮数
     * @return 删除行数
     */
    int deleteBeyond(int keep);
}
