package plus.ruoyi.business.mq.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import plus.ruoyi.business.mq.domain.MqMessage;

/**
 * 消息主表 Mapper。
 * <p>
 * 状态流转用条件更新（update ... where msg_status = 旧状态），因此不需要自定义 SQL：
 * 所有「领取 / 消费成功 / 置最终失败」都走 DAO 的 lambdaUpdate，避免手写 SQL 时漏掉租户与逻辑删除条件。
 *
 */
public interface MqMessageMapper extends BaseMapper<MqMessage> {
}
