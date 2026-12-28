package plus.ruoyi.business.mq.dao;

import plus.ruoyi.business.mq.domain.MqPipeline;
import plus.ruoyi.business.mq.domain.bo.MqPipelineQueryBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 消息消费管道数据访问接口。
 * <p>
 * 查询条件一律在这里拼装：Service 层不允许出现 LambdaQueryWrapper，
 * 否则「同 Topic 只能有一条启用管道」这类配置校验会散落在多个实现里，后续加查询条件必然漏改。
 *
 */
public interface IMqPipelineDao extends IBaseDao<MqPipeline> {

    /**
     * 构造分页/列表查询条件。
     *
     * @param bo 查询参数（业务类型、启用状态、关键字）
     * @return 组装好的查询条件
     */
    PlusLambdaQuery<MqPipeline> buildQueryWrapper(MqPipelineQueryBo bo);

    /**
     * 按业务类型取启用的管道。
     *
     * @param bizType 业务类型字典值
     * @return 命中的管道，没有启用管道时返回 null
     */
    MqPipeline getEnabledByBizType(String bizType);

    /**
     * 查询全部启用管道（按 id 升序，保证每轮调度顺序稳定）。
     *
     * @return 启用管道列表
     */
    List<MqPipeline> listEnabled();

    /**
     * 判断管道名是否已被占用。
     *
     * @param pipelineName 管道名
     * @param excludeId    需要排除的主键（修改时排除自己），可为 null
     * @return 已存在返回 true
     */
    boolean existsName(String pipelineName, Long excludeId);

    /**
     * 判断是否已有其他启用管道占用该 Topic。
     *
     * @param topicName Topic 短名
     * @param excludeId 需排除的主键，可为 null
     * @return 已存在返回 true
     */
    boolean existsEnabledTopic(String topicName, Long excludeId);

    /**
     * 判断该业务类型是否已有其他启用管道。
     *
     * @param bizType   业务类型字典值
     * @param excludeId 需排除的主键，可为 null
     * @return 已存在返回 true
     */
    boolean existsEnabledBizType(String bizType, Long excludeId);

    /**
     * 判断消费组是否已被其他管道使用。
     *
     * @param consumerGroup 消费组
     * @param excludeId     需排除的主键，可为 null
     * @return 已存在返回 true
     */
    boolean existsConsumerGroup(String consumerGroup, Long excludeId);
}
