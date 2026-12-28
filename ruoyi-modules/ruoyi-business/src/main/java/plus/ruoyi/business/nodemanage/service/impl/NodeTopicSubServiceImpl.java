package plus.ruoyi.business.nodemanage.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.mq.dao.IMqPipelineDao;
import plus.ruoyi.business.mq.domain.MqPipeline;
import plus.ruoyi.business.mq.enums.MqBizTypeEnum;
import plus.ruoyi.business.nodemanage.dao.INodeTopicSubDao;
import plus.ruoyi.business.nodemanage.domain.FrameNode;
import plus.ruoyi.business.nodemanage.domain.NodeTopicSub;
import plus.ruoyi.business.nodemanage.domain.vo.NodeTopicOptionVo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeTopicSubVo;
import plus.ruoyi.business.nodemanage.enums.NodeTopicStateEnum;
import plus.ruoyi.business.nodemanage.service.INodeTopicSubService;
import plus.ruoyi.common.core.utils.DateUtils;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.kafka.util.KFTopicUtil;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 节点订阅关系服务实现
 * <p>
 * 回答的是「这个节点在消费哪些主题、消费得健不健康」：一条记录对应「一个节点 + 一个主题」，
 * 记着该主题的位点、积压量、最后消费时间。
 * <p>
 * 库里的期望订阅清单来自节点表的订阅主题字段（由节点页配置，并通过指令下发给执行端），
 * 位点与积压量来自队列服务端；两边拼起来才是节点详情上「订阅关系」这张表：
 * 只在配置里出现过但还没有位点的主题按正常展示，配置里已经去掉但库里还留着运行态的主题也照样列出，
 * 后者说明执行端还没清掉这条订阅，藏起来反而看不见问题。
 * 「订阅健康状态」是算出来的，不落库：库里存下来一定会过期。
 *
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NodeTopicSubServiceImpl implements INodeTopicSubService {

    private final INodeTopicSubDao nodeTopicSubDao;
    /**
     * 这里注入 DAO 而不是 IMqPipelineService：
     * MqPipelineServiceImpl → IFrameNodeService → INodeTopicSubService 已经是一条链，
     * 再从本类反向注入管道服务就会形成构造器循环，容器启动直接失败。
     */
    private final IMqPipelineDao mqPipelineDao;

    /** 超过这么久没消费就算「消费停滞」 */
    private static final long STALL_SECONDS = 5 * 60L;

    private static final long MILLIS_PER_SECOND = 1000L;

    /**
     * 查某节点已有位点的订阅记录，并逐行算出健康状态
     * <p>
     * 只读库里已经采到的记录，不会按节点配置补齐；要在页面上看「配置与运行态合并后」的完整表，
     * 用 listWithConfig。
     *
     * @param nodeId 节点主键
     * @return 订阅记录，按主题
     */
    @Override
    public List<NodeTopicSubVo> listByNode(Long nodeId) {
        if (nodeId == null) {
            return List.of();
        }
        Date now = DateUtils.getNowDate();
        return nodeTopicSubDao.listByNode(nodeId).stream().map(item -> {
            NodeTopicSubVo vo = MapstructUtils.convert(item, NodeTopicSubVo.class);
            if (vo == null) {
                return null;
            }
            String state = resolveState(item, now);
            vo.setTopicState(state);
            vo.setTopicStateName(NodeTopicStateEnum.labelOf(state));
            return vo;
        }).filter(java.util.Objects::nonNull).toList();
    }

    /**
     * 合并「节点配置的订阅清单」与「已采到的运行态」，得到页面要展示的完整订阅表
     * <p>
     * 三种行：
     * <ul>
     *   <li>配置里有、库里有 → 用库里的运行态；</li>
     *   <li>配置里有、库里没有 → 补一行正常状态，表示已订阅但还没采到位点；</li>
     *   <li>配置里没有、库里有 → 原样追加，表示这条订阅还没被执行端清掉。</li>
     * </ul>
     *
     * @param node 节点
     * @return 订阅表行
     */
    @Override
    public List<NodeTopicSubVo> listWithConfig(FrameNode node) {
        if (node == null || node.getId() == null) {
            return List.of();
        }
        // 运行态按主题建索引：一个节点同一个主题只会有一行
        Map<String, NodeTopicSubVo> runtime = new LinkedHashMap<>();
        for (NodeTopicSubVo item : listByNode(node.getId())) {
            if (item.getTopicName() != null) {
                runtime.putIfAbsent(item.getTopicName(), item);
            }
        }
        List<NodeTopicSubVo> result = new ArrayList<>();
        for (String topic : splitTopics(node.getSubscribeTopics())) {
            NodeTopicSubVo hit = runtime.remove(topic);
            if (hit != null) {
                result.add(hit);
                continue;
            }
            // 有配置、还没有位点：位点采集落地后由采集任务补上，现在按「正常」展示，不要显示空表
            NodeTopicSubVo vo = new NodeTopicSubVo();
            vo.setNodeId(node.getId());
            vo.setTopicName(topic);
            vo.setConsumerGroup(node.getConsumerGroup());
            vo.setTopicState(NodeTopicStateEnum.OK.getCode());
            vo.setTopicStateName(NodeTopicStateEnum.labelOf(NodeTopicStateEnum.OK.getCode()));
            result.add(vo);
        }
        // 配置里已经去掉、但库里还留着运行态的主题：说明历史订阅还没清掉，照样列出来让人看见
        result.addAll(runtime.values());
        return result;
    }

    /**
     * 拆分订阅清单（页面按逗号串保存，容忍中英文逗号、分号与空白）
     *
     * @param topics 订阅清单原文
     * @return 主题名列表，去重并按出现顺序排列
     */
    private List<String> splitTopics(String topics) {
        List<String> result = new ArrayList<>();
        if (topics == null || topics.isBlank()) {
            return result;
        }
        for (String item : topics.split("[,，;；\\s]+")) {
            String topic = item.trim();
            if (!topic.isEmpty() && !result.contains(topic)) {
                result.add(topic);
            }
        }
        return result;
    }

    /**
     * 节点订阅主题的可选项
     * <p>
     * 只列「抽帧任务」类管道：节点只消费下发任务，回写管道是控制面自己消费的，
     * 列出来只会让人误选。主题名给出配置里保存的短名（带环境前缀前的形式），
     * 同时附上解析后的完整主题名，便于运维对照集群上的实际主题。
     *
     * @return 可选项
     */
    @Override
    public List<NodeTopicOptionVo> listTopicOptions() {
        List<NodeTopicOptionVo> options = new ArrayList<>();
        for (MqPipeline pipeline : mqPipelineDao.listEnabled()) {
            // 节点只消费「抽帧任务」：回写管道是控制面自己消费的，列出来只会让人误选
            if (!MqBizTypeEnum.FRAME_TASK.getCode().equals(pipeline.getBizType())) {
                continue;
            }
            String shortName = pipeline.getTopicName();
            if (shortName == null || shortName.isEmpty()) {
                continue;
            }
            NodeTopicOptionVo vo = new NodeTopicOptionVo();
            vo.setShortName(shortName);
            vo.setTopicName(KFTopicUtil.resolve(shortName));
            vo.setPipelineName(pipeline.getPipelineName());
            vo.setBizType(pipeline.getBizType());
            vo.setBizTypeName(MqBizTypeEnum.labelOf(pipeline.getBizType()));
            vo.setConsumerGroup(pipeline.getConsumerGroup());
            options.add(vo);
        }
        return options;
    }

    /**
     * 执行一轮订阅位点采集
     * <p>
     * 位点本应从队列服务端拉取并写入订阅记录，当前没有接上采集动作，因此固定返回 0，
     * 页面按「没有位点数据」展示。不生成占位数据：页面上一条假位点比空表更容易误导排障。
     *
     * @return 本轮写入的订阅记录数
     */
    @Override
    public int collect() {
        log.debug("订阅位点采集未启用，本轮不写入订阅位点");
        return 0;
    }

    /**
     * 算订阅健康状态
     * <p>
     * 判定优先级：
     * <ul>
     *   <li>没有主题名 → 未订阅；</li>
     *   <li>从未采到积压量 → 正常（位点采集没跑过，不能据此判停滞）；</li>
     *   <li>从未消费但有积压量 → 积压为 0 算正常，否则算停滞；</li>
     *   <li>超过停滞阈值没消费 → 停滞；</li>
     *   <li>有积压但仍在消费 → 积压增长中；</li>
     *   <li>其余 → 正常。</li>
     * </ul>
     *
     * @param item 订阅记录
     * @param now  当前时间
     * @return 状态编码
     */
    private String resolveState(NodeTopicSub item, Date now) {
        if (item.getTopicName() == null) {
            return NodeTopicStateEnum.UNSUBSCRIBED.getCode();
        }
        if (item.getLastConsumeTime() == null) {
            // 还没采到积压量就说明位点采集没跑过，不能判成「消费停滞」
            if (item.getBacklogCount() == null) {
                return NodeTopicStateEnum.OK.getCode();
            }
            // 有订阅、有积压量、却从来没消费过
            return Long.valueOf(0).equals(item.getBacklogCount())
                ? NodeTopicStateEnum.OK.getCode()
                : NodeTopicStateEnum.STALLED.getCode();
        }
        long silence = (now.getTime() - item.getLastConsumeTime().getTime()) / MILLIS_PER_SECOND;
        if (silence > STALL_SECONDS) {
            return NodeTopicStateEnum.STALLED.getCode();
        }
        if (item.getBacklogCount() != null && item.getBacklogCount() > 0) {
            return NodeTopicStateEnum.GROWING.getCode();
        }
        return NodeTopicStateEnum.OK.getCode();
    }
}
