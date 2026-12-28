package plus.ruoyi.business.mq.domain.bo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

/**
 * 消息消费管道查询对象。
 * <p>
 * 页面查询栏只有「业务类型 / 启用状态」两个下拉，外加一个关键字搜索框（继承自 BaseEntity 的 searchValue），
 * 关键字在 DAO 层同时匹配管道名、Topic 与消费组。
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MqPipelineQueryBo extends BaseEntity {

    /** 业务类型(字典 mq_biz_type) */
    private String bizType;

    /** 启用状态(字典 sys_enable_status) */
    private String status;
}
