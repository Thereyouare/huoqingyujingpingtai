package plus.ruoyi.business.duty.domain.bo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import plus.ruoyi.common.mybatis.core.domain.BaseEntity;

import java.time.LocalDate;

/**
 * 值班记录查询业务对象
 *
 * @author panchuang
 * @date 2026-09-14
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DutyRecordBo extends BaseEntity {

    /**
     * 值班日期-开始(含)
     */
    private LocalDate beginDutyDate;

    /**
     * 值班日期-结束(含)
     */
    private LocalDate endDutyDate;

    /**
     * 值班区域id
     */
    private Long areaId;

    /**
     * 值班人员姓名（模糊匹配主/备值班人员）
     */
    private String userName;
}
