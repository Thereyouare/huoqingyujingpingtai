package plus.ruoyi.business.algorithmgateway.service;

import plus.ruoyi.business.algorithmgateway.domain.bo.AiResultBo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiResultVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.Collection;
import java.util.List;

/**
 * 算法结果服务接口
 * <p>
 * 只管「某算法会返回哪些结果编码」以及该编码的中文含义，
 * 不决定告警等级——等级在「告警规则配置」里关联。
 * <p>
 * 算法名 + 结果编码是这张表的业务唯一键，告警规则与识别结果都按这对键取用，
 * 因此所属算法一经录入不可更换，删除前也要先解除告警规则的引用。
 */
public interface IAiResultService {

    /**
     * 分页查询
     *
     * @param bo        查询参数
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    PageResult<AiResultVo> page(AiResultBo bo, PageQuery pageQuery);

    /**
     * 根据ID查询
     *
     * @param id 主键
     * @return 结果详情
     */
    AiResultVo get(Long id);

    /**
     * 新增（同一算法下结果编码唯一）
     * <p>
     * 所属算法必须已在算法目录登记，否则会得到一个识别链路永远取不到的结果。
     *
     * @param bo 结果数据
     * @return 新增ID
     */
    Long add(AiResultBo bo);

    /**
     * 修改（编辑态不允许更换所属算法）
     *
     * @param bo 结果数据
     * @return 影响行数
     */
    int update(AiResultBo bo);

    /**
     * 批量删除（被告警规则引用时拒绝）
     * <p>
     * 先整批校验再删除，任一条被引用就整批拒绝，不会删一半。
     *
     * @param ids 主键集合
     * @return 影响行数
     */
    int batchDelete(Collection<Long> ids);

    /**
     * 启用/停用（停用不断链：已关联的告警规则保留，只是不再出现在下拉里）
     *
     * @param id     主键
     * @param status 0停用 1启用
     * @return 影响行数
     */
    int changeStatus(Long id, String status);

    /**
     * 查询某算法下已启用的结果（告警规则「识别结果」下拉用）
     *
     * @param algoId 算法ID
     * @return 结果列表
     */
    List<AiResultVo> listEnabledByAlgoId(Long algoId);

    /**
     * 统计某条结果被告警规则引用的次数
     *
     * @param id 主键
     * @return 引用次数
     */
    Long countResultReferences(Long id);
}
