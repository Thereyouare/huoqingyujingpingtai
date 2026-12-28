package plus.ruoyi.business.mq.service.impl;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.mq.dao.IMqActionLogDao;
import plus.ruoyi.business.mq.domain.MqActionLog;
import plus.ruoyi.business.mq.domain.MqMessage;
import plus.ruoyi.business.mq.domain.vo.MqActionLogVo;
import plus.ruoyi.business.mq.enums.MqMessageActionEnum;
import plus.ruoyi.business.mq.enums.MqOffsetResultEnum;
import plus.ruoyi.business.mq.service.IMqActionLogService;
import plus.ruoyi.business.mq.support.MqDefinition;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.satoken.utils.LoginHelper;

import java.util.Date;

/**
 * 消息处置留痕服务实现。
 * <p>
 * 留痕只增不改：一条消息的重投/取消记录按时间倒序展示，形成可追溯的处置链路。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MqActionLogServiceImpl implements IMqActionLogService {

    /** 无登录态（定时任务、消息重投）时的操作人占位 */
    private static final String SYSTEM_OPERATOR = "系统";

    private final IMqActionLogDao mqActionLogDao;

    /**
     * 写一条处置留痕（重投、取消、标记失败等人工动作都走这里）
     * <p>
     * 参数缺失只警告不抛异常：留痕是旁路，不能因为它把已经生效的处置动作判成失败。
     * 描述与失败详情按列宽截断，避免超长导致整条留痕插入失败。
     *
     * @param message        被处置的消息
     * @param actionType     动作类型
     * @param transitionDesc 状态迁移描述（如「待消费 → 待重试」）
     * @param reason         操作原因
     * @param resultStatus   动作结果
     * @param failDetail     失败详情，可为空
     */
    @Override
    public void record(MqMessage message, MqMessageActionEnum actionType, String transitionDesc, String reason,
        MqOffsetResultEnum resultStatus, String failDetail) {
        if (message == null || actionType == null || resultStatus == null) {
            log.warn("处置留痕参数不完整，跳过写入：msgId={}, actionType={}", message == null ? null : message.getId(),
                actionType);
            return;
        }
        MqActionLog actionLog = new MqActionLog();
        actionLog.setMsgId(message.getId());
        actionLog.setPipelineId(message.getPipelineId());
        actionLog.setActionType(actionType.getCode());
        // 描述列只有 200 CHAR，长描述会撑爆列；这里统一截断，避免一条留痕写不进去连带处置失败
        actionLog.setTransitionDesc(StrUtil.subPre(transitionDesc, 200));
        actionLog.setReason(reason);
        actionLog.setResultStatus(resultStatus.getCode());
        actionLog.setFailDetail(StrUtil.subPre(failDetail, MqDefinition.FAIL_DETAIL_LENGTH));
        actionLog.setApplyUserId(LoginHelper.getUserId());
        actionLog.setApplyUserName(StrUtil.blankToDefault(LoginHelper.getUserName(), SYSTEM_OPERATOR));
        actionLog.setCreateTime(new Date());
        mqActionLogDao.insert(actionLog);
    }

    /**
     * 分页查询某条消息的处置留痕
     *
     * @param msgId     消息主键
     * @param pageQuery 分页参数
     * @return 分页结果（按操作时间倒序，最近一次处置在前）
     */
    @Override
    public PageResult<MqActionLogVo> page(Long msgId, PageQuery pageQuery) {
        PageResult<MqActionLogVo> result = mqActionLogDao.page(mqActionLogDao.buildQueryWrapper(msgId), pageQuery)
            .convert(MqActionLogVo.class);
        result.getRecords().forEach(this::fillDerived);
        return result;
    }

    /**
     * 回填枚举名称，避免前端自己维护一套码表。
     *
     * @param vo 留痕视图
     */
    private void fillDerived(MqActionLogVo vo) {
        vo.setActionName(MqMessageActionEnum.labelOf(vo.getActionType()));
        vo.setResultName(MqOffsetResultEnum.labelOf(vo.getResultStatus()));
    }
}
