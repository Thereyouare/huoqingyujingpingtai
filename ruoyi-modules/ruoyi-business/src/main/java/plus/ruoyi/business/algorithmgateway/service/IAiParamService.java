package plus.ruoyi.business.algorithmgateway.service;

import plus.ruoyi.business.algorithmgateway.domain.AiParam;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiDebugBo;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiParamTreeBo;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiSampleBo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiDebugVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiParamVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiPreviewVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.SampleTreeNodeVo;

import java.util.List;

/**
 * 算法输入参数服务
 * <p>
 * v2 起参数是「显式树」：一行一个节点，父子关系只由 parent_id + key_segment 决定，
 * node_level 与 param_key 是保存时算出来的派生列。整棵树一次提交、整表替换，
 * 不再有逐行增删改与前端排序接口。
 */
public interface IAiParamService {

    /**
     * 查询某条算法配置下指定写入位置的参数树
     *
     * @param configId  算法主键
     * @param paramType 写入位置（1 body / 2 header / 3 query / 4 path / 5 form / 6 multipart / 7 cookie），空按 body
     * @return 平铺节点（前端按 parentId 组树），按父节点与同级顺序排列
     */
    List<AiParamVo> getParamTree(Long configId, String paramType);

    /**
     * 整表替换保存参数树
     * <p>
     * 旧行物理清空、新行插入；parent_id 引用按提交顺序重建，node_level 与 param_key 后端重算，
     * 同层 sort_no 按提交次序写入，并做依赖环检测。
     *
     * @param bo 整树提交对象
     */
    void saveParamTree(AiParamTreeBo bo);

    /**
     * 解析一段样例 JSON，返回路径树（不发真实请求）
     *
     * @param bo 样例报文
     * @return 路径节点列表
     */
    List<SampleTreeNodeVo> parseSample(AiSampleBo bo);

    /**
     * 请求预演：只拼装不发送
     *
     * @param bo 算法主键与配置更新时间
     * @return 方法、URL、请求头、请求体、签名原文与结果等
     */
    AiPreviewVo previewRequest(AiDebugBo bo);

    /**
     * 接口调试：按库内已保存配置真实调用一次
     *
     * @param bo 算法主键、图片与配置更新时间
     * @return 请求 / 响应 / 解析 / 结论四段
     */
    AiDebugVo debugInvoke(AiDebugBo bo);

    /**
     * 取某条算法配置下全部参数实体（内部用，快照与完整性校验）
     *
     * @param configId 算法主键
     * @return 参数实体列表
     */
    List<AiParam> listByConfigId(Long configId);

    /**
     * 校验参数配置完整性
     *
     * @param configId 算法主键
     * @return 缺失项说明，完整时返回空列表
     */
    List<String> checkIntegrity(Long configId);
}
