package plus.ruoyi.business.duty.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.duty.dao.IDutyAreaDao;
import plus.ruoyi.business.duty.domain.DutyArea;
import plus.ruoyi.business.duty.domain.bo.DutyAreaBo;
import plus.ruoyi.business.duty.mapper.DutyAreaMapper;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Map;

/**
 * 值班区域数据访问实现
 *
 * @author panchuang
 */
@Repository
public class DutyAreaDaoImpl extends BaseDaoImpl<DutyAreaMapper, DutyArea> implements IDutyAreaDao {

    /**
     * 根据业务对象构建值班区域查询条件。
     *
     * @param bo 查询参数，允许各字段为空
     * @return 值班区域查询条件
     */
    @Override
    public PlusLambdaQuery<DutyArea> buildQueryWrapper(DutyAreaBo bo) {
        Map<String, Object> params = bo.getParams();
        PlusLambdaQuery<DutyArea> lqw = PlusLambdaQuery.of();
        lqw.eq(DutyArea::getId, bo.getId());
        lqw.like(DutyArea::getAreaName, bo.getAreaName());
        lqw.eq(DutyArea::getAreaStatus, bo.getAreaStatus());
        lqw.between(DutyArea::getCreateTime, params.get("beginCreateTime"), params.get("endCreateTime"));

        String searchValue = bo.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.and(w -> w
                .like(DutyArea::getAreaName, searchValue)
                .or().like(DutyArea::getRemark, searchValue)
            );
        }
        return lqw;
    }

    /**
     * 判断区域名称是否已经存在。
     *
     * @param areaName  区域名称
     * @param excludeId 修改时需要排除的主键，新增时传null
     * @return 存在返回true，否则返回false
     */
    @Override
    public boolean existsByAreaName(String areaName, Long excludeId) {
        PlusLambdaQuery<DutyArea> lqw = PlusLambdaQuery.of(DutyArea.class)
            .eq(DutyArea::getAreaName, areaName);
        if (excludeId != null) {
            lqw.ne(DutyArea::getId, excludeId);
        }
        return exists(lqw);
    }
}
