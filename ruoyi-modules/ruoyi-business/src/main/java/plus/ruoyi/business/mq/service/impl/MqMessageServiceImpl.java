package plus.ruoyi.business.mq.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.device.dao.IDeviceInfoDao;
import plus.ruoyi.business.device.domain.DeviceInfo;
import plus.ruoyi.business.mq.dao.IMqMessageDao;
import plus.ruoyi.business.nodemanage.dao.IFrameNodeDao;
import plus.ruoyi.business.nodemanage.domain.FrameNode;
import plus.ruoyi.business.mq.domain.MqMessage;
import plus.ruoyi.business.mq.domain.MqPipeline;
import plus.ruoyi.business.mq.domain.bo.MqMessageBo;
import plus.ruoyi.business.mq.domain.vo.MqMessageDetailVo;
import plus.ruoyi.business.mq.domain.vo.MqMessageVo;
import plus.ruoyi.business.mq.enums.MqBizTypeEnum;
import plus.ruoyi.business.mq.enums.MqFailReasonEnum;
import plus.ruoyi.business.mq.enums.MqMessageActionEnum;
import plus.ruoyi.business.mq.enums.MqMessageStatusEnum;
import plus.ruoyi.business.mq.enums.MqOffsetResultEnum;
import plus.ruoyi.business.mq.service.IMqActionLogService;
import plus.ruoyi.business.mq.service.IMqMessageService;
import plus.ruoyi.business.mq.support.MqDefinition;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.DateUtils;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 消息主表服务实现。
 * <p>
 * 两条硬规则：
 * 1) 列表与导出永不查 payload（longtext 一页几十行就会把大报文读进内存）；
 * 2) 重投/取消不立即投递，只改库状态，由下一轮调度统一补投——立刻投递会让「处置」变成一个同步的、可能失败的远程动作。
 * <p>
 * 状态流转全部用「带前置状态的条件更新」实现：更新到 0 行即表示别人先处理过，
 * 由调用方据此判定幂等，而不是先查再改（先查再改在并发下会出现两个消费者同时拿到同一条消息）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MqMessageServiceImpl implements IMqMessageService {

    /** 消息明细单次查询的最大跨度（天）：按生产时间扫描，跨度过大时会走全表，超过就要求缩小范围 */
    private static final int MAX_QUERY_SPAN_DAYS = 7;

    /** 处置原因的长度区间（字） */
    private static final int REASON_MIN_LENGTH = 10;
    private static final int REASON_MAX_LENGTH = 512;

    /** 详情弹窗里回显的留痕条数上限，足够覆盖一条消息的全部处置历史 */
    private static final int ACTION_LOG_LIMIT = 200;

    private final IMqMessageDao mqMessageDao;
    private final IMqActionLogService mqActionLogService;
    private final IDeviceInfoDao deviceInfoDao;
    private final IFrameNodeDao frameNodeDao;

    /**
     * 生产入库：按管道快照落一条待消费消息
     * <p>
     * 管道名、主题、消费组都复制到消息行上（快照），管道后续被改动或删除也不影响这条消息的归属与排查。
     * 报文体积按 UTF-8 字节数记录，便于对照队列的单条上限。
     *
     * @param pipeline   启用的管道
     * @param bizType    业务类型
     * @param msgKey     业务键，可为空
     * @param deviceCode 设备编码，可为空
     * @param payload    入库报文
     * @return 新消息主键
     */
    @Override
    public Long create(MqPipeline pipeline, MqBizTypeEnum bizType, String msgKey, String deviceCode, String payload) {
        MqMessage message = new MqMessage();
        message.setPipelineId(pipeline.getId());
        message.setPipelineName(pipeline.getPipelineName());
        message.setBizType(bizType.getCode());
        message.setTopicName(pipeline.getTopicName());
        message.setConsumerGroup(pipeline.getConsumerGroup());
        message.setMsgKey(msgKey);
        message.setDeviceCode(deviceCode);
        message.setPayload(payload);
        message.setPayloadPreview(StrUtil.subPre(payload, MqDefinition.PAYLOAD_PREVIEW_LENGTH));
        // 报文字节数按 UTF-8 算：中文报文按字符数算会低估体积，排查 MQ 上限问题时数值就失去意义
        message.setPayloadSize(payload == null ? 0 : payload.getBytes(StandardCharsets.UTF_8).length);
        message.setMsgStatus(MqMessageStatusEnum.PENDING.getCode());
        Date now = DateUtils.getNowDate();
        // 首投就是这次生产：投递成功与否都先记 1 次，后续补投再累加，避免「投了但计数为 0」的口径混乱
        message.setDispatchCount(1);
        message.setProduceTime(now);
        message.setLastDispatchTime(now);
        message.setRetryCount(0);
        message.setCreateTime(now);
        message.setUpdateTime(now);
        mqMessageDao.insert(message);
        return message.getId();
    }

    /**
     * 按主键取消息实体（含完整报文，只给消费链路用）
     *
     * @param id 消息主键
     * @return 消息实体，id 为空或不存在返回 null
     */
    @Override
    public MqMessage getById(Long id) {
        return id == null ? null : mqMessageDao.getById(id);
    }

    /**
     * 回填入库报文里的消息主键占位
     * <p>
     * 只更新报文相关的三列，不碰状态列：这条更新发生在投递之后，
     * 改状态会把刚投出去的消息打回待消费。
     *
     * @param id      消息主键
     * @param payload 已回填主键的报文
     * @return 影响行数
     */
    @Override
    public int patchMsgId(Long id, String payload) {
        if (id == null || payload == null) {
            return 0;
        }
        MqMessage update = new MqMessage();
        update.setId(id);
        update.setPayload(payload);
        update.setPayloadPreview(StrUtil.subPre(payload, MqDefinition.PAYLOAD_PREVIEW_LENGTH));
        update.setPayloadSize(payload.getBytes(StandardCharsets.UTF_8).length);
        update.setUpdateTime(DateUtils.getNowDate());
        // 只改报文三列：这条 UPDATE 发生在投递之后，不能碰 msg_status，否则会把「刚投出去」改成「待消费」
        return mqMessageDao.updateById(update);
    }

    /**
     * 领取消息（待消费 → 消费中）
     *
     * @param id 消息主键
     * @return true 表示本次抢到，消费方才有权执行业务
     */
    @Override
    public boolean markConsuming(Long id) {
        return id != null && mqMessageDao.markConsuming(id);
    }

    /**
     * 标记消费成功（消费中 → 已消费），同时记录消费完成时间
     *
     * @param id 消息主键
     * @return 影响行数
     */
    @Override
    public int markConsumed(Long id) {
        return id == null ? 0 : mqMessageDao.markConsumed(id);
    }

    /**
     * 标记最终失败（消费中 → 最终失败）
     * <p>
     * 详情在这里再截一次：调用方可能直接传异常信息，而列宽只有 500。
     *
     * @param id         消息主键
     * @param failReason 失败原因分类
     * @param failDetail 失败详情
     * @return 影响行数
     */
    @Override
    public int markFinalFailed(Long id, MqFailReasonEnum failReason, String failDetail) {
        if (id == null || failReason == null) {
            return 0;
        }
        // 再截一次：调用方可能传入未处理的长异常信息，列宽只有 500
        return mqMessageDao.markFinalFailed(id, failReason, StrUtil.subPre(failDetail, MqDefinition.FAIL_DETAIL_LENGTH));
    }

    /**
     * 标记待重试（消费中 → 待重试），写入下次重投时间与累计重试次数
     *
     * @param id            消息主键
     * @param failReason    失败原因分类
     * @param failDetail    失败详情
     * @param nextRetryTime 下次可重投时间
     * @param retryCount    已重试次数
     * @return 影响行数
     */
    @Override
    public int markRetryOrFail(Long id, MqFailReasonEnum failReason, String failDetail, Date nextRetryTime,
        int retryCount) {
        if (id == null || failReason == null) {
            return 0;
        }
        return mqMessageDao.markRetryOrFail(id, failReason,
            StrUtil.subPre(failDetail, MqDefinition.FAIL_DETAIL_LENGTH), nextRetryTime, retryCount);
    }

    /**
     * 分页查询消息明细（不含完整报文）
     * <p>
     * 必须带生产时间范围，跨度不超过 7 天：消息表按生产时间自增，放开范围等于全表扫描。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    @Override
    public PageResult<MqMessageVo> page(MqMessageBo bo, PageQuery pageQuery) {
        validateQueryRange(bo);
        PageResult<MqMessageVo> result = mqMessageDao.page(mqMessageDao.buildQueryWrapper(bo), pageQuery)
            .convert(MqMessageVo.class);
        fillDerived(result.getRecords());
        return result;
    }

    /**
     * 消息详情（含完整报文 + 最近 200 条处置留痕）
     *
     * @param id 消息主键
     * @return 详情视图
     */
    @Override
    public MqMessageDetailVo getDetail(Long id) {
        MqMessage message = requireMessage(id);
        MqMessageDetailVo detail = new MqMessageDetailVo();
        MqMessageVo vo = MapstructUtils.convert(message, MqMessageVo.class);
        if (vo != null) {
            fillDerived(List.of(vo));
        }
        detail.setMessage(vo);
        detail.setPayload(message.getPayload());
        // 留痕按时间倒序展示：排查时先看到「最近一次处置」，再往下看历史
        detail.setActions(mqActionLogService.page(id, new PageQuery(ACTION_LOG_LIMIT, 1)).getRecords());
        return detail;
    }

    /**
     * 单条重投：只有「最终失败」可重投，改回待消费后由下一轮调度投递
     * <p>
     * 不加事务：成功与失败两条分支都要留痕，而失败分支要抛业务异常，
     * 加事务会把留痕一起回滚，导致「点了重投但没生效」这件事查不到。
     *
     * @param id     消息主键
     * @param reason 重投原因（10~512 字，必填）
     * @return 影响行数
     */
    @Override
    public int replay(Long id, String reason) {
        String normalizedReason = validateReason(reason);
        MqMessage message = requireMessage(id);
        if (!MqMessageStatusEnum.FINAL_FAILED.getCode().equals(message.getMsgStatus())) {
            throw ServiceException.of(StrUtil.format("只有「最终失败」的消息才允许重投，当前状态是「{}」",
                MqMessageStatusEnum.labelOf(message.getMsgStatus())));
        }
        // 不加 @Transactional：留痕与状态更新各自提交，失败留痕不能因为抛异常被回滚（否则「谁重投没成功」查不到）
        int rows = mqMessageDao.replayOne(id);
        if (rows > 0) {
            mqActionLogService.record(message, MqMessageActionEnum.REPLAY, "最终失败 → 待消费（等待下一轮调度补投）",
                normalizedReason, MqOffsetResultEnum.SUCCESS, null);
            return rows;
        }
        mqActionLogService.record(message, MqMessageActionEnum.REPLAY, "最终失败 → 待消费（条件更新未命中）",
            normalizedReason, MqOffsetResultEnum.FAILED, "消息状态已被并发修改，重投未生效");
        throw ServiceException.of("消息状态已发生变化，请刷新后重试");
    }

    /**
     * 导出用列表（不分页，时间范围校验与分页一致）
     *
     * @param bo 查询条件
     * @return 消息列表
     */
    @Override
    public List<MqMessageVo> listForExport(MqMessageBo bo) {
        validateQueryRange(bo);
        List<MqMessageVo> list = MapstructUtils.convert(mqMessageDao.list(mqMessageDao.buildQueryWrapper(bo)),
            MqMessageVo.class);
        fillDerived(list);
        return list;
    }

    /**
     * 按主题统计未消费完的条数（节点订阅页展示积压用）
     *
     * @param topicName 主题短名
     * @return 未消费完条数，主题为空返回 0
     */
    @Override
    public long countPendingByTopic(String topicName) {
        return StrUtil.isBlank(topicName) ? 0L : mqMessageDao.countPendingByTopic(topicName);
    }

    /**
     * 按主题取最近一次消费完成时间
     *
     * @param topicName 主题短名
     * @return 最近消费完成时间，从未消费或主题为空返回 null
     */
    @Override
    public Date lastConsumeTimeByTopic(String topicName) {
        return StrUtil.isBlank(topicName) ? null : mqMessageDao.lastConsumeTimeByTopic(topicName);
    }

    /**
     * 查询时间范围校验。
     * <p>
     * 消息表按生产时间自增，不限定范围就等于全表扫描；跨度上限同时防止前端一次拉走几个月的明细。
     *
     * @param bo 查询条件
     */
    private void validateQueryRange(MqMessageBo bo) {
        if (bo == null || bo.getBeginTime() == null || bo.getEndTime() == null) {
            throw ServiceException.of("请选择生产时间范围后再查询");
        }
        if (bo.getBeginTime().after(bo.getEndTime())) {
            throw ServiceException.of("生产时间范围的开始时间不能晚于结束时间");
        }
        long spanMillis = bo.getEndTime().getTime() - bo.getBeginTime().getTime();
        if (spanMillis > MAX_QUERY_SPAN_DAYS * 24L * 60L * 60L * 1000L) {
            throw ServiceException.of("消息明细单次查询跨度不超过 7 天，请缩小时间范围");
        }
    }

    /**
     * 校验并规范化处置原因。
     *
     * @param reason 原始原因
     * @return 去除首尾空白后的原因
     */
    private String validateReason(String reason) {
        String normalized = StrUtil.trim(reason);
        int length = StrUtil.length(normalized);
        if (length < REASON_MIN_LENGTH || length > REASON_MAX_LENGTH) {
            throw ServiceException.of("处置原因需要 10~512 个字，请写清处置依据");
        }
        return normalized;
    }

    /**
     * 按主键取消息，取不到直接失败
     *
     * @param id 消息主键
     * @return 消息实体
     */
    private MqMessage requireMessage(Long id) {
        if (id == null) {
            throw ServiceException.of("消息ID不能为空");
        }
        MqMessage message = mqMessageDao.getById(id);
        if (message == null) {
            throw ServiceException.of("消息不存在或已被清理");
        }
        return message;
    }

    /**
     * 回填设备名称。
     * <p>
     * 设备档案属于设备模块，这里只做一次 in 查询把整页编码换成名称，
     * 不往设备模块加专用方法；查不到时留空，前端展示编码即可。
     *
     * @param records 消息视图列表
     */
    private void fillDerived(List<MqMessageVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<String> deviceCodes = records.stream()
            .map(MqMessageVo::getDeviceCode)
            .filter(StrUtil::isNotBlank)
            .distinct()
            .collect(Collectors.toList());
        if (CollUtil.isEmpty(deviceCodes)) {
            return;
        }
        Map<String, String> deviceNames = new HashMap<>();
        try {
            PlusLambdaQuery<DeviceInfo> lqw = PlusLambdaQuery.of();
            lqw.in(DeviceInfo::getDeviceId, deviceCodes);
            List<DeviceInfo> devices = deviceInfoDao.list(lqw);
            if (devices != null) {
                devices.forEach(device -> deviceNames.put(device.getDeviceId(), device.getDeviceName()));
            }
        } catch (Exception e) {
            // 设备档案查询失败不影响消息列表本身：日志留痕，页面降级显示编码
            log.warn("设备名称回填失败，降级为按编码展示", e);
        }
        records.forEach(vo -> vo.setDeviceName(deviceNames.get(vo.getDeviceCode())));
        fillConsumeNodeNames(records);
    }

    /**
     * 回填消费节点名称。
     * <p>
     * 消息行只存消费节点主键（1218 消息留痕 R1 口径，执行端认领时回填），
     * 名称是展示用的关联信息，一次 in 查询把整页主键换成名称；
     * 节点已删除的主键查不到名称，展示「-」；存量数据无主键时留空。
     *
     * @param records 消息视图列表
     */
    private void fillConsumeNodeNames(List<MqMessageVo> records) {
        List<Long> nodeIds = records.stream()
            .map(MqMessageVo::getConsumeNodeId)
            .filter(Objects::nonNull)
            .distinct()
            .collect(Collectors.toList());
        if (CollUtil.isEmpty(nodeIds)) {
            return;
        }
        Map<Long, String> nodeNames = new HashMap<>();
        try {
            List<FrameNode> nodes = frameNodeDao.listByIds(nodeIds);
            if (nodes != null) {
                nodes.forEach(node -> nodeNames.put(node.getId(), node.getNodeName()));
            }
        } catch (Exception e) {
            // 节点表查询失败不影响消息列表本身：日志留痕，页面降级展示主键
            log.warn("消费节点名称回填失败，降级为按主键展示", e);
        }
        records.forEach(vo -> {
            if (vo.getConsumeNodeId() != null) {
                vo.setConsumeNodeName(nodeNames.getOrDefault(vo.getConsumeNodeId(), "-"));
            }
        });
    }
}
