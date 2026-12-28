package plus.ruoyi.business.duty.service;

import plus.ruoyi.business.duty.domain.bo.DutyAreaBindBo;
import plus.ruoyi.business.duty.domain.bo.DutyAreaBo;
import plus.ruoyi.business.duty.domain.vo.DutyAreaVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.Collection;
import java.util.List;

/**
 * 值班区域服务接口
 *
 * @author panchuang
 */
public interface IDutyAreaService {

    /**
     * 分页查询值班区域。
     *
     * @param bo        查询条件，字段均可为空
     * @param pageQuery 分页和排序参数
     * @return 值班区域分页数据，含绑定分组与设备统计
     */
    PageResult<DutyAreaVo> page(DutyAreaBo bo, PageQuery pageQuery);

    /**
     * 获取值班区域详细信息。
     *
     * @param id 区域主键
     * @return 区域详情（含绑定分组id集合），不存在时数据为null
     */
    DutyAreaVo get(Long id);

    /**
     * 查询全部值班区域列表（下拉选择用）。
     *
     * @return 全部区域列表
     */
    List<DutyAreaVo> list();

    /**
     * 新增值班区域。
     *
     * @param bo 区域信息
     * @return 新增区域主键，名称重复时返回业务错误
     */
    Long add(DutyAreaBo bo);

    /**
     * 修改值班区域。
     *
     * @param bo 区域信息，主键不能为空
     * @return 修改状态，区域不存在或名称重复时返回业务错误
     */
    int update(DutyAreaBo bo);

    /**
     * 批量删除值班区域，同时解除区域的分组绑定。
     *
     * @param ids 区域主键集合
     * @return 影响行数
     */
    int batchDelete(Collection<Long> ids);

    /**
     * 绑定设备分组（全量替换），一个设备分组只允许归属一个值班区域。
     *
     * @param bo 区域id和分组id集合
     * @return 实际绑定分组数量
     */
    int bindDeviceGroups(DutyAreaBindBo bo);

    /**
     * 修改区域状态（启用/禁用），禁用后该区域不参与告警路由。
     *
     * @param id         区域主键
     * @param areaStatus 目标状态(0禁用 1启用)
     * @return 影响行数
     */
    int changeStatus(Long id, Integer areaStatus);
}
