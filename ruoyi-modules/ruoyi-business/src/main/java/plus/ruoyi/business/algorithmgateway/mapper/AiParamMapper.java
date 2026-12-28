package plus.ruoyi.business.algorithmgateway.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import plus.ruoyi.business.algorithmgateway.domain.AiParam;

/**
 * 算法输入参数 Mapper接口
 *
 */
public interface AiParamMapper extends BaseMapper<AiParam> {

    /**
     * 物理清空某算法配置、某参数位置下的整棵参数树
     * <p>
     * 参数树是「整表替换」的配置数据，不需要逻辑删除留痕；物理删除后
     * 唯一键 (config_id, param_type, param_key, is_deleted) 永远只有 is_deleted=0
     * 一档，重复保存不会撞墓碑行。不能复用 BaseMapper.delete()，因为实体上的
     * @TableLogic 会把它改写成 UPDATE is_deleted=1。
     *
     * @param configId  算法配置ID
     * @param paramType 写入位置
     * @return 影响行数
     */
    @Delete("DELETE FROM b_ai_param WHERE config_id = #{configId} AND param_type = #{paramType}")
    int deletePhysicalByConfigIdAndParamType(@Param("configId") Long configId,
                                             @Param("paramType") String paramType);
}
