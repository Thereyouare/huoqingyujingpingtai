package plus.ruoyi.business.framestrategy.dao;

import plus.ruoyi.business.framestrategy.domain.FrameScheduleParam;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;

/**
 * 抽帧调度参数数据访问接口
 *
 */
public interface IFrameScheduleParamDao extends IBaseDao<FrameScheduleParam> {

    /**
     * 取调度参数（单行表 id=1）
     * <p>
     * 库里没有这一行时按默认值新建一条：总开关默认关闭、明细保留 7 天、趋势保留 24 轮、失败率阈值 5%。
     * 默认关闭是有意的——参数表不存在就自动开启抽帧，会让升级当晚全平台设备一起拉流。
     *
     * @return 调度参数（一定非空）
     */
    FrameScheduleParam getParam();
}
