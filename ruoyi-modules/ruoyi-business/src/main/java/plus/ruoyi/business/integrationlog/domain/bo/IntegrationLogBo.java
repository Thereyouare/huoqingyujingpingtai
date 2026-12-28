package plus.ruoyi.business.integrationlog.domain.bo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

/**
 * 对接日志业务对象 b_integration_log（查询条件用）
 *
 * @author fire
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class IntegrationLogBo extends BaseEntity {

    /** 主键id */
    private Long id;

    /** 日志类型 */
    private String logType;

    /** 接口名称（模糊查询） */
    private String apiName;

    /** 请求方向(outbound调用方出站 inbound被调用方入站) */
    private String direction;

    /** 成功失败标识(0失败 1成功) */
    private String success;

    /** 业务关联键（模糊查询） */
    private String bizKey;
}
