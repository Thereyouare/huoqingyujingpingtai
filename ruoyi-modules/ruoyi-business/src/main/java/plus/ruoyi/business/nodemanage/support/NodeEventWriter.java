package plus.ruoyi.business.nodemanage.support;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import plus.ruoyi.business.nodemanage.constant.NodeConstants;
import plus.ruoyi.business.nodemanage.dao.INodeEventDao;
import plus.ruoyi.business.nodemanage.domain.FrameNode;
import plus.ruoyi.business.nodemanage.domain.NodeEvent;
import plus.ruoyi.business.nodemanage.enums.NodeEventTypeEnum;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.satoken.utils.LoginHelper;

import java.util.Date;

/**
 * 节点事件写入器
 * <p>
 * 节点页上的「运行日志」由本类写入：注册、上下线、启停、指令下发与失败、熔断与恢复都记一条。
 * 事件是排查「这台机器什么时候变成这样」的唯一依据，因此只追加、不修改、不删除。
 * <p>
 * 操作人区分来源：人工操作取当前登录人，心跳、判定这类后台动作固定记「系统」，
 * 避免把机器行为记成人干的。
 *
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NodeEventWriter {

    private final INodeEventDao nodeEventDao;

    /**
     * 记录一条人工事件（操作人取当前登录用户，无登录态时记「系统」）
     *
     * @param node    节点（可空，订阅变更也记节点）
     * @param type    事件类型
     * @param level   级别：1提示 2重要 3严重
     * @param content 事件内容
     * @return 事件ID
     */
    public Long record(FrameNode node, NodeEventTypeEnum type, String level, String content) {
        return write(node, type, level, content, currentOperatorName());
    }

    /**
     * 记录一条系统事件（操作人固定为「系统」，用于心跳、判定这类后台动作）
     *
     * @param node    节点
     * @param type    事件类型
     * @param level   级别
     * @param content 事件内容
     * @return 事件ID
     */
    public Long recordSystem(FrameNode node, NodeEventTypeEnum type, String level, String content) {
        return write(node, type, level, content, NodeConstants.SYSTEM_OPERATOR_NAME);
    }

    /**
     * 落库一条事件
     * <p>
     * 内容截到 500 字：事件内容可能拼接了执行端返回的报文，不加限制会被一段长文本撑爆列宽。
     * 节点为空时仍写一条无节点归属的事件，用于记录与具体节点无关的指令结果。
     *
     * @param node     节点
     * @param type     事件类型
     * @param level    级别
     * @param content  事件内容
     * @param operator 操作人
     * @return 事件ID
     */
    private Long write(FrameNode node, NodeEventTypeEnum type, String level, String content, String operator) {
        NodeEvent event = new NodeEvent();
        if (node != null) {
            event.setNodeId(node.getId());
            event.setNodeCode(node.getNodeCode());
        }
        event.setEventType(type.getCode());
        event.setEventLevel(level);
        event.setEventContent(StringUtils.substring(content, 0, 500));
        event.setOperatorName(operator);
        event.setCreateTime(new Date());
        nodeEventDao.insert(event);
        return event.getId();
    }

    /**
     * 取当前登录人名称
     * <p>
     * 取不到时按「系统」记，而不是把事件丢掉：
     * 事件本身比操作人更重要，丢了事件就查不出节点发生过什么。
     *
     * @return 登录人名称，无登录态返回「系统」
     */
    private String currentOperatorName() {
        try {
            String userName = LoginHelper.getUserName();
            return StringUtils.isBlank(userName) ? NodeConstants.SYSTEM_OPERATOR_NAME : userName;
        } catch (Exception e) {
            // 无登录态（定时任务、心跳等场景）不是错误，记为系统操作；
            // 但 Exception 也可能来自 SaToken 组件异常，打出堆栈才能区分这两种情况
            log.warn("读取当前登录用户失败，按系统操作记录", e);
            return NodeConstants.SYSTEM_OPERATOR_NAME;
        }
    }
}
