package plus.ruoyi.business.algorithmgateway.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.algorithmgateway.dao.IAiAuthHeaderDao;
import plus.ruoyi.business.algorithmgateway.domain.AiAuthHeader;
import plus.ruoyi.business.algorithmgateway.mapper.AiAuthHeaderMapper;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.List;

/**
 * 算法鉴权请求头清单数据访问实现
 *
 */
@Repository
public class AiAuthHeaderDaoImpl extends BaseDaoImpl<AiAuthHeaderMapper, AiAuthHeader> implements IAiAuthHeaderDao {

    /**
     * 按算法配置ID查询请求头清单（变量行 + 请求头行），按 order_no 升序
     *
     * @param configId 算法配置ID
     * @return 行清单，无数据返回空列表
     */
    @Override
    public List<AiAuthHeader> listByConfigId(Long configId) {
        if (configId == null) {
            return List.of();
        }
        PlusLambdaQuery<AiAuthHeader> lqw = PlusLambdaQuery.of();
        lqw.eq(AiAuthHeader::getConfigId, configId);
        lqw.orderByAsc(AiAuthHeader::getOrderNo);
        return list(lqw);
    }

    /**
     * 物理删除某算法配置下的全部请求头行
     * <p>
     * 逻辑删会留下 is_deleted=1 的墓碑行，同名行第二次保存会撞唯一键
     * uk_ai_auth_header_name(config_id, name, is_deleted)，整批替换必须物理 DELETE。
     *
     * @param configId 算法配置ID
     * @return 删除行数
     */
    @Override
    public int deletePhysicalByConfigId(Long configId) {
        if (configId == null) {
            return 0;
        }
        return baseMapper.deletePhysicalByConfigId(configId);
    }
}
