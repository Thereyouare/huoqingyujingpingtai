package plus.ruoyi.business.algorithmgateway.service.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import plus.ruoyi.business.algorithmgateway.dao.IAiConfigDao;
import plus.ruoyi.business.algorithmgateway.dao.IAiParamDao;
import plus.ruoyi.business.algorithmgateway.domain.AiAuth;
import plus.ruoyi.business.algorithmgateway.domain.AiConfig;
import plus.ruoyi.business.algorithmgateway.domain.AiOutput;
import plus.ruoyi.business.algorithmgateway.domain.AiParam;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiDebugBo;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiHeaderBo;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiParamTreeBo;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiSampleBo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiDebugVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiParamVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiPreviewVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.SampleTreeNodeVo;
import plus.ruoyi.business.algorithmgateway.enums.AiAuthTypeEnum;
import plus.ruoyi.business.algorithmgateway.enums.AiImageModeEnum;
import plus.ruoyi.business.algorithmgateway.enums.AiOutputSlotEnum;
import plus.ruoyi.business.algorithmgateway.enums.AiParamCategoryEnum;
import plus.ruoyi.business.algorithmgateway.enums.AiParamNodeTypeEnum;
import plus.ruoyi.business.algorithmgateway.enums.AiParamSourceEnum;
import plus.ruoyi.business.algorithmgateway.enums.AiParamTypeEnum;
import plus.ruoyi.business.algorithmgateway.enums.AlgoStatusEnum;
import plus.ruoyi.business.algorithmgateway.service.IAiAuthService;
import plus.ruoyi.business.algorithmgateway.service.IAiOutputConfigService;
import plus.ruoyi.business.algorithmgateway.service.IAiParamService;
import plus.ruoyi.business.algorithmgateway.support.AiInvokeSupport;
import plus.ruoyi.business.algorithmgateway.support.AiParamTreeSupport;
import plus.ruoyi.business.algorithmgateway.support.ResultParser;
import plus.ruoyi.business.integrationlog.util.IntegrationLogHelper;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.core.utils.StringUtils;

