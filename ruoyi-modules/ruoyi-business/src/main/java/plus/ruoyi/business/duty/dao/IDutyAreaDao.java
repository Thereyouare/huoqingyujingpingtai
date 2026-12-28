package plus.ruoyi.business.duty.dao;

import plus.ruoyi.business.duty.domain.DutyArea;
import plus.ruoyi.business.duty.domain.bo.DutyAreaBo;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

/**
 * 值班区域DAO接口
 *
 * @author panchuang
 */
public interface IDutyAreaDao extends IBaseDao<DutyArea> {

    /**
     * 根据业务对象构建值班区域查询条件。
     *
     * @param bo 查询参数，允许各字段为空
     * @return 值班区域查询条件
     */
    PlusLambdaQuery<DutyArea> buildQueryWrapper(DutyAreaBo bo);

    /**
     * 判断区域名称是否已经存在。
     *
     * @param areaName  区域名称
     * @param excludeId 修改时需要排除的主键，新增时传null
     * @return 存在返回true，否则返回false
     */
    boolean existsByAreaName(String areaName, Long excludeId);
}
