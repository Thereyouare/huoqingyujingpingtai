package plus.ruoyi.business.algorithmgateway.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import plus.ruoyi.business.algorithmgateway.domain.AiAuthHeader;

/**
 * 算法鉴权请求头清单 Mapper接口
 *
 */
public interface AiAuthHeaderMapper extends BaseMapper<AiAuthHeader> {

    /**
     * 物理删除某算法配置下的全部请求头行
     * <p>
     * 请求头清单按「整批替换」语义保存；@TableLogic 会把 BaseMapper.delete 改写成逻辑删，
     * 而唯一键 uk_ai_auth_header_name(config_id, name, is_deleted) 含 is_deleted，
     * 同名行第二次逻辑删除会撞旧墓碑行，故整批替换直接物理 DELETE。
     *
     * @param configId 算法配置ID
     * @return 删除行数
     */
    @Delete("DELETE FROM b_ai_auth_header WHERE config_id = #{configId}")
    int deletePhysicalByConfigId(@Param("configId") Long configId);
}
