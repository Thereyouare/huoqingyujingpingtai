package plus.ruoyi.business.notify.service;

import plus.ruoyi.business.notify.domain.bo.NotifyChannelBo;
import plus.ruoyi.business.notify.domain.vo.NotifyChannelVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.Collection;
import java.util.List;

/**
 * 通知渠道配置服务接口
 *
 */
public interface INotifyChannelService {

    /**
     * 分页查询通知渠道。
     *
     * @param bo        查询条件，字段均可为空
     * @param pageQuery 分页和排序参数
     * @return 渠道分页数据
     */
    PageResult<NotifyChannelVo> page(NotifyChannelBo bo, PageQuery pageQuery);

    /**
     * 查询全部启用渠道列表（历史接口，保留兼容）。
     *
     * @return 启用渠道列表（不保证参数齐全）
     */
    List<NotifyChannelVo> listEnabled();

    /**
     * 查询「启用且参数齐全」的渠道，供告警规则的触达方式下拉使用。
     * <p>
     * 这是唯一的对外硬契约：参数不齐的渠道绝不能出现在下拉里，
     * 否则选了也必然发不出去。
     *
     * @return 可用渠道列表（按降级顺序升序）
     */
    List<NotifyChannelVo> listAvailableChannels();

    /**
     * 获取渠道详细信息。
     *
     * @param id 渠道主键
     * @return 渠道详情，不存在时返回null
     */
    NotifyChannelVo get(Long id);

    /**
     * 新增渠道。
     *
     * @param bo 渠道信息
     * @return 新增渠道主键
     */
    Long add(NotifyChannelBo bo);

    /**
     * 修改渠道。
     *
     * @param bo 渠道信息，主键不能为空
     * @return 影响行数
     */
    int update(NotifyChannelBo bo);

    /**
     * 批量删除渠道。
     *
     * @param ids 渠道主键集合
     * @return 删除行数
     */
    int batchDelete(Collection<Long> ids);

    /**
     * 修改渠道状态（启用/停用），停用后不参与通知分发。
     *
     * @param id            渠道主键
     * @param channelStatus 目标状态(0停用 1启用)
     * @return 影响行数
     */
    int changeStatus(Long id, Integer channelStatus);

    /**
     * 渠道连通性测试：校验参数齐全度，并向当前操作人真实发一条测试通知。
     *
     * @param id 渠道主键
     * @return 测试结果说明，同时更新渠道的最近测试状态
     */
    String testChannel(Long id);
}
