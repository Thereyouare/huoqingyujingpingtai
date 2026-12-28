package plus.ruoyi.business.algorithmgateway.dao;

import plus.ruoyi.business.algorithmgateway.domain.AiAuthHeader;
import plus.ruoyi.common.mybatis.core.dao.IBaseDao;

import java.util.List;

/**
 * 算法鉴权请求头清单数据访问接口
 *
 */
public interface IAiAuthHeaderDao extends IBaseDao<AiAuthHeader> {

    /**
     * 按算法配置ID查询请求头清单（变量行 + 请求头行），按 order_no 升序
     *
     * @param configId 算法配置ID
     * @return 行清单，无数据返回空列表
     */
    List<AiAuthHeader> listByConfigId(Long configId);

    /**
     * 物理删除某算法配置下的全部请求头行（整批替换语义，见 8.3 唯一键含 is_deleted 的说明）
     *
     * @param configId 算法配置ID
     * @return 删除行数
     */
    int deletePhysicalByConfigId(Long configId);
}
