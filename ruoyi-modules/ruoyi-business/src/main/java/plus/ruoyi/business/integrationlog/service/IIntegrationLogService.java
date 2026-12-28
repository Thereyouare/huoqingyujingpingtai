package plus.ruoyi.business.integrationlog.service;

import plus.ruoyi.business.integrationlog.domain.bo.IntegrationLogBo;
import plus.ruoyi.business.integrationlog.domain.vo.IntegrationLogVo;
import plus.ruoyi.business.integrationlog.domain.vo.IntegrationTrendVo;
import plus.ruoyi.business.integrationlog.domain.vo.IntegrationTypeStatVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.List;

/**
 * 对接日志服务接口
 *
 * @author fire
 */
public interface IIntegrationLogService {

    /**
     * 分页查询对接日志。
     *
     * @param bo        查询条件，字段均可为空
     * @param pageQuery 分页和排序参数
     * @return 日志分页数据
     */
    PageResult<IntegrationLogVo> page(IntegrationLogBo bo, PageQuery pageQuery);

    /**
     * 获取对接日志详细信息。
     *
     * @param id 记录主键
     * @return 日志详情，不存在时返回null
     */
    IntegrationLogVo get(Long id);

    /**
     * 接口状态监控-按类型聚合。
     * 统计窗口为近7天：每类型调用次数/成功率/平均耗时/最近调用时间/连续失败次数/健康状态。
     *
     * @return 每类型一行统计，类型顺序固定（视频同步/拉流/AI识别/告警推送/通知发送）
     */
    List<IntegrationTypeStatVo> monitor();

    /**
     * 接口状态监控-近N天按天按类型趋势。
     *
     * @param days 统计天数（1-90，空默认7）
     * @return 天×类型聚合行，按日期升序
     */
    List<IntegrationTrendVo> trend(Integer days);
}
