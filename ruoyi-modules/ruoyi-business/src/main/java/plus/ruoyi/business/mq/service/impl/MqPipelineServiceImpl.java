package plus.ruoyi.business.mq.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.mq.dao.IMqMessageDao;
import plus.ruoyi.business.mq.dao.IMqPipelineDao;
import plus.ruoyi.business.mq.domain.MqPipeline;
import plus.ruoyi.business.mq.domain.bo.MqPipelineBo;
import plus.ruoyi.business.mq.domain.bo.MqPipelineQueryBo;
import plus.ruoyi.business.mq.domain.vo.MqPipelineVo;
import plus.ruoyi.business.mq.enums.MqBizTypeEnum;
import plus.ruoyi.business.mq.enums.MqLagStateEnum;
import plus.ruoyi.business.mq.service.IMqPipelineService;
import plus.ruoyi.business.nodemanage.domain.vo.NodeGroupVo;
import plus.ruoyi.business.nodemanage.service.IFrameNodeService;
import plus.ruoyi.common.core.dict.DictEnableStatus;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.kafka.util.KFTopicUtil;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.system.core.domain.vo.SysUserVo;
import plus.ruoyi.system.core.service.ISysUserService;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 消息消费管道服务实现。
 * <p>
 * 配置类服务的关键在「同一时刻只允许一条管道消费同一个主题/同一种业务」，
 * 所以新增、修改、启停三处都要做唯一性校验，而不是只在新增时校验一次。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MqPipelineServiceImpl implements IMqPipelineService {

    private final IMqPipelineDao mqPipelineDao;
    private final IMqMessageDao mqMessageDao;
    private final IFrameNodeService frameNodeService;
    private final ISysUserService sysUserService;

    /**
     * 分页查询消费管道，并回填分组名、接收人姓名、待消费条数与积压状态
     *
     * @param bo        查询参数
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    @Override
    public PageResult<MqPipelineVo> page(MqPipelineQueryBo bo, PageQuery pageQuery) {
        PageResult<MqPipelineVo> result = mqPipelineDao.page(mqPipelineDao.buildQueryWrapper(bo), pageQuery)
            .convert(MqPipelineVo.class);
        fillDerived(result.getRecords());
        return result;
    }

    /**
     * 查询单条管道详情
     *
     * @param id 管道ID
     * @return 管道视图，不存在时抛业务异常
     */
    @Override
    public MqPipelineVo get(Long id) {
        MqPipelineVo vo = MapstructUtils.convert(requirePipeline(id), MqPipelineVo.class);
        if (vo != null) {
            fillDerived(List.of(vo));
        }
        return vo;
    }

    /**
     * 新增管道（补默认值 → 唯一性校验 → 落库）
     * <p>
     * 未显式指定启用状态时按「停用」创建：新管道通常还要与节点侧确认主题，
     * 默认启用可能造成第二条同业务管道抢消费。
     *
     * @param bo 管道表单
     * @return 新增管道ID
     */
    @Override
    public Long add(MqPipelineBo bo) {
        // 页面上已经不再让运维填消费组与重试类参数，缺省值在这里补齐：
        // 必须补在 validateUnique 之前，否则「启用态消费组唯一」校验拿到的是 null
        applyDefaults(bo);
        validateUnique(bo, null);
        MqPipeline pipeline = MapstructUtils.convert(bo, MqPipeline.class);
        if (StrUtil.isBlank(pipeline.getStatus())) {
            // 未显式指定启用状态时按「停用」创建：新建管道多半还要与节点侧确认 Topic，
            // 默认启用可能造成第二条同业务管道抢消费
            pipeline.setStatus(DictEnableStatus.DISABLED.getValue());
        }
        mqPipelineDao.insert(pipeline);
        return pipeline.getId();
    }

    /**
     * 修改管道
     * <p>
     * 表单可能只带部分字段，做唯一性校验前先把库里的消费组回填到表单，
     * 否则校验拿到 null 会漏判「消费组已被占用」。
     *
     * @param bo 管道表单
     * @return 影响行数
     */
    @Override
    public int update(MqPipelineBo bo) {
        requirePipeline(bo.getId());
        // 修改时同样可能不带消费组等字段，先取库里的值补上，避免唯一性校验拿到 null 而漏判；
        // 未传的字段不会进 UPDATE，只是校验用
        MqPipeline exist = mqPipelineDao.getById(bo.getId());
        if (exist != null && StrUtil.isBlank(bo.getConsumerGroup())) {
            bo.setConsumerGroup(exist.getConsumerGroup());
        }
        normalizeBizType(bo);
        validateUnique(bo, bo.getId());
        return mqPipelineDao.updateById(MapstructUtils.convert(bo, MqPipeline.class));
    }

    /**
     * 业务类型归一：把「图片识别」（码值 2）改成「抽帧任务」（码值 1）。
     * <p>
     * 抽帧与识别由采集面的同一个消费者在一次任务里完成，不存在单独的识别任务；
     * 页面下拉已不提供该选项，但编辑表单、接口调用仍可能带 2 进来，统一在此收敛。
     *
     * @param bo 管道表单
     */
    private void normalizeBizType(MqPipelineBo bo) {
        if (MqBizTypeEnum.IMAGE_RECOGNIZE.getCode().equals(bo.getBizType())) {
            bo.setBizType(MqBizTypeEnum.FRAME_TASK.getCode());
        }
    }

    /**
     * 补齐页面不再维护的字段。
     * <p>
     * 消费组按「实际 Topic + -group」派生：两侧（控制面消费回写、节点侧消费任务）
     * 都按 Topic 唯一定位消费组，一 Topic 一组的命名规则可以避免运维手填撞名。
     * 其余四项取表默认值，与 b_mq_pipeline 的列默认保持一致。
     *
     * @param bo 管道表单
     */
    private void applyDefaults(MqPipelineBo bo) {
        normalizeBizType(bo);
        if (StrUtil.isBlank(bo.getConsumerGroup())) {
            bo.setConsumerGroup(KFTopicUtil.resolve(bo.getTopicName()) + "-group");
        }
        if (bo.getRetryMax() == null) {
            bo.setRetryMax(3);
        }
        if (bo.getRetryIntervalSeconds() == null) {
            bo.setRetryIntervalSeconds(30);
        }
        if (StrUtil.isBlank(bo.getOverLimitAction())) {
            // 1 = 标记失败并告警：失败本身就是需要人看的事件，静默丢弃没有意义
            bo.setOverLimitAction("1");
        }
        if (bo.getDispatchBatchSize() == null) {
            bo.setDispatchBatchSize(200);
        }
        if (bo.getMessageKeepDays() == null) {
            bo.setMessageKeepDays(7);
        }
    }

    /**
     * 批量删除管道
     * <p>
     * 先整批校验再删除：任一条处于启用状态就整批拒绝，
     * 因为启用中的管道节点侧仍在消费，删掉配置会让排查失去依据。
     *
     * @param ids 管道ID集合
     * @return 影响行数
     */
    @Override
    public int batchDelete(Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return 0;
        }
        ids.forEach(id -> {
            MqPipeline pipeline = requirePipeline(id);
            if (DictEnableStatus.ENABLE.getValue().equals(pipeline.getStatus())) {
                // 启用中的管道直接删掉，节点侧仍会在消费，排查时找不到配置，先停用再删
                throw ServiceException.of(StrUtil.format("管道「{}」正在启用中，请先停用再删除",
                    pipeline.getPipelineName()));
            }
        });
        return mqPipelineDao.deleteByIds(ids);
    }

    /**
     * 启停管道
     * <p>
     * 启用前重新做一次冲突校验：停用期间可能已有别的管道占用了同主题或同业务类型。
     *
     * @param id     管道ID
     * @param status 启用状态（字典 enable_status）
     * @return 影响行数
     */
    @Override
    public int changeStatus(Long id, String status) {
        if (DictEnableStatus.getByValue(status) == null) {
            throw ServiceException.of(StrUtil.format("启用状态取值非法：{}", status));
        }
        MqPipeline pipeline = requirePipeline(id);
        if (DictEnableStatus.ENABLE.getValue().equals(status)) {
            // 停用期间可能已有别的管道占了同 Topic / 同业务类型，启用前必须重新校验
            validateEnableConflict(pipeline.getTopicName(), pipeline.getBizType(), pipeline.getConsumerGroup(), id);
        }
        MqPipeline update = new MqPipeline();
        update.setId(id);
        update.setStatus(status);
        return mqPipelineDao.updateById(update);
    }

    /**
     * 导出用列表（不分页，回填口径与分页一致）
     *
     * @param bo 查询参数
     * @return 管道列表
     */
    @Override
    public List<MqPipelineVo> listForExport(MqPipelineQueryBo bo) {
        List<MqPipelineVo> list = MapstructUtils.convert(mqPipelineDao.list(mqPipelineDao.buildQueryWrapper(bo)),
            MqPipelineVo.class);
        fillDerived(list);
        return list;
    }

    /**
     * 取某业务类型的启用管道（生产消息时定位主题用）
     *
     * @param bizType 业务类型编码
     * @return 启用管道，没有返回 null
     */
    @Override
    public MqPipeline getEnabledByBizType(String bizType) {
        return mqPipelineDao.getEnabledByBizType(bizType);
    }

    /**
     * 取全部启用管道（补投、积压采样按管道遍历）
     *
     * @return 启用管道列表
     */
    @Override
    public List<MqPipeline> listEnabled() {
        return mqPipelineDao.listEnabled();
    }

    /**
     * 按主键取管道实体（消费侧取重试配置用，不过滤启用状态）
     *
     * @param id 管道ID
     * @return 管道实体，id 为空或不存在返回 null
     */
    @Override
    public MqPipeline getById(Long id) {
        return id == null ? null : mqPipelineDao.getById(id);
    }

    /**
     * 唯一性校验：管道名全局唯一；Topic、业务类型、消费组只在「启用」时才要求唯一。
     *
     * @param bo        管道表单
     * @param excludeId 修改时排除自身，新增传 null
     */
    private void validateUnique(MqPipelineBo bo, Long excludeId) {
        if (mqPipelineDao.existsName(bo.getPipelineName(), excludeId)) {
            throw ServiceException.of(StrUtil.format("管道名称「{}」已存在，请换一个名称", bo.getPipelineName()));
        }
        // 只有启用中的管道才占用 Topic / 业务类型 / 消费组；停用管道可以复用配置用于灰度切换
        if (!DictEnableStatus.ENABLE.getValue().equals(bo.getStatus())) {
            return;
        }
        validateEnableConflict(bo.getTopicName(), bo.getBizType(), bo.getConsumerGroup(), excludeId);
    }

    /**
     * 校验「启用态」三条唯一约束。
     *
     * @param topicName     主题
     * @param bizType       业务类型
     * @param consumerGroup 消费组
     * @param excludeId     排除的管道ID
     */
    private void validateEnableConflict(String topicName, String bizType, String consumerGroup, Long excludeId) {
        if (mqPipelineDao.existsEnabledTopic(topicName, excludeId)) {
            throw ServiceException.of(StrUtil.format(
                "Topic「{}」已经有一条启用中的管道，同一 Topic 只允许一条启用管道", topicName));
        }
        if (mqPipelineDao.existsEnabledBizType(bizType, excludeId)) {
            throw ServiceException.of(StrUtil.format(
                "业务类型「{}」已经有一条启用中的管道，一个业务类型只允许一条启用管道", MqBizTypeEnum.labelOf(bizType)));
        }
        if (mqPipelineDao.existsConsumerGroup(consumerGroup, excludeId)) {
            throw ServiceException.of(StrUtil.format(
                "消费组「{}」已被其它管道使用，同一条消息不能被重复消费", consumerGroup));
        }
    }

    /**
     * 批量回填展示字段。
     *
     * @param records 管道视图列表
     */
    private void fillDerived(List<MqPipelineVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        // 分组与用户都按「一次查询、全页复用」回填，避免每行一次远程调用
        Map<Long, String> groupNames = loadNodeGroupNames();
        Map<Long, String> receiverNames = loadReceiverNames(records);
        records.forEach(vo -> fillDerived(vo, groupNames, receiverNames));
    }

    /**
     * 回填单行的业务类型名、启用状态名、节点分组名、接收人姓名与积压状态
     *
     * @param vo             管道视图
     * @param groupNames     分组ID -> 分组名
     * @param receiverNames  用户ID -> 姓名
     */
    private void fillDerived(MqPipelineVo vo, Map<Long, String> groupNames, Map<Long, String> receiverNames) {
        vo.setBizTypeName(MqBizTypeEnum.labelOf(vo.getBizType()));
        DictEnableStatus status = DictEnableStatus.getByValue(vo.getStatus());
        vo.setStatusName(status == null ? vo.getStatus() : status.getLabel());
        vo.setNodeGroupNames(joinNames(parseIds(vo.getNodeGroupIds()), groupNames));
        vo.setWarnReceiverNames(joinNames(parseIds(vo.getWarnReceiverIds()), receiverNames));
        long pending = nvl(mqMessageDao.countPending(vo.getId()));
        vo.setPendingCount(pending);
        // 列表页只按阈值区分「正常/积压」；「阻塞」要结合消费窗口判断，只在监控页的排队状态里给出
        long threshold = vo.getLagWarnThreshold() == null ? Long.MAX_VALUE : vo.getLagWarnThreshold();
        vo.setLagState(pending >= threshold ? MqLagStateEnum.LAGGING.getCode() : MqLagStateEnum.NORMAL.getCode());
    }

    /**
     * 取节点分组名称表（两棵树，只取一层子节点）。
     *
     * @return 分组ID -> 名称
     */
    private Map<Long, String> loadNodeGroupNames() {
        Map<Long, String> names = new HashMap<>();
        try {
            List<NodeGroupVo> roots = frameNodeService.listGroups();
            if (roots == null) {
                return names;
            }
            roots.forEach(root -> {
                names.put(root.getId(), root.getGroupName());
                if (root.getChildren() != null) {
                    root.getChildren().forEach(child -> names.put(child.getId(), child.getGroupName()));
                }
            });
        } catch (Exception e) {
            // 名称只是展示信息，查不到时退化为显示ID，不能因此让管道列表打不开
            log.warn("节点分组名称回填失败，降级为按ID展示", e);
        }
        return names;
    }

    /**
     * 取预警接收人姓名表。
     *
     * @param records 当前页数据
     * @return 用户ID -> 姓名
     */
    private Map<Long, String> loadReceiverNames(List<MqPipelineVo> records) {
        List<Long> userIds = records.stream()
            .flatMap(vo -> parseIds(vo.getWarnReceiverIds()).stream())
            .distinct()
            .collect(Collectors.toList());
        Map<Long, String> names = new HashMap<>();
        if (CollUtil.isEmpty(userIds)) {
            return names;
        }
        try {
            // deptId 传 null：框架的 eq 会跳过空值，等于不按部门过滤，与「选人组件」的语义一致
            List<SysUserVo> users = sysUserService.listUsersByIdsAndDeptId(userIds, null);
            if (users != null) {
                users.forEach(user -> names.put(user.getUserId(),
                    StrUtil.blankToDefault(user.getNickName(), user.getUserName())));
            }
        } catch (Exception e) {
            log.warn("预警接收人姓名回填失败，降级为按ID展示", e);
        }
        return names;
    }

    /**
     * 把若干ID翻译成「、」分隔的名称串，查不到名称的回落成 ID 本身
     *
     * @param ids   ID列表
     * @param names ID -> 名称
     * @return 名称串，ID 为空返回 null
     */
    private String joinNames(List<Long> ids, Map<Long, String> names) {
        if (CollUtil.isEmpty(ids)) {
            return null;
        }
        return ids.stream()
            .map(id -> StrUtil.blankToDefault(names.get(id), String.valueOf(id)))
            .collect(Collectors.joining("、"));
    }

    /**
     * 解析逗号分隔的ID串，非法项直接丢弃（配置串是人工填的，不能因为一个错别字让整页报错）。
     *
     * @param csv 逗号分隔串
     * @return ID列表
     */
    private List<Long> parseIds(String csv) {
        List<Long> ids = new ArrayList<>();
        if (StrUtil.isBlank(csv)) {
            return ids;
        }
        for (String item : StrUtil.splitTrim(csv, ',')) {
            try {
                ids.add(Long.valueOf(item));
            } catch (NumberFormatException e) {
                log.warn("管道配置里的ID「{}」不是合法数字，已忽略", item, e);
            }
        }
        return ids;
    }

    /**
     * 按主键取管道，取不到直接失败
     *
     * @param id 管道ID
     * @return 管道实体
     */
    private MqPipeline requirePipeline(Long id) {
        if (id == null) {
            throw ServiceException.of("管道ID不能为空");
        }
        MqPipeline pipeline = mqPipelineDao.getById(id);
        if (pipeline == null) {
            throw ServiceException.of("消费管道不存在或已被删除");
        }
        return pipeline;
    }

    /**
     * 空值按 0 处理
     *
     * @param value 计数值
     * @return 非空值
     */
    private static long nvl(Long value) {
        return value == null ? 0L : value;
    }
}
