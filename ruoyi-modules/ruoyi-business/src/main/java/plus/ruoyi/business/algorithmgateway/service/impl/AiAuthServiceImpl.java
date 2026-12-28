package plus.ruoyi.business.algorithmgateway.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import plus.ruoyi.business.algorithmgateway.dao.IAiAuthDao;
import plus.ruoyi.business.algorithmgateway.dao.IAiAuthHeaderDao;
import plus.ruoyi.business.algorithmgateway.dao.IAiConfigDao;
import plus.ruoyi.business.algorithmgateway.dao.IAiParamDao;
import plus.ruoyi.business.algorithmgateway.domain.AiAuth;
import plus.ruoyi.business.algorithmgateway.domain.AiAuthHeader;
import plus.ruoyi.business.algorithmgateway.domain.AiParam;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiAuthBo;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiHeaderBo;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiHeaderSegment;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiSegmentEncrypt;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiSegmentRef;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiAuthVo;
import plus.ruoyi.business.algorithmgateway.enums.AiAuthTypeEnum;
import plus.ruoyi.business.algorithmgateway.enums.AiHttpMethodEnum;
import plus.ruoyi.business.algorithmgateway.enums.AiSignAlgEnum;
import plus.ruoyi.business.algorithmgateway.service.IAiAuthService;
import plus.ruoyi.business.algorithmgateway.support.AiInvokeSupport;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 算法鉴权与传输配置服务实现
 * <p>
 * 鉴权「一个算法一份」，插件式的六种方式（无 / 明文头 / Bearer / x-api-key / Basic / 签名）。
 * 签名是最复杂的一种，它的原串怎么排、用哪个摘要、往外发什么编码都是配置，不写死在代码里——
 * 写死就只能适配签过的那个平台。
 * <p>
 * 请求头清单（变量行 + 请求头行）按「整批替换」落 b_ai_auth_header 子表（2026-12-12 决策）；
 * 结构校验按 36.2 的编辑档：①名称合法或重复 ③引用参数路径不存在 ④引用行不存在/已停用/不在前面
 * ⑤HMAC 未选密钥 ⑥固定值段留空（整行无段放行） ⑦段数/引用项上限 ⑧分隔符长度 ⑨请求体摘要算法 ⑩头名不合法；
 * 落库档再加 ②「启用但值未配置」与变量行缺值（值为空的启用行不阻断前端草稿，但落库必须完整）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiAuthServiceImpl implements IAiAuthService {

    /** 请求头名称合法字符：HTTP token（与前端 AI_HEADER_NAME_PATTERN 同口径） */
    private static final Pattern HEADER_NAME_PATTERN = Pattern.compile("^[A-Za-z0-9!#$%&'*+.^_`|~-]+$");

    /** 一行的段数上限 / 一个引用段的引用项数上限（与前端 36.2 同口径） */
    private static final int MAX_SEGMENTS = 20;
    private static final int MAX_REFS = 20;

    /** 段间 / 段内分隔符长度上限 */
    private static final int MAX_SEP_LENGTH = 16;

    /** 需要密钥的加密算法编码（3 HMAC-SHA256 / 4 HMAC-SHA1 / 5 HMAC-MD5） */
    private static final Set<String> HMAC_ALGS = Set.of("3", "4", "5");

    private final IAiAuthDao aiAuthDao;
    private final IAiAuthHeaderDao aiAuthHeaderDao;
    private final IAiConfigDao aiConfigDao;
    private final IAiParamDao aiParamDao;
    private final AiInvokeSupport aiInvokeSupport;

    /**
     * 读取鉴权配置（未配置时返回默认值，不落库）
     *
     * @param configId 算法主键
     * @return 鉴权视图（含请求头清单，变量行在前）
     */
    @Override
    public AiAuthVo getAuth(Long configId) {
        if (configId == null) {
            throw ServiceException.of("算法ID不能为空");
        }
        AiAuth entity = aiAuthDao.getByConfigId(configId);
        AiAuthVo vo;
        if (entity == null) {
            vo = MapstructUtils.convert(aiInvokeSupport.defaultAuth(), AiAuthVo.class);
            vo.setConfigId(configId);
        } else {
            vo = MapstructUtils.convert(entity, AiAuthVo.class);
        }
        vo.setHeaders(listHeaders(configId));
        fillNames(vo);
        return vo;
    }

    /**
     * 保存鉴权配置（主表一行 + 请求头清单子表整批替换）
     *
     * @param bo 鉴权业务对象
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int saveAuth(AiAuthBo bo) {
        if (bo.getConfigId() == null) {
            throw ServiceException.of("算法ID不能为空");
        }
        if (aiConfigDao.getById(bo.getConfigId()) == null) {
            throw ServiceException.of("算法不存在或已被删除");
        }
        validateAuth(bo);
        validateHeaders(bo.getConfigId(), bo.getHeaders());
        AiAuth entity = MapstructUtils.convert(bo, AiAuth.class);
        AiAuth exist = aiAuthDao.getByConfigId(bo.getConfigId());
        if (exist == null) {
            entity.setId(null);
            aiAuthDao.insert(entity);
        } else {
            entity.setId(exist.getId());
            aiAuthDao.updateById(entity);
        }
        saveHeaders(bo.getConfigId(), bo.getHeaders());
        return 1;
    }

    /**
     * 读取鉴权实体
     *
     * @param configId 算法主键
     * @return 鉴权实体，未配置返回 null
     */
    @Override
    public AiAuth getAuthEntity(Long configId) {
        return aiAuthDao.getByConfigId(configId);
    }

    /**
     * 读取请求头清单（子表 → BO，段列表 JSON 反序列化，变量行在前）
     * <p>
     * 请求预演与接口调试按这份清单逐行求值（AiInvokeSupport）。
     *
     * @param configId 算法配置ID
     * @return 行清单，无数据返回空列表
     */
    @Override
    public List<AiHeaderBo> getHeaderRows(Long configId) {
        return listHeaders(configId);
    }

    /**
     * 读取请求头清单（子表 → BO，段列表 JSON 反序列化）
     *
     * @param configId 算法配置ID
     * @return 行清单，无数据返回空列表
     */
    private List<AiHeaderBo> listHeaders(Long configId) {
        List<AiAuthHeader> rows = aiAuthHeaderDao.listByConfigId(configId);
        if (CollUtil.isEmpty(rows)) {
            return List.of();
        }
        List<AiHeaderBo> headers = new ArrayList<>();
        for (AiAuthHeader row : rows) {
            AiHeaderBo header = new AiHeaderBo();
            header.setId(row.getId());
            header.setName(row.getName());
            header.setEnabled("1".equals(row.getEnabled()));
            header.setSend("1".equals(row.getSend()));
            header.setSep(row.getSep());
            header.setRemark(row.getRemark());
            if (StringUtils.isNotBlank(row.getSegments())) {
                header.setSegments(JSONUtil.parseArray(row.getSegments()).toList(AiHeaderSegment.class));
            } else {
                header.setSegments(List.of());
            }
            headers.add(header);
        }
        return headers;
    }

    /**
     * 保存请求头清单：物理清空后按提交次序整批插入（变量行在前，order_no 从 1 起）
     *
     * @param configId 算法配置ID
     * @param headers  行清单（可为空 = 清空全部行）
     */
    private void saveHeaders(Long configId, List<AiHeaderBo> headers) {
        aiAuthHeaderDao.deletePhysicalByConfigId(configId);
        if (CollUtil.isEmpty(headers)) {
            return;
        }
        // 变量行恒排在请求头行之前求值：入库顺序即求值顺序，稳定排序保持提交内的相对次序
        List<AiHeaderBo> ordered = new ArrayList<>();
        for (AiHeaderBo header : headers) {
            if (!Boolean.TRUE.equals(header.getSend())) {
                ordered.add(header);
            }
        }
        for (AiHeaderBo header : headers) {
            if (Boolean.TRUE.equals(header.getSend())) {
                ordered.add(header);
            }
        }
        int orderNo = 1;
        List<AiAuthHeader> rows = new ArrayList<>();
        for (AiHeaderBo header : ordered) {
            AiAuthHeader row = new AiAuthHeader();
            row.setConfigId(configId);
            row.setOrderNo(orderNo++);
            row.setName(header.getName());
            row.setEnabled(Boolean.FALSE.equals(header.getEnabled()) ? "0" : "1");
            row.setSend(Boolean.TRUE.equals(header.getSend()) ? "1" : "0");
            // 分隔符原样入库：空 = 直接相连，不强制默认值（长度校验在 validateHeaders 内）
            row.setSep(header.getSep() == null ? "" : header.getSep());
            row.setSegments(CollUtil.isEmpty(header.getSegments()) ? null : JSONUtil.toJsonStr(header.getSegments()));
            row.setRemark(header.getRemark());
            rows.add(row);
        }
        aiAuthHeaderDao.batchInsert(rows);
    }

    /**
     * 鉴权主表校验（请求方法 / 鉴权方式 / 签名规则）
     *
     * @param bo 鉴权业务对象
     */
    private void validateAuth(AiAuthBo bo) {
        if (StringUtils.isBlank(bo.getHttpMethod()) || !AiHttpMethodEnum.isValid(bo.getHttpMethod())) {
            throw ServiceException.of("请选择请求方法");
        }
        if (StringUtils.isBlank(bo.getAuthType()) || !AiAuthTypeEnum.isValid(bo.getAuthType())) {
            throw ServiceException.of("请选择鉴权方式");
        }
        if (!AiAuthTypeEnum.NONE.getCode().equals(bo.getAuthType())
            && !AiAuthTypeEnum.SIGN.getCode().equals(bo.getAuthType())
            && StringUtils.isBlank(bo.getHeaderName())) {
            throw ServiceException.of("请填写鉴权请求头的名字");
        }
        if (AiAuthTypeEnum.isSign(bo.getAuthType())) {
            if (StringUtils.isBlank(bo.getSignAlg()) || !AiSignAlgEnum.isValid(bo.getSignAlg())) {
                throw ServiceException.of("签名鉴权必须选择签名算法");
            }
            if (StringUtils.isBlank(bo.getSignSource()) && StringUtils.isBlank(bo.getSignTemplate())) {
                throw ServiceException.of("签名鉴权必须配置参与签名的要素或签名原串模板");
            }
            if (StringUtils.isBlank(bo.getHeaderName())) {
                throw ServiceException.of("签名鉴权必须填写签名放在哪个请求头");
            }
        }
    }

    /**
     * 请求头清单结构校验（36.2 编辑档 + 落库档）
     *
     * @param headers 行清单，可为空
     */
    private void validateHeaders(Long configId, List<AiHeaderBo> headers) {
        if (CollUtil.isEmpty(headers)) {
            return;
        }
        // 名称空间：变量与请求头共用，同一配置内唯一
        Set<String> seenNames = new HashSet<>();
        // 引用判据的数据源：输入参数叶子全路径集合（引用项 kind=param 只能引用叶子）
        Set<String> paramPaths = collectLeafParamKeys(configId);
        // 行名 → (顺序号, 是否启用)：校验「引用排在它前面的行」与「停用行不可引用」
        Map<String, int[]> rowOrder = new LinkedHashMap<>();
        int index = 0;
        for (AiHeaderBo header : headers) {
            index++;
            String name = header.getName() == null ? "" : header.getName().trim();
            if (name.isEmpty()) {
                throw ServiceException.of("第 " + index + " 行的名称不能为空");
            }
            if (!HEADER_NAME_PATTERN.matcher(name).matches()) {
                throw ServiceException.of("第 " + index + " 行的名称「" + name + "」含不合法字符（只能用字母数字与 HTTP 头符号）");
            }
            if (!seenNames.add(name)) {
                throw ServiceException.of("第 " + index + " 行的名称「" + name + "」与前面的行重复（变量与请求头共用命名空间）");
            }
            rowOrder.put(name, new int[]{index, Boolean.FALSE.equals(header.getEnabled()) ? 0 : 1});
        }
        for (int i = 0; i < headers.size(); i++) {
            AiHeaderBo header = headers.get(i);
            int lineNo = i + 1;
            if (header.getSep() != null && header.getSep().length() > MAX_SEP_LENGTH) {
                throw ServiceException.of("第 " + lineNo + " 行的段间分隔符超过 " + MAX_SEP_LENGTH + " 个字符");
            }
            boolean enabled = !Boolean.FALSE.equals(header.getEnabled());
            // ②「启用但值未配置」：没有段、或每段都是空（固定值段留空且引用段没有可用项）
            if (enabled && isEmptyValue(header)) {
                throw ServiceException.of("请求头「" + header.getName() + "」已启用但值未配置，请先补全段列表");
            }
            validateSegments(header.getName(), header.getSegments(), rowOrder, paramPaths);
        }
    }

    /**
     * 行是否「值未配置」：没有段，或每一段都拼不出内容
     *
     * @param header 行
     * @return true 表示未配置
     */
    private boolean isEmptyValue(AiHeaderBo header) {
        List<AiHeaderSegment> segments = header.getSegments();
        if (CollUtil.isEmpty(segments)) {
            return true;
        }
        for (AiHeaderSegment segment : segments) {
            if (hasSegmentContent(segment)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 单段是否有内容：固定值看原文；引用段看是否有引用项；其余类型段自身即有值来源
     *
     * @param segment 段
     * @return true 表示该段可产出内容
     */
    private boolean hasSegmentContent(AiHeaderSegment segment) {
        String type = segment.getType() == null ? "" : segment.getType();
        if ("1".equals(type)) {
            return StringUtils.isNotBlank(segment.getText());
        }
        if ("2".equals(type)) {
            return CollUtil.isNotEmpty(segment.getRefs());
        }
        // 3时间戳 4随机串 5密钥字段 6签名结果 7请求方法 8请求路径 10规范化查询串 11请求体摘要 12运行时请求头
        return !type.isEmpty();
    }

    /**
     * 逐段校验：段数上限 / 引用项上限 / 固定值留空 / 引用参数存在 / 引用行存在且在前面且启用 / 加密密钥 / 摘要算法
     *
     * @param headerName 行名（报错点名用）
     * @param segments   段列表
     * @param rowOrder   行名 → [顺序号, 是否启用]
     * @param paramPaths 输入参数叶子全路径集合
     */
    private void validateSegments(String headerName, List<AiHeaderSegment> segments,
                                  Map<String, int[]> rowOrder, Set<String> paramPaths) {
        if (CollUtil.isEmpty(segments)) {
            return;
        }
        if (segments.size() > MAX_SEGMENTS) {
            throw ServiceException.of("请求头「" + headerName + "」的段数超过 " + MAX_SEGMENTS + " 个");
        }
        for (int i = 0; i < segments.size(); i++) {
            AiHeaderSegment segment = segments.get(i);
            int segNo = i + 1;
            if (segment.getRefSep() != null && segment.getRefSep().length() > MAX_SEP_LENGTH) {
                throw ServiceException.of("请求头「" + headerName + "」第 " + segNo + " 段的段内连接符超过 " + MAX_SEP_LENGTH + " 个字符");
            }
            if ("1".equals(segment.getType()) && StringUtils.isBlank(segment.getText())) {
                throw ServiceException.of("请求头「" + headerName + "」第 " + segNo + " 段是固定值段，不能留空");
            }
            if ("11".equals(segment.getType()) && !"1".equals(segment.getDigestAlg())
                && !"2".equals(segment.getDigestAlg()) && !"3".equals(segment.getDigestAlg())) {
                throw ServiceException.of("请求头「" + headerName + "」第 " + segNo + " 段的请求体摘要算法只能是 SHA256 / MD5 / SHA1");
            }
            if ("2".equals(segment.getType())) {
                List<AiSegmentRef> refs = segment.getRefs();
                if (refs != null && refs.size() > MAX_REFS) {
                    throw ServiceException.of("请求头「" + headerName + "」第 " + segNo + " 段的引用项超过 " + MAX_REFS + " 个");
                }
                if (refs != null) {
                    for (AiSegmentRef ref : refs) {
                        validateRef(headerName, segNo, ref, rowOrder, paramPaths);
                    }
                }
            }
            validateEncrypt(headerName, segNo, segment.getEncrypt(), rowOrder);
        }
    }

    /**
     * 校验单个引用项：参数路径必须是输入参数叶子；引用行必须存在、启用且排在前面
     *
     * @param headerName 行名
     * @param segNo      段序号
     * @param ref        引用项
     * @param rowOrder   行名 → [顺序号, 是否启用]
     * @param paramPaths 输入参数叶子全路径集合
     */
    private void validateRef(String headerName, int segNo, AiSegmentRef ref,
                             Map<String, int[]> rowOrder, Set<String> paramPaths) {
        String kind = ref.getKind() == null ? "" : ref.getKind();
        if ("param".equals(kind)) {
            if (ref.getValue() == null || !paramPaths.contains(ref.getValue())) {
                throw ServiceException.of("请求头「" + headerName + "」里引用的参数「" + ref.getValue() + "」不存在或不是叶子节点");
            }
        } else if ("row".equals(kind)) {
            int[] target = rowOrder.get(ref.getValue());
            if (target == null) {
                throw ServiceException.of("请求头「" + headerName + "」引用的行「" + ref.getValue() + "」不存在");
            }
            if (target[1] == 0) {
                throw ServiceException.of("请求头「" + headerName + "」引用的行「" + ref.getValue() + "」已停用");
            }
        }
        // 其余 kind（text/ts/nonce/key/sign/method/path/query/digest/runtimeHeader）的合法性在求值端兜底
    }

    /**
     * 校验段级加密：HMAC 系必须选密钥；密钥来源二选一（密钥字段 / 引用前面的行）
     *
     * @param headerName 行名
     * @param segNo      段序号
     * @param encrypt    加密配置，null 表示不加密
     * @param rowOrder   行名 → [顺序号, 是否启用]
     */
    private void validateEncrypt(String headerName, int segNo, AiSegmentEncrypt encrypt, Map<String, int[]> rowOrder) {
        if (encrypt == null) {
            return;
        }
        if (encrypt.getAlg() == null || !Set.of("1", "2", "3", "4", "5").contains(encrypt.getAlg())) {
            throw ServiceException.of("请求头「" + headerName + "」第 " + segNo + " 段的加密算法只能是 MD5 / SHA256 / HMAC 系");
        }
        if (!HMAC_ALGS.contains(encrypt.getAlg())) {
            return;
        }
        if ("2".equals(encrypt.getKeySource())) {
            int[] target = rowOrder.get(encrypt.getKeyRowRef());
            if (target == null) {
                throw ServiceException.of("请求头「" + headerName + "」第 " + segNo + " 段的加密密钥引用的行「" + encrypt.getKeyRowRef() + "」不存在");
            }
            if (target[1] == 0) {
                throw ServiceException.of("请求头「" + headerName + "」第 " + segNo + " 段的加密密钥引用的行「" + encrypt.getKeyRowRef() + "」已停用");
            }
        } else if (StringUtils.isBlank(encrypt.getSecretRef())) {
            throw ServiceException.of("请求头「" + headerName + "」第 " + segNo + " 段的 HMAC 加密必须选择密钥字段或引用前面的行");
        }
    }

    /**
     * 收集输入参数叶子的全路径集合（引用项 kind=param 只能引用叶子：容器不产生值）
     *
     * @param configId 算法配置ID
     * @return 叶子 param_key 集合
     */
    private Set<String> collectLeafParamKeys(Long configId) {
        PlusLambdaQuery<AiParam> lqw = PlusLambdaQuery.of();
        lqw.eq(AiParam::getConfigId, configId);
        Set<String> paths = new HashSet<>();
        for (AiParam param : aiParamDao.list(lqw)) {
            // 容器节点（4对象 5数组）不产生值，不能被引用
            if (!"4".equals(param.getNodeType()) && !"5".equals(param.getNodeType())
                && StringUtils.isNotBlank(param.getParamKey())) {
                paths.add(param.getParamKey());
            }
        }
        return paths;
    }

    /**
     * 填充鉴权字典中文名
     *
     * @param vo 视图对象
     */
    private void fillNames(AiAuthVo vo) {
        vo.setHttpMethodName(AiHttpMethodEnum.labelOf(vo.getHttpMethod()));
        vo.setAuthTypeName(AiAuthTypeEnum.labelOf(vo.getAuthType()));
        vo.setSignAlgName(AiSignAlgEnum.labelOf(vo.getSignAlg()));
    }
}
