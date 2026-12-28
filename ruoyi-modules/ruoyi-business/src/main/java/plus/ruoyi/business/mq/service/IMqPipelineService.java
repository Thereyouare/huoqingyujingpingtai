package plus.ruoyi.business.mq.service;

import plus.ruoyi.business.mq.domain.MqPipeline;
import plus.ruoyi.business.mq.domain.bo.MqPipelineBo;
import plus.ruoyi.business.mq.domain.bo.MqPipelineQueryBo;
import plus.ruoyi.business.mq.domain.vo.MqPipelineVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.Collection;
import java.util.List;

/**
 * 消息消费管道服务接口。
 * <p>
 * 职责：这套配置决定「消息能不能投出去、失败后怎么重试、积压了要不要预警」，
 * 因此任何影响投递语义的修改都必须在这里做互斥校验，不能只靠前端表单校验。
 *
 */
public interface IMqPipelineService {

    /**
     * 分页查询管道。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 管道分页数据（含待消费量与队列状态）
     */
    PageResult<MqPipelineVo> page(MqPipelineQueryBo bo, PageQuery pageQuery);

    /**
     * 查询管道详情。
     *
     * @param id 管道ID
     * @return 管道详情
     */
    MqPipelineVo get(Long id);

    /**
     * 新增管道。
     *
     * @param bo 管道配置
     * @return 新增主键
     */
    Long add(MqPipelineBo bo);

    /**
     * 修改管道。
     *
     * @param bo 管道配置，主键必填
     * @return 影响行数
     */
    int update(MqPipelineBo bo);

    /**
     * 批量删除管道（启用中的管道不允许删除）。
     *
     * @param ids 管道主键集合
     * @return 删除行数
     */
    int batchDelete(Collection<Long> ids);

    /**
     * 修改启用状态。
     *
     * @param id     管道ID
     * @param status 目标状态(0禁用 1启用)
     * @return 影响行数
     */
    int changeStatus(Long id, String status);

    /**
     * 导出用列表（不分页）。
     *
     * @param bo 查询条件
     * @return 管道列表
     */
    List<MqPipelineVo> listForExport(MqPipelineQueryBo bo);

    /**
     * 取某业务类型的启用管道（生产者入库前必须先确认有管道）。
     *
     * @param bizType 业务类型字典值
     * @return 启用管道，没有则返回 null
     */
    MqPipeline getEnabledByBizType(String bizType);

    /**
     * 查询全部启用管道（调度任务每轮遍历）。
     *
     * @return 启用管道列表
     */
    List<MqPipeline> listEnabled();

    /**
     * 按主键查管道实体（投递/消费链路内部使用）。
     *
     * @param id 管道ID
     * @return 管道实体，不存在返回 null
     */
    MqPipeline getById(Long id);
}