import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 算法输入参数服务实现
 * <p>
 * v2 的参数是树：保存时把前端提交的临时 id 映射成雪花 id，重建父子关系并重算派生列；
 * 预演与调试共用 AiInvokeSupport 这一条按树拼装的链路，区别只在预演不发送。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiParamServiceImpl implements IAiParamService {

    /** 调试图片上限：5 MB，超出直接拒绝 */
    private static final int DEBUG_IMAGE_MAX_BYTES = 5 * 1024 * 1024;

    /** 调试上下文：仅用于拼装时的变量求值，不落业务表 */
    private static final String DEBUG_DEVICE_CODE = "DEBUG-DEVICE";
    private static final String DEBUG_DEVICE_NAME = "调试设备";
    private static final String DEBUG_NODE_CODE = "DEBUG-NODE";
    private static final String DEBUG_TASK_NO = "DEBUG-TASK";

    private final IAiParamDao aiParamDao;
    private final IAiConfigDao aiConfigDao;
    private final IAiAuthService aiAuthService;
    private final IAiOutputConfigService aiOutputConfigService;
    private final AiInvokeSupport aiInvokeSupport;

    /**
     * 查询参数树
     *
     * @param configId  算法主键
     * @param paramType 写入位置，空按 body
     * @return 平铺节点
     */
    @Override
    public List<AiParamVo> getParamTree(Long configId, String paramType) {
        requireConfig(configId);
        String type = AiParamTreeSupport.normalizedParamType(paramType);
        List<AiParam> list = aiParamDao.listTreeByConfigId(configId, type);
        List<AiParamVo> vos = MapstructUtils.convert(list, AiParamVo.class);
        for (AiParamVo vo : vos) {
            fillNames(vo);
        }
        return vos;
    }

    /**
     * 整表替换保存参数树
     *
     * @param bo 整树提交对象
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveParamTree(AiParamTreeBo bo) {
        if (bo == null || bo.getConfigId() == null) {
            throw ServiceException.of("算法ID不能为空");
        }
        requireConfig(bo.getConfigId());
        String paramType = AiParamTreeSupport.normalizedParamType(bo.getParamType());
        // depends_on 与基础参数变量名按整条配置解析：把其它位置现存节点作为外部可见集合
        Set<String> externalKeys = new HashSet<>();
        Set<String> externalVarNames = new HashSet<>();
        boolean externalHasImage = false;
        for (AiParam old : aiParamDao.listByConfigId(bo.getConfigId())) {
            if (paramType.equals(AiParamTreeSupport.normalizedParamType(old.getParamType()))) {
                continue;
            }
            if (StringUtils.isNotBlank(old.getParamKey())) {
                externalKeys.add(old.getParamKey());
            }
            if ("1".equals(old.getIsBase()) && StringUtils.isNotBlank(old.getVarName())) {
                externalVarNames.add(StrUtil.trim(old.getVarName()));
            }
            externalHasImage = externalHasImage || isImage(old);
        }
        AiParamTreeSupport.Prepared prepared = AiParamTreeSupport.prepare(bo, externalKeys, externalVarNames);
        // 图片在整条配置里只能有一个：body 与 multipart 各存一棵树，只看单棵会漏掉跨位置重复
        if (externalHasImage && AiParamTreeSupport.hasImageNode(prepared.nodes())) {
            throw ServiceException.of("只能有一个参数承载图片");
        }
        // 第 50 条：启用态下把参数删空会直接违反启用闸门，先要求停用再删
        AiConfig config = aiConfigDao.getById(bo.getConfigId());
        if (config != null && AlgoStatusEnum.ENABLED.getCode().equals(config.getStatus())
            && prepared.nodes().isEmpty()) {
            throw ServiceException.of("当前算法处于启用状态，请先停用再删除");
        }
        // 整表替换：先物理清空该配置该位置下的旧节点，再按提交顺序插入新节点
        aiParamDao.deleteByConfigIdAndParamType(bo.getConfigId(), paramType);
        if (!prepared.nodes().isEmpty()) {
            for (AiParam node : prepared.nodes()) {
                node.setConfigId(bo.getConfigId());
                node.setParamType(paramType);
            }
            aiParamDao.batchInsert(prepared.nodes());
        }
    }

    /**
     * 解析样例 JSON
     *
     * @param bo 样例报文
     * @return 路径树
     */
    @Override
    public List<SampleTreeNodeVo> parseSample(AiSampleBo bo) {
        if (bo == null || StringUtils.isBlank(bo.getSampleJson())) {
            throw ServiceException.of("请先粘贴一段 JSON 样例");
        }
        if (bo.getConfigId() != null) {
            requireConfig(bo.getConfigId());
        }
        return AiParamTreeSupport.parseSample(bo.getSampleJson());
    }

    /**
     * 请求预演（不发送）
     *
     * @param bo 算法主键与配置更新时间
     * @return 预演结果
     */
    @Override
    public AiPreviewVo previewRequest(AiDebugBo bo) {
        if (bo == null || bo.getConfigId() == null) {
            throw ServiceException.of("算法ID不能为空");
        }
        AiConfig config = requireInvokableConfig(bo.getConfigId());
        AiAuth auth = aiAuthService.getAuthEntity(bo.getConfigId());
        List<AiParam> params = aiParamDao.listByConfigId(bo.getConfigId());
        List<AiOutput> outputs = aiOutputConfigService.listEntities(bo.getConfigId());
        List<AiHeaderBo> headerRows = aiAuthService.getHeaderRows(bo.getConfigId());
        AiInvokeSupport.InvokeRequest request = aiInvokeSupport.build(
            config, auth, headerRows, params, outputs, null, debugContext());

        AiPreviewVo vo = new AiPreviewVo();
        vo.setHttpMethod(request.getMethod());
        vo.setUrl(request.getDisplayUrl());
        vo.setPath(pathPart(request.getDisplayUrl()));
        vo.setHeaders(request.getDisplayHeaders());
        vo.setBodyText(request.getDisplayPayload());
        vo.setSignSource(request.getSignSource());
        vo.setSignResult(request.getSignResult());
        vo.setTimeoutSeconds(config.getTimeout());
        vo.setAuthMode(AiAuthTypeEnum.labelOf(auth == null ? null : auth.getAuthType()));
        vo.setMissingParams(request.getEmptyParams());
        vo.setImageHint(buildImageHint(params));
        return vo;
    }

    /**
     * 接口调试：按库内已保存配置真实调用一次
     *
     * @param bo 算法主键、图片与配置更新时间
     * @return 四段结果
     */
    @Override
    public AiDebugVo debugInvoke(AiDebugBo bo) {
        if (bo == null || bo.getConfigId() == null) {
            throw ServiceException.of("算法ID不能为空");
        }
        AiConfig config = requireInvokableConfig(bo.getConfigId());
        checkEditTime(config, bo.getConfigEditTime());
        List<AiParam> params = aiParamDao.listByConfigId(bo.getConfigId());
        boolean hasImageNode = hasImageNode(params);
        byte[] image = null;
        if (hasImageNode) {
            if (StringUtils.isBlank(bo.getFileBase64())) {
                throw ServiceException.of("调试需要上传一张图片");
            }
            image = decodeImage(bo.getFileBase64());
            if (image.length > DEBUG_IMAGE_MAX_BYTES) {
                throw ServiceException.of("调试图片不能超过 5 MB");
            }
        }
        AiAuth auth = aiAuthService.getAuthEntity(bo.getConfigId());
        List<AiOutput> outputs = aiOutputConfigService.listEntities(bo.getConfigId());
        List<AiHeaderBo> headerRows = aiAuthService.getHeaderRows(bo.getConfigId());
        AiInvokeSupport.InvokeRequest request;
        try {
            request = aiInvokeSupport.build(config, auth, headerRows, params, outputs, image, debugContext());
        } catch (Exception e) {
            AiDebugVo failure = new AiDebugVo();
            failure.getConclusion().setHasResult(false);
            failure.getConclusion().setParseFailed(false);
            failure.getConclusion().setText("拼装请求失败："
                + StrUtil.blankToDefault(e.getMessage(), e.getClass().getSimpleName()));
            failure.getConclusion().setReason(failure.getConclusion().getText());
            return failure;
        }
        AiInvokeSupport.InvokeResult result = aiInvokeSupport.invoke(request, config.getTimeout());
        recordLog(config, request, result);
        return toDebugVo(request, result, outputs);
    }

    /**
     * 取参数实体列表（快照组装用）
     *
     * @param configId 算法主键
     * @return 参数实体
     */
    @Override
    public List<AiParam> listByConfigId(Long configId) {
        return aiParamDao.listByConfigId(configId);
    }

    /**
     * 参数配置完整性校验
     * <p>
     * 第 49 条要求「参数树至少一个节点」「鉴权已保存」「有图片参数节点或明确不需要图片」。
     * 现有表结构没有「不需要图片」标志列，因此没有图片节点即视为该算法不需要图片；
     * 图片节点的存在性由参数树本身表达。
     *
     * @param configId 算法主键
     * @return 缺失项，完整时为空
     */
    @Override
    public List<String> checkIntegrity(Long configId) {
        List<String> missing = new ArrayList<>();
        List<AiParam> params = aiParamDao.listByConfigId(configId);
        if (params == null || params.isEmpty()) {
            missing.add("未配置任何输入参数");
        }
        if (aiAuthService.getAuthEntity(configId) == null) {
            missing.add("未配置鉴权与传输方式");
        }
        return missing;
    }

    /**
     * 取可用于调用的算法配置
     *
     * @param configId 算法主键
     * @return 算法配置
     */
    private AiConfig requireInvokableConfig(Long configId) {
        AiConfig config = aiConfigDao.getById(configId);
        if (config == null) {
            throw ServiceException.of("算法不存在或已被删除");
        }
        if (StringUtils.isBlank(config.getApiUrl())) {
            throw ServiceException.of("算法「" + config.getConfigName() + "」还没有填写接口地址");
        }
        return config;
    }

    /**
     * 判断是否图片参数：分类=2 或取值方式=21，任一命中都算
     *
     * @param param 参数节点
     * @return 是否图片
     */
    private boolean isImage(AiParam param) {
        return AiParamCategoryEnum.IMAGE.getCode().equals(param.getParamCategory())
            || AiParamSourceEnum.IMAGE.getCode().equals(param.getValueSource());
    }

    /**
     * 校验算法存在
     *
     * @param configId 算法主键
     * @return 算法配置
     */
    private AiConfig requireConfig(Long configId) {
        if (configId == null) {
            throw ServiceException.of("算法ID不能为空");
        }
        AiConfig config = aiConfigDao.getById(configId);
        if (config == null) {
            throw ServiceException.of("算法不存在或已被删除");
        }
        return config;
    }

    /**
     * 调试上下文
     * <p>
     * 设备参数在调试场景没有真实设备，给一组固定的占位值，保证表达式能求出来。
     *
     * @return 上下文
     */
    private AiInvokeSupport.InvokeContext debugContext() {
        AiInvokeSupport.InvokeContext ctx = new AiInvokeSupport.InvokeContext();
        ctx.setDeviceCode(DEBUG_DEVICE_CODE);
        ctx.setDeviceName(DEBUG_DEVICE_NAME);
        ctx.setNodeCode(DEBUG_NODE_CODE);
        ctx.setFrameNo(1);
        ctx.setTaskNo(DEBUG_TASK_NO);
        ctx.setGrabTime(new Date());
        return ctx;
    }

    /**
     * 是否存在图片参数节点
     *
     * @param params 参数列表
     * @return true 存在
     */
    private boolean hasImageNode(List<AiParam> params) {
        for (AiParam p : params) {
            if (AiParamCategoryEnum.IMAGE.getCode().equals(p.getParamCategory())
                || AiParamSourceEnum.IMAGE.getCode().equals(p.getValueSource())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 预演时的图片提示
     *
     * @param params 参数列表
     * @return 提示文案，不需要图片时为 null
     */
    private String buildImageHint(List<AiParam> params) {
        return hasImageNode(params) ? "预演不发送请求，图片位置以占位符展示；调试时需上传一张图片" : null;
    }

    /**
     * 解析调试图片
     *
     * @param fileBase64 图片 base64，可带 data URI 前缀
     * @return 图片字节
     */
    private byte[] decodeImage(String fileBase64) {
        String data = fileBase64;
        int comma = data.indexOf(',');
        if (data.startsWith("data:") && comma > 0) {
            data = data.substring(comma + 1);
        }
        try {
            return Base64.getDecoder().decode(data.replaceAll("\\s", ""));
        } catch (IllegalArgumentException e) {
            throw ServiceException.of("调试图片解析失败：请上传 png / jpg 图片");
        }
    }

    /**
     * 配置并发保护：页面拿到的更新时间与库不一致时拒绝调试
     *
     * @param config   算法配置
     * @param editTime 前端持有的更新时间（毫秒或日期字符串）
     */
    private void checkEditTime(AiConfig config, String editTime) {
        if (StringUtils.isBlank(editTime) || config.getUpdateTime() == null) {
            return;
        }
        String raw = editTime.trim();
        Date server = config.getUpdateTime();
        if (String.valueOf(server.getTime()).equals(raw)) {
            return;
        }
        try {
            Date parsed = DateUtil.parse(raw);
            if (parsed != null && Math.abs(parsed.getTime() - server.getTime()) < 1000L) {
                return;
            }
        } catch (Exception ignored) {
            // 解析不了时按不一致处理，提示用户先保存，避免拿旧页面调新配置
        }
        throw ServiceException.of("配置已变更，请先保存后再调试");
    }

    /**
     * 把调用结果映射成四段结构
     *
     * @param request 请求
     * @param result  调用结果
     * @return 调试视图
     */
    private AiDebugVo toDebugVo(AiInvokeSupport.InvokeRequest request,
                                AiInvokeSupport.InvokeResult result,
                                List<AiOutput> outputs) {
        AiDebugVo vo = new AiDebugVo();
        vo.getRequest().setHttpMethod(result.getMethod());
        vo.getRequest().setUrl(result.getUrl());
        vo.getRequest().setHeaders(result.getHeaders());
        vo.getRequest().setBodyText(result.getRequestPayload());
        vo.getRequest().setSignSource(result.getSignSource());
        vo.getRequest().setSignResult(result.getSignResult());
        vo.getRequest().setEmptyParams(result.getEmptyParams());

        vo.getResponse().setStatusCode(result.getStatusCode());
        vo.getResponse().setCostMs(result.getCostMs());
        vo.getResponse().setBodyText(result.getRawBody());
        vo.getResponse().setTruncated(result.isRawTruncated());
        vo.getResponse().setBodyLength(result.getRawFullLength());

        ResultParser.Result parsed = result.getParsed();
        if (parsed != null) {
            vo.getParse().setSlots(buildSlots(parsed, outputs));
            vo.getParse().setExtras(parsed.getExtras());
            vo.getParse().setRows(parsed.getRows());
            vo.getParse().setMessage(parsed.getMessage());
            vo.getParse().setMissing(parsed.getMissing());
            vo.getConclusion().setConfidence(parsed.getConfidence());
            vo.getConclusion().setHasAlarm(parsed.getHasAlarm());
            vo.getConclusion().setAlarmType(parsed.getAlarmType());
            vo.getConclusion().setHasResult(StringUtils.isNotBlank(parsed.getAlarmType())
                || parsed.getHasAlarm() != null || parsed.getBox() != null);
            vo.getConclusion().setParseFailed(StringUtils.isNotBlank(parsed.getMessage()));
        } else {
            vo.getConclusion().setHasResult(false);
            vo.getConclusion().setParseFailed(result.isSuccess());
        }
        vo.getConclusion().setText(conclusionText(result, parsed));
        vo.getConclusion().setReason(result.isSuccess() ? parsed == null ? null : parsed.getMessage()
            : result.getConclusion());
        return vo;
    }

    /**
     * 槽位明细
     * <p>
     * 六个固定槽位始终返回（v3 扩到经度 / 纬度），配置了规则的带出字段名与首选路径，
     * 便于页面标红与定位。
     *
     * @param parsed  解析结果
     * @param outputs 出参规则
     * @return 槽位明细
     */
    private List<AiDebugVo.ParseSlot> buildSlots(ResultParser.Result parsed, List<AiOutput> outputs) {
        List<AiDebugVo.ParseSlot> slots = new ArrayList<>();
        for (String slot : List.of("1", "2", "3", "4", "5", "6")) {
            AiDebugVo.ParseSlot item = new AiDebugVo.ParseSlot();
            item.setSlot(slot);
            item.setFieldName(AiOutputSlotEnum.labelOf(slot));
            item.setRawValue(parsed.getSlotRaw().get(slot));
            item.setHitPath(parsed.getMatchPaths().get(slot));
            item.setFound(Boolean.TRUE.equals(parsed.getSlotHit().get(slot)));
            item.setNormalizedValue(normalizedValue(slot, parsed));
            if ("3".equals(slot)) {
                item.setHasAlarm(parsed.getHasAlarm());
            }
            AiOutput rule = findRule(outputs, slot);
            if (rule != null) {
                item.setFieldName(StringUtils.blankToDefault(rule.getFieldName(), item.getFieldName()));
                item.setFieldPath(rule.getFieldPath());
            }
            slots.add(item);
        }
        return slots;
    }

    /**
     * 取指定槽位的规则
     *
     * @param outputs 规则
     * @param slot    槽位
     * @return 规则，未配置返回 null
     */
    private AiOutput findRule(List<AiOutput> outputs, String slot) {
        for (AiOutput output : outputs) {
            if (slot.equals(output.getSlot())) {
                return output;
            }
        }
        return null;
    }

    /**
     * 归一化展示值：置信度槽位固定按小数展示
     *
     * @param slot   槽位
     * @param parsed 解析结果
     * @return 归一化值
     */
    private String normalizedValue(String slot, ResultParser.Result parsed) {
        if ("2".equals(slot) && parsed.getConfidence() != null) {
            return parsed.getConfidence().toPlainString();
        }
        return parsed.getSlotRaw().get(slot);
    }

    /**
     * 一句话结论
     *
     * @param result 调用结果
     * @param parsed 解析结果
     * @return 结论文案
     */
    private String conclusionText(AiInvokeSupport.InvokeResult result, ResultParser.Result parsed) {
        if (!result.isSuccess()) {
            return StrUtil.blankToDefault(result.getConclusion(), "请求失败");
        }
        if (parsed == null) {
            return "未识别到结果";
        }
        if (StringUtils.isNotBlank(parsed.getMessage())) {
            return "解析失败：" + parsed.getMessage();
        }
        if (StringUtils.isBlank(parsed.getAlarmType())) {
            return "未识别到结果";
        }
        String confidence = parsed.getConfidence() == null ? "未给出" : parsed.getConfidence().toPlainString();
        return "识别到 " + parsed.getAlarmType() + "，置信度 " + confidence;
    }

    /**
     * 记录一次调试的对接日志
     *
     * @param config  算法配置
     * @param request 请求
     * @param result  调用结果
     */
    private void recordLog(AiConfig config, AiInvokeSupport.InvokeRequest request,
                           AiInvokeSupport.InvokeResult result) {
        try {
            String reqSummary = result.getRequestPayload();
            if (reqSummary != null && reqSummary.length() > 900) {
                reqSummary = reqSummary.substring(0, 900) + "…";
            }
            IntegrationLogHelper.record(
                IntegrationLogHelper.LOG_TYPE_AI_RECOGNIZE,
                "算法接口调试",
                request.getUrl(),
                IntegrationLogHelper.DIRECTION_OUTBOUND,
                reqSummary,
                result.getStatusCode() == null ? null : String.valueOf(result.getStatusCode()),
                result.getRawBody(),
                result.getCostMs(),
                result.isSuccess(),
                result.isSuccess() ? null : result.getConclusion(),
                String.valueOf(config.getId()));
        } catch (Exception e) {
            log.warn("算法调试对接日志写入失败: configId={}", config.getId(), e);
        }
    }

    /**
     * 取 URL 的路径部分（不含 query）
     *
     * @param url 完整地址
     * @return 路径
     */
    private String pathPart(String url) {
        if (StringUtils.isBlank(url)) {
            return null;
        }
        int query = url.indexOf('?');
        return query < 0 ? url : url.substring(0, query);
    }

    /**
     * 填充字典中文名
     *
     * @param vo 视图对象
     */
    private void fillNames(AiParamVo vo) {
        vo.setNodeTypeName(AiParamNodeTypeEnum.labelOf(vo.getNodeType()));
        vo.setParamCategoryName(AiParamCategoryEnum.labelOf(vo.getParamCategory()));
        vo.setParamTypeName(AiParamTypeEnum.labelOf(vo.getParamType()));
        vo.setValueSourceName(AiParamSourceEnum.labelOf(vo.getValueSource()));
        vo.setImageModeName(AiImageModeEnum.labelOf(vo.getImageMode()));
    }
}
