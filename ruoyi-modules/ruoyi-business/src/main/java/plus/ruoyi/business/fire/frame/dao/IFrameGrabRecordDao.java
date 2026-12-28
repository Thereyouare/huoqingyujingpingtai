package plus.ruoyi.business.fire.frame.dao;

import plus.ruoyi.business.fire.frame.domain.FrameGrabRecord;
import plus.ruoyi.business.fire.frame.domain.FrameGrabRecordBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

/**
 * 视频抽帧记录 DAO接口
 *
 * @author fire
 */
public interface IFrameGrabRecordDao extends IBaseDao<FrameGrabRecord> {

    /**
     * 根据业务对象构建查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    PlusLambdaQuery<FrameGrabRecord> buildQueryWrapper(FrameGrabRecordBo bo);

    /**
     * 按任务号查本次执行落下的帧记录
     * <p>
     * 回写信封里没有帧数据，控制面只能回库读。执行端「先写库再发消息」，
     * 读到空表示执行端写了库但帧记录没落（或落失败），调用方按 0 帧继续，不要当异常抛。
     *
     * @param taskNo 任务号
     * @return 帧记录，无则空集合
     */
    java.util.List<FrameGrabRecord> listByTaskNo(String taskNo);

    /**
     * 按任务号聚合帧图片来源数量（策略抽帧详情的「图片来源」列）
     * <p>
     * 复用事实由采集端写帧记录（reuse_hit），这里只做库端聚合：
     * 任务量大时不能把帧列表载入内存再统计。
     *
     * @param taskNos 任务号集合
     * @return 任务号 -> (reuse_hit -> 帧数)
     */
    java.util.Map<String, java.util.Map<Integer, Long>> reuseSourceCountsByTaskNos(java.util.Collection<String> taskNos);
}
