package plus.ruoyi.business.framestrategy.dao;

import plus.ruoyi.business.framestrategy.domain.FrameCallLog;
import plus.ruoyi.business.framestrategy.domain.vo.FrameCallTypeStatVo;

import java.util.Date;
import java.util.List;

/**
 * 抽帧接口调用记录数据层 b_frame_call_log
 * <p>
 * 执行端每调一次外部接口（视频云取地址 / 拉流 / 抽帧 / 落盘 / 算法）就写一行，
 * 控制面只读不写。失败原因聚合以这张表为准——
 * {@code b_frame_grab_record.error_message} 只有「最后一次失败」，
 * 分不清是拉流超时还是算法超时。
 *
 */
public interface IFrameCallLogDao {

    /**
     * 按调用类型统计失败次数
     * <p>
     * 只统计 {@code result_status=2} 的行：同一任务同一接口多次调用（重试）时，
     * 成功的那些不该计入失败数，否则「重试成功」会被当成「一直失败」。
     *
     * @param begin 统计起点
     * @param limit 取前 N 类
     * @return 按失败次数倒序的统计
     */
    List<FrameCallTypeStatVo> countFailByCallType(Date begin, Integer limit);

    /**
     * 按主键取一条调用记录
     * <p>
     * 目前只给「失败详情」弹窗用，控制面不写这张表。
     *
     * @param id 主键
     * @return 记录，不存在返回 null
     */
    FrameCallLog getById(Long id);
}
