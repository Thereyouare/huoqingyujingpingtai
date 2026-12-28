package plus.ruoyi.business.mq.service;

import plus.ruoyi.business.mq.domain.MqMessage;
import plus.ruoyi.business.mq.domain.vo.MqActionLogVo;
import plus.ruoyi.business.mq.enums.MqMessageActionEnum;
import plus.ruoyi.business.mq.enums.MqOffsetResultEnum;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

/**
 * 消息处置留痕服务接口。
 * <p>
 * 处置无论成功失败都要留痕：失败留痕能解释「为什么点了重投却没生效」，
 * 否则运维只能看到状态没变，无法判断是并发冲突还是权限/配置问题。
 *
 */
public interface IMqActionLogService {

    /**
     * 写一条处置留痕。
     *
     * @param message        被处置的消息（提供 msgId 与 pipelineId）
     * @param actionType     动作类型
     * @param transitionDesc 状态流转描述
     * @param reason         处置原因
     * @param resultStatus   处置结果
     * @param failDetail     失败详情（成功时传 null）
     */
    void record(MqMessage message, MqMessageActionEnum actionType, String transitionDesc,
                String reason, MqOffsetResultEnum resultStatus, String failDetail);

    /**
     * 分页查询某条消息的处置留痕。
     *
     * @param msgId     消息ID
     * @param pageQuery 分页参数
     * @return 留痕分页数据
     */
    PageResult<MqActionLogVo> page(Long msgId, PageQuery pageQuery);
}
