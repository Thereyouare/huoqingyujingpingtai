package plus.ruoyi.business.algorithmgateway.support;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.HexUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.crypto.digest.HMac;
import cn.hutool.crypto.digest.HmacAlgorithm;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONConfig;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import plus.ruoyi.business.algorithmgateway.domain.AiAuth;
import plus.ruoyi.business.algorithmgateway.domain.AiConfig;
import plus.ruoyi.business.algorithmgateway.domain.AiOutput;
import plus.ruoyi.business.algorithmgateway.domain.AiParam;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiHeaderBo;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiHeaderSegment;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiSegmentEncrypt;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiSegmentRef;
import plus.ruoyi.business.algorithmgateway.enums.AiAuthTypeEnum;
import plus.ruoyi.business.algorithmgateway.enums.AiHttpMethodEnum;
import plus.ruoyi.business.algorithmgateway.enums.AiImageModeEnum;
import plus.ruoyi.business.algorithmgateway.enums.AiParamCategoryEnum;
import plus.ruoyi.business.algorithmgateway.enums.AiParamNodeTypeEnum;
import plus.ruoyi.business.algorithmgateway.enums.AiParamTypeEnum;
import plus.ruoyi.business.algorithmgateway.teleai.AiKeyCipher;
import plus.ruoyi.common.core.utils.StringUtils;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * 算法调用支撑：按参数树把一次识别请求拼装出来、发出去、再把结果解析回来
 * <p>
 * 控制面的接口调试与执行端识别共用同一条链路：求值 → 组树 → 鉴权/签名 → 发送 → 解析。
 * v2 起请求体不再按「点分路径字符串」猜结构，而是按 parent_id 递归建对象/数组：
 * node_type=4 建对象、node_type=5 建数组、叶子按 node_type 写具体类型。
 * header/query/path/form/multipart/cookie 只按本层 key_segment 平铺，不参与树。
 * <p>
 * 不做的事：不猜字段名、不预置任何平台的请求结构；接口长什么样全由配置表决定。
 */
@Slf4j
@Component
public class AiInvokeSupport {

    /** 调试/试拼时的建连兜底（秒） */
    private static final int DEFAULT_TIMEOUT_SECONDS = 10;

    /** 响应报文回显上限（字符），超出截断，避免把几十 K 的报文塞回浏览器 */
    public static final int RESPONSE_DISPLAY_LIMIT = 8000;

    /** 密钥掩码 */
    public static final String SECRET_MASK = "******";

    /** 请求方法映射表：配置编码 → JDK 方法名 */
    private static final Map<String, String> METHOD_NAMES = Map.of(
        "1", "GET", "2", "POST", "3", "PUT", "4", "PATCH", "5", "DELETE");

    private final AiKeyCipher aiKeyCipher;

    /** 调用用 HttpClient：与探测客户端分开，识别请求带超时与重试语义 */
    private final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build();

    public AiInvokeSupport(AiKeyCipher aiKeyCipher) {
        this.aiKeyCipher = aiKeyCipher;
    }

    /**
     * 拼装一次请求（不发送）
     * <p>
     * preview 与 debug 都走这里，保证「看到的请求」与「真正发出的请求」是同一份。
     *
     * @param config  算法配置（取地址、appId、appKey）
     * @param auth    鉴权与传输配置，为空时按 POST + 无鉴权处理
     * @param params  平铺参数树（可含多种 param_type），parent_id 已重建
     * @param outputs 输出规则（调试解析时用）
     * @param image   图片字节，可为空
     * @param ctx     调用上下文（设备编码、任务号等）
     * @return 拼装结果
     */
    public InvokeRequest build(AiConfig config, AiAuth auth, List<AiParam> params, List<AiOutput> outputs,
                               byte[] image, InvokeContext ctx) {
        return build(config, auth, null, params, outputs, image, ctx);
    }

    /**
     * 拼装一次请求（不发送，含请求头清单）
     * <p>
     * 带请求头清单版本：变量行（send=false）恒先于请求头行求值，每行按段列表逐段取值、
     * 按段间分隔符拼成整值；配置了清单时请求头完全由清单落位，旧的「鉴权头四件套」不再使用。
     *
     * @param config     算法配置（取地址、appId、appKey）
     * @param auth       鉴权与传输配置，为空时按 POST + 无鉴权处理
     * @param headerRows 请求头清单（变量行 + 请求头行，按求值顺序），为空走旧口径
     * @param params     平铺参数树（可含多种 param_type），parent_id 已重建
     * @param outputs    输出规则（调试解析时用）
     * @param image      图片字节，可为空
     * @param ctx        调用上下文（设备编码、任务号等）
     * @return 拼装结果
     */
    public InvokeRequest build(AiConfig config, AiAuth auth, List<AiHeaderBo> headerRows, List<AiParam> params,
                               List<AiOutput> outputs, byte[] image, InvokeContext ctx) {
        AiAuth effectiveAuth = auth == null ? defaultAuth() : auth;
        List<AiParam> sorted = orderParams(params);
        ImageForms forms = ImageForms.of(image);

        Map<Long, AiParam> byId = new HashMap<>();
        for (AiParam param : sorted) {
            if (param.getId() != null) {
                byId.put(param.getId(), param);
            }
        }

        Map<String, String> variables = new LinkedHashMap<>();
        // 时间戳/随机串必须在整次请求内只生成一次：请求体里的 ts 参数与签名原串里的 ${ts}
        // 若各自取一次 now()，两处值必然不同，平台侧验签会稳定失败，且从调试页看不出原因。
        variables.put(SignSupport.SRC_TS, String.valueOf(System.currentTimeMillis()));
        variables.put(SignSupport.SRC_NONCE, IdUtil.fastSimpleUUID());
        // 参数值的展示形态：图片占位、密钥掩码、来源占位，供请求头清单引用项与回显共用
        Map<String, String> displayVars = new LinkedHashMap<>();
        Set<String> resolving = new LinkedHashSet<>();
        RequestBody body = new RequestBody(forms.raw() == null ? 0 : forms.raw().length);
        Map<String, String> query = new LinkedHashMap<>();
        Map<String, String> displayQuery = new LinkedHashMap<>();
        Map<String, String> headers = new LinkedHashMap<>();
        Map<String, String> cookies = new LinkedHashMap<>();
        Map<String, String> formFields = new LinkedHashMap<>();
        Map<String, String> displayFormFields = new LinkedHashMap<>();
        StringBuilder pathAppend = new StringBuilder();
        List<Part> parts = new ArrayList<>();
        List<String> emptyParams = new ArrayList<>();

        // 容器先建出来：数组/对象即使没有子节点也要按配置写出空结构，算法侧才能识别出「这里有个容器」
        for (AiParam param : sorted) {
            if (!isBody(param) || !AiParamNodeTypeEnum.isContainer(param.getNodeType())) {
                continue;
            }
            String path = accessPath(param, byId);
            if (StringUtils.isBlank(path)) {
                continue;
            }
            Object empty = AiParamNodeTypeEnum.ARRAY.getCode().equals(param.getNodeType())
                ? new ArrayList<>() : new LinkedHashMap<String, Object>();
            body.writeRaw(path, empty, param.getNodeType());
        }

        for (AiParam param : sorted) {
            if (AiParamNodeTypeEnum.isContainer(param.getNodeType())) {
                continue;
            }
            String value = resolveWithDependencies(param, config, ctx, forms, variables, byId, resolving);
            putVariables(param, variables, value);
            putDisplayVariables(param, displayVars, value, forms);
            // 「有键无值」记账：调试/预演照样发出去，但要在请求段标红提示
            if (StringUtils.isBlank(value) && needsInput(param)) {
                emptyParams.add(displayName(param));
            }

            String type = normalizedParamType(param);
            if (AiParamTypeEnum.PATH.getCode().equals(type)) {
                pathAppend.append('/').append(value == null ? "" : value);
            } else if (AiParamTypeEnum.QUERY.getCode().equals(type)) {
                query.put(param.getKeySegment(), value);
                displayQuery.put(param.getKeySegment(), displayValueOf(param, value, forms));
            } else if (AiParamTypeEnum.HEADER.getCode().equals(type)) {
                headers.put(param.getKeySegment(), value);
            } else if (AiParamTypeEnum.COOKIE.getCode().equals(type)) {
                cookies.put(param.getKeySegment(), value);
            } else if (AiParamTypeEnum.FORM.getCode().equals(type)) {
                formFields.put(param.getKeySegment(), value);
                displayFormFields.put(param.getKeySegment(), displayValueOf(param, value, forms));
            } else if (AiParamTypeEnum.MULTIPART.getCode().equals(type)) {
                parts.add(new Part(param.getKeySegment(), value, image, forms, param, param.getValueWrap()));
            } else {
                body.write(param, accessPath(param, byId), value, param.getValueWrap(), param.getNodeType());
            }
        }
        if (!cookies.isEmpty()) {
            headers.put("Cookie", joinPairs(cookies, "; ", "="));
        }

        String method = METHOD_NAMES.getOrDefault(
            effectiveAuth.getHttpMethod() == null ? "2" : effectiveAuth.getHttpMethod(), "POST");
        String contentType = resolveContentType(effectiveAuth, parts, formFields);
        // 签名放在参数求值之后：签名原串里可能出现参数变量
        String[] sign = sign(effectiveAuth, config, query, body.render(), variables, pathAppend.toString());
        // multipart 的图片必须按二进制发出去：若把 base64 文本塞进文件段，算法侧收到的是字符串而不是图片
        byte[] payloadBytes = parts.isEmpty() ? null : Part.renderBytes(parts);
        String payload = renderPayload(method, body.render(), formFields, parts);

        // 请求头清单落位（2026-12-12 子表决策）：清单非空时请求头完全由清单决定
        Map<String, String> headerDisplay = new LinkedHashMap<>();
        if (CollUtil.isEmpty(headerRows)) {
            // 兼容旧口径：没有清单时按「头名 + 前缀 + 令牌/签名」四件套落位
            placeSignHeader(effectiveAuth, headers, sign[1]);
            applyAuthHeader(effectiveAuth, config, headers);
        } else {
            evaluateHeaderRows(headerRows, config, headers, headerDisplay, variables, displayVars,
                new RowRuntime(method, pathOf(config.getApiUrl(), pathAppend.toString()),
                    canonicalQuery(query), payloadBytes, body.render(), sign[1], contentType));
        }

        String url = appendQuery(config.getApiUrl(), pathAppend.toString(), query);
        String displayUrl = appendQuery(config.getApiUrl(), pathAppend.toString(), displayQuery);

        InvokeRequest request = new InvokeRequest();
        request.setConfigId(config.getId());
        request.setAlgoName(config.getConfigName());
        request.setMethod(method);
        request.setUrl(url);
        request.setDisplayUrl(displayUrl);
        request.setHeaders(headers);
        request.setHeaderDisplay(headerDisplay);
        request.setPayload(payload);
        request.setPayloadBytes(payloadBytes);
        request.setContentType(contentType);
        request.setOutputs(outputs);
        request.setEmptyParams(emptyParams);
        request.setBodyForDisplay(renderDisplayPayload(method, body, displayFormFields, parts));
        request.setSignSource(sign[0]);
        request.setSignResult(sign[1]);
        request.setImageLength(image == null ? 0 : image.length);
        return request;
    }

    /**
     * 真正发送并解析
     *
     * @param request 已拼装好的请求
     * @param timeout 超时秒数，为空或非正数时用 10 秒
     * @return 调用结果
     */
    public InvokeResult invoke(InvokeRequest request, Integer timeout) {
        long start = System.currentTimeMillis();
        InvokeResult result = new InvokeResult();
        result.setMethod(request.getMethod());
        result.setUrl(request.getDisplayUrl());
        result.setHeaders(request.getDisplayHeaders());
        result.setRequestPayload(request.getDisplayPayload());
        result.setEmptyParams(request.getEmptyParams());
        result.setSignSource(request.getSignSource());
        result.setSignResult(request.getSignResult());

        HttpRequest.Builder builder;
        try {
            builder = HttpRequest.newBuilder().uri(URI.create(request.getUrl()))
                .timeout(Duration.ofSeconds(resolveTimeout(timeout)));
        } catch (Exception e) {
            result.setSuccess(false);
            result.setConclusion("请求地址不合法：" + e.getMessage());
            return result;
        }
        for (Map.Entry<String, String> entry : request.getHeaders().entrySet()) {
            if (StringUtils.isNotBlank(entry.getKey()) && entry.getValue() != null) {
                builder.header(entry.getKey(), entry.getValue());
            }
        }
        if (request.getContentType() != null) {
            builder.header("Content-Type", request.getContentType());
        }
        HttpRequest.BodyPublisher publisher;
        if (request.getPayloadBytes() != null && request.getPayloadBytes().length > 0) {
            publisher = HttpRequest.BodyPublishers.ofByteArray(request.getPayloadBytes());
        } else {
            publisher = StringUtils.isBlank(request.getPayload())
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(request.getPayload(), StandardCharsets.UTF_8);
        }
        builder.method(request.getMethod(), publisher);

        try {
            HttpResponse<String> response = httpClient.send(builder.build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            result.setStatusCode(response.statusCode());
            result.setCostMs(System.currentTimeMillis() - start);
            String raw = StrUtil.nullToEmpty(response.body());
            result.setRawLength(raw.getBytes(StandardCharsets.UTF_8).length);
            result.setRawFullLength(raw.length());
            result.setRawBody(truncate(raw));
            result.setRawTruncated(raw.length() > RESPONSE_DISPLAY_LIMIT);

            boolean httpOk = response.statusCode() >= 200 && response.statusCode() < 300;
            result.setSuccess(httpOk);
            if (!httpOk) {
                result.setConclusion("调用失败：HTTP " + response.statusCode() + "，"
                    + abbreviate(raw, 200));
                return result;
            }
            // HTTP 成功再看业务：解析失败要如实说清是哪一步失败，不能含糊成「没有结果」
            ResultParser.Result parsed = ResultParser.parse(raw, request.getOutputs());
            result.setParsed(parsed);
            result.setConclusion(conclusionOf(parsed, request.getEmptyParams()));
            return result;
        } catch (java.net.http.HttpTimeoutException e) {
            result.setCostMs(System.currentTimeMillis() - start);
            result.setSuccess(false);
            result.setConclusion("调用超时：" + resolveTimeout(timeout) + " 秒内没有收到响应");
            return result;
        } catch (Exception e) {
            result.setCostMs(System.currentTimeMillis() - start);
            result.setSuccess(false);
            result.setConclusion("调用异常：" + e.getClass().getSimpleName() + " - "
                + abbreviate(StrUtil.nullToEmpty(e.getMessage()), 200));
            return result;
        }
    }

    /**
     * 生成调用结论
     * <p>
     * 三种结论：识别到结果 / 未识别到结果 / 解析失败。三者对使用者的意思完全不同，
     * 混成一句「无结果」会让人以为算法判了不是火情。
     *
     * @param parsed      解析结果
     * @param emptyParams 有键无值的参数名
     * @return 一句话结论
     */
    private String conclusionOf(ResultParser.Result parsed, List<String> emptyParams) {
        StringBuilder sb = new StringBuilder();
        if (parsed.getMessage() != null) {
            sb.append("解析失败：").append(parsed.getMessage());
        } else if (Boolean.TRUE.equals(parsed.getHasAlarm())) {
            sb.append("识别到 ").append(StringUtils.blankToDefault(parsed.getAlarmType(), "结果"));
            if (parsed.getConfidence() != null) {
                sb.append("，置信度 ").append(parsed.getConfidence().toPlainString());
            }
        } else {
            sb.append("未识别到结果");
            if (parsed.getConfidence() != null) {
                sb.append("（置信度 ").append(parsed.getConfidence().toPlainString()).append("）");
            }
        }
        if (!parsed.getMissing().isEmpty()) {
            sb.append("；缺少必填槽位：").append(String.join("、", parsed.getMissing()));
        }
        if (!emptyParams.isEmpty()) {
            sb.append("；有 ").append(emptyParams.size())
                .append(" 个必填参数未填值，本次调试结果不代表真实效果");
        }
        return sb.toString();
    }

    /**
     * 带依赖求值：depends_on 里列出的节点先算，再算自己
     * <p>
     * 保存时已做过环检测，这里再带一个 visiting 集合兜底，避免导入的脏数据把调试线程卡死。
     *
     * @param param     当前参数
     * @param config    算法配置
     * @param ctx       调用上下文
     * @param forms     图片形态
     * @param variables 变量表（就地写入）
     * @param byId      节点表
     * @param resolving 求值中的节点 key（防环）
     * @return 参数值
     */
    private String resolveWithDependencies(AiParam param, AiConfig config, InvokeContext ctx, ImageForms forms,
                                           Map<String, String> variables, Map<Long, AiParam> byId,
                                           Set<String> resolving) {
        String key = StringUtils.blankToDefault(param.getParamKey(), param.getKeySegment());
        if (variables.containsKey(key)) {
            return variables.get(key);
        }
        if (!resolving.add(key)) {
            log.warn("参数依赖成环，按空值跳过: {}", key);
            return null;
        }
        if (StringUtils.isNotBlank(param.getDependsOn())) {
            for (String depKey : StrUtil.split(param.getDependsOn(), ',')) {
                String dep = StringUtils.trim(depKey);
                if (StringUtils.isBlank(dep)) {
                    continue;
                }
                AiParam target = findParam(dep, byId, param.getConfigId());
                if (target != null && !variables.containsKey(dep)) {
                    resolveWithDependencies(target, config, ctx, forms, variables, byId, resolving);
                }
            }
        }
        String value = resolveValue(param, config, ctx, forms, variables);
        resolving.remove(key);
        variables.put(key, value);
        return value;
    }

    /**
     * 在平铺树里按 param_key 找节点
     *
     * @param key      路径
     * @param byId     按 id 的索引
     * @param configId 配置主键
     * @return 节点，找不到返回 null
     */
    private AiParam findParam(String key, Map<Long, AiParam> byId, Long configId) {
        for (AiParam param : byId.values()) {
            if (configId == null || configId.equals(param.getConfigId())) {
                if (key.equals(param.getParamKey())) {
                    return param;
                }
            }
        }
        return null;
    }

    /**
     * 求单个叶子参数的值
     * <p>
     * 值的来源完全由配置决定：图片、密钥、设备信息、时间戳、随机串、表达式。
     *
     * @param param     参数行
     * @param config    算法配置
     * @param ctx       调用上下文
     * @param forms     图片形态
     * @param variables 已算出的变量表
     * @return 参数值，可能为空
     */
    private String resolveValue(AiParam param, AiConfig config, InvokeContext ctx,
                                ImageForms forms, Map<String, String> variables) {
        String source = param.getValueSource();
        if (StringUtils.isBlank(source)) {
            return StrUtil.nullToEmpty(param.getFixedValue());
        }
        return switch (source) {
            case "21" -> switchImg(param, forms);
            case "31" -> StrUtil.nullToEmpty(param.getFixedValue());
            case "32" -> resolveSecret(param, config);
            case "33" -> config.getConfigName();
            case "34" -> config.getVersion();
            case "41" -> ctx == null ? null : ctx.getDeviceCode();
            case "42" -> ctx == null ? null : ctx.getDeviceName();
            case "43" -> ctx == null ? null : ctx.getNodeCode();
            case "44" -> ctx == null || ctx.getFrameNo() == null ? null : String.valueOf(ctx.getFrameNo());
            case "45" -> ctx == null || ctx.getGrabTime() == null
                ? DateUtil.format(new java.util.Date(), "yyyy-MM-dd HH:mm:ss")
                : DateUtil.format(ctx.getGrabTime(), "yyyy-MM-dd HH:mm:ss");
            case "46" -> ctx == null ? null : ctx.getTaskNo();
            case "51" -> variables.getOrDefault(SignSupport.SRC_TS, String.valueOf(System.currentTimeMillis()));
            case "52" -> variables.getOrDefault(SignSupport.SRC_NONCE, IdUtil.fastSimpleUUID());
            case "53" -> forms.raw() == null ? null : DigestUtil.md5Hex(forms.raw());
            case "54" -> ParamOrderResolver.fillVariables(param.getValueExpr(), variables);
            case "55" -> digestOf(param, variables);
            case "56" -> ParamOrderResolver.fillVariables(param.getValueExpr(), variables);
            default -> StrUtil.nullToEmpty(param.getFixedValue());
        };
    }

    /**
     * 取图片参数值
     *
     * @param param 参数行
     * @param forms 图片形态
     * @return 图片值
     */
    private String switchImg(AiParam param, ImageForms forms) {
        if (forms.raw() == null) {
            return null;
        }
        String mode = param.getImageMode() == null ? AiImageModeEnum.BASE64.getCode() : param.getImageMode();
        if (AiImageModeEnum.DATA_URI.getCode().equals(mode)) {
            return forms.dataUri();
        }
        if (AiImageModeEnum.URL.getCode().equals(mode)) {
            return StringUtils.blankToDefault(param.getFixedValue(), null);
        }
        // multipart 的图片走二进制段；文本求值给出 base64，供占位与摘要使用
        return forms.base64();
    }

    /**
     * 取密钥：优先按 secret_ref 指定配置项，否则用当前算法的 appKey
     *
     * @param param  参数行
     * @param config 算法配置
     * @return 明文密钥，配置里没有时返回 null
     */
    private String resolveSecret(AiParam param, AiConfig config) {
        String ref = StringUtils.trim(param.getSecretRef());
        if (StringUtils.isBlank(ref) || "appKey".equalsIgnoreCase(ref)) {
            String cipher = config.getAppKey();
            return StringUtils.isBlank(cipher) ? null : aiKeyCipher.decrypt(cipher);
        }
        if ("appId".equalsIgnoreCase(ref)) {
            return config.getAppId();
        }
        return null;
    }

    /**
     * 加密值：对表达式求值后做摘要
     *
     * @param param     参数行
     * @param variables 变量表
     * @return 摘要结果
     */
    private String digestOf(AiParam param, Map<String, String> variables) {
        String plain = ParamOrderResolver.fillVariables(param.getValueExpr(), variables);
        if (StringUtils.isBlank(plain)) {
            return null;
        }
        return "1".equals(param.getEncryptFlag()) ? DigestUtil.md5Hex(plain) : plain;
    }

    /**
     * 参数变量名：优先 var_name，没有就用路径，保证表达式引用能对得上
     *
     * @param param     参数行
     * @param variables 变量表（就地写入）
     * @param value     参数值
     */
    private void putVariables(AiParam param, Map<String, String> variables, String value) {
        String key = StringUtils.blankToDefault(param.getParamKey(), param.getKeySegment());
        if (StringUtils.isNotBlank(key)) {
            variables.put(key, value);
        }
        if (StringUtils.isNotBlank(param.getVarName())) {
            variables.put(param.getVarName(), value);
        }
    }

    /**
     * 按层级 + 同级次序排序
     * <p>
     * 父节点一定排在子节点之前，才能先建容器再写叶子。
     *
     * @param params 平铺参数树
     * @return 排好序的新列表
     */
    public List<AiParam> orderParams(List<AiParam> params) {
        if (params == null || params.isEmpty()) {
            return new ArrayList<>();
        }
        List<AiParam> sorted = new ArrayList<>(params);
        sorted.sort((a, b) -> {
            int la = a.getNodeLevel() == null ? 0 : a.getNodeLevel();
            int lb = b.getNodeLevel() == null ? 0 : b.getNodeLevel();
            if (la != lb) {
                return Integer.compare(la, lb);
            }
            int sa = a.getSortNo() == null ? 0 : a.getSortNo();
            int sb = b.getSortNo() == null ? 0 : b.getSortNo();
            return Integer.compare(sa, sb);
        });
        return sorted;
    }

    /**
     * 生成 JSON 写入路径：数组容器的子节点用 [下标]，对象容器用 .键名
     * <p>
     * 该结果必须与 b_ai_param.param_key 完全一致：库里存的已经是方括号路径
     * （保存时由 AiParamTreeSupport.keyPath() 派生），执行端直接用同一条路径写 JSON，
     * 不再保留「点号一套、方括号一套」的第二套真相。
     *
     * @param param 当前节点
     * @param byId  按 id 的索引
     * @return 写入路径
     */
    public String accessPath(AiParam param, Map<Long, AiParam> byId) {
        // param_key 在保存时已按树派生为方括号路径，能取到就直接用它，保证写 JSON 与库里完全同一套真相；
        // 只有历史脏数据/未落库的临时节点才走下面的兜底重算。
        String storedKey = param.getParamKey();
        if (StringUtils.isNotBlank(storedKey)) {
            return storedKey;
        }
        List<String> segments = new ArrayList<>();
        List<String> parentTypes = new ArrayList<>();
        AiParam current = param;
        Set<Long> guard = new LinkedHashSet<>();
        while (current != null) {
            segments.add(0, current.getKeySegment());
            AiParam parent = current.getParentId() == null ? null : byId.get(current.getParentId());
            parentTypes.add(0, parent == null ? null : parent.getNodeType());
            if (parent == null || !guard.add(parent.getId())) {
                break;
            }
            current = parent;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < segments.size(); i++) {
            String segment = segments.get(i);
            if (StringUtils.isBlank(segment)) {
                continue;
            }
            String parentType = i < parentTypes.size() ? parentTypes.get(i) : null;
            if (i > 0 && AiParamNodeTypeEnum.ARRAY.getCode().equals(parentType)) {
                sb.append('[').append(segment).append(']');
            } else if (i > 0) {
                sb.append('.').append(segment);
            } else {
                sb.append(segment);
            }
        }
        return sb.toString();
    }

    /**
     * 计算签名（不落请求头）
     * <p>
     * 签名结果放进哪个请求头由两处决定：有请求头清单时走「签名结果」段（36.1 段类型 6），
     * 没有清单时退回「头名 + 前缀」四件套（placeSignHeader）。
     *
     * @param auth      鉴权配置
     * @param config    算法配置
     * @param query     query 参数（签名原串可能用到）
     * @param bodyText  请求体文本（签名原串可能用到）
     * @param variables 变量表
     * @param pathExtra 追加在路径上的值
     * @return [签名原文, 签名结果]
     */
    private String[] sign(AiAuth auth, AiConfig config,
                          Map<String, String> query, String bodyText,
                          Map<String, String> variables, String pathExtra) {
        if (!AiAuthTypeEnum.isSign(auth.getAuthType())) {
            return new String[]{null, null};
        }
        Map<String, String> signVars = new LinkedHashMap<>(variables);
        signVars.put(SignSupport.SRC_METHOD, METHOD_NAMES.getOrDefault(
            auth.getHttpMethod() == null ? "2" : auth.getHttpMethod(), "POST"));
        signVars.put(SignSupport.SRC_PATH, pathOf(config.getApiUrl(), pathExtra));
        signVars.put(SignSupport.SRC_QUERY, JsonPathSupport.toQuery(query));
        signVars.put(SignSupport.SRC_BODY, StrUtil.nullToEmpty(bodyText));
        signVars.put(SignSupport.SRC_APP_ID, StrUtil.nullToEmpty(config.getAppId()));
        signVars.put(SignSupport.SRC_APP_KEY,
            config.getAppKey() == null ? "" : StrUtil.nullToEmpty(aiKeyCipher.decrypt(config.getAppKey())));
        if (!signVars.containsKey(SignSupport.SRC_TS)) {
            signVars.put(SignSupport.SRC_TS, String.valueOf(System.currentTimeMillis()));
        }
        if (!signVars.containsKey(SignSupport.SRC_NONCE)) {
            signVars.put(SignSupport.SRC_NONCE, IdUtil.fastSimpleUUID());
        }
        String source = SignSupport.buildSource(auth, signVars);
        String signature = SignSupport.sign(auth, signVars);
        return new String[]{source, StringUtils.isBlank(signature) ? null : signature};
    }

    /**
     * 旧口径签名落位：签名结果写进「鉴权头名 + 前缀」（无请求头清单时的兼容路径）
     *
     * @param auth      鉴权配置
     * @param headers   请求头（就地写入）
     * @param signature 签名结果，为空不写
     */
    private void placeSignHeader(AiAuth auth, Map<String, String> headers, String signature) {
        if (StringUtils.isBlank(signature)) {
            return;
        }
        String headerName = StringUtils.blankToDefault(auth.getHeaderName(), "Authorization");
        String prefix = StrUtil.nullToEmpty(auth.getHeaderPrefix());
        headers.put(headerName, prefix + signature);
    }

    /**
     * 写普通鉴权头（非签名类）
     *
     * @param auth    鉴权配置
     * @param config  算法配置
     * @param headers 请求头（就地写入）
     */
    private void applyAuthHeader(AiAuth auth, AiConfig config, Map<String, String> headers) {
        String type = auth.getAuthType();
        if (StringUtils.isBlank(type) || AiAuthTypeEnum.NONE.getCode().equals(type)
            || AiAuthTypeEnum.SIGN.getCode().equals(type)) {
            return;
        }
        String headerName = StringUtils.blankToDefault(auth.getHeaderName(), defaultHeaderName(type));
        String prefix = StringUtils.blankToDefault(auth.getHeaderPrefix(), defaultPrefix(type));
        String token = tokenOf(auth, config);
        if (StringUtils.isBlank(token)) {
            return;
        }
        if (AiAuthTypeEnum.BASIC.getCode().equals(type)) {
            token = Base64.getEncoder().encodeToString(
                (StrUtil.nullToEmpty(config.getAppId()) + ":" + token).getBytes(StandardCharsets.UTF_8));
        }
        headers.put(headerName, prefix + token);
    }

    /**
     * 按请求头清单逐行求值并落位（2026-12-11 扁平段列表口径）
     * <p>
     * 子表顺序即求值顺序（变量行恒在请求头行之前落库）；停用行整行跳过；
     * 每行值 = 各段求值后按段间分隔符拼接；send=false 只把值留给后面的行引用，
     * send=true 才写进 HTTP 请求头。每行同时产出「真实值」与「展示值」：
     * 密钥字段一律掩码，图片占位，来源占位，供预演与调试回显使用。
     *
     * @param rows          请求头清单
     * @param config        算法配置（取密钥字段）
     * @param headers       请求头（就地写入真实值）
     * @param headerDisplay 请求头展示值（就地写入，与 headers 同键）
     * @param variables     参数变量表（引用项 kind=param 用）
     * @param displayVars   参数展示值表（与 variables 同键）
     * @param rt            运行时上下文（方法/路径/查询串/请求体/签名）
     */
    private void evaluateHeaderRows(List<AiHeaderBo> rows, AiConfig config,
                                    Map<String, String> headers, Map<String, String> headerDisplay,
                                    Map<String, String> variables, Map<String, String> displayVars,
                                    RowRuntime rt) {
        // 行值表：变量行与请求头行都登记，后面的行按名称引用（36.1 引用项 kind=row）
        Map<String, String> rowValues = new LinkedHashMap<>();
        Map<String, String> rowDisplays = new LinkedHashMap<>();
        for (AiHeaderBo row : rows) {
            if (Boolean.FALSE.equals(row.getEnabled())) {
                continue;
            }
            String name = StrUtil.nullToEmpty(row.getName());
            // 行间分隔符按原值拼接：空 = 直接相连（null 兼容为空）
            String sep = StrUtil.nullToEmpty(row.getSep());
            StringBuilder real = new StringBuilder();
            StringBuilder display = new StringBuilder();
            List<AiHeaderSegment> segments = row.getSegments();
            if (CollUtil.isNotEmpty(segments)) {
                for (int i = 0; i < segments.size(); i++) {
                    if (i > 0) {
                        real.append(sep);
                        display.append(sep);
                    }
                    String[] seg = evalSegment(segments.get(i), config, variables, displayVars, rowValues,
                        rowDisplays, headers, rt);
                    real.append(seg[0]);
                    display.append(seg[1]);
                }
            }
            rowValues.put(name, real.toString());
            rowDisplays.put(name, display.toString());
            if (Boolean.TRUE.equals(row.getSend()) && StringUtils.isNotBlank(name)) {
                headers.put(name, real.toString());
                headerDisplay.put(name, display.toString());
            }
        }
    }

    /**
     * 求一个段的值
     * <p>
     * 返回 [真实值, 展示值]：展示值只在「密钥字段」上与真实值不同（掩码）。
     * 勾了加密的段先对段内容求摘要、按输出编码输出（HMAC 系按密钥来源二选一取密钥）。
     *
     * @param segment     段
     * @param config      算法配置
     * @param variables   参数变量表
     * @param displayVars 参数展示值表
     * @param rowValues   前面各行的真实值
     * @param rowDisplays 前面各行的展示值
     * @param headers     已落位的请求头（运行时请求头段用）
     * @param rt          运行时上下文
     * @return [真实值, 展示值]
     */
    private String[] evalSegment(AiHeaderSegment segment, AiConfig config,
                                 Map<String, String> variables, Map<String, String> displayVars,
                                 Map<String, String> rowValues, Map<String, String> rowDisplays,
                                 Map<String, String> headers, RowRuntime rt) {
        String type = StringUtils.blankToDefault(segment.getType(), "");
        String real;
        String display;
        switch (type) {
            case "1" -> {
                // 固定值段：手填的字面量
                real = StrUtil.nullToEmpty(segment.getText());
                display = real;
            }
            case "2" -> {
                // 引用其他字段：引用项按段内连接符拼接（空 = 直接相连，长度 ≤ 16 由保存校验保证）
                String refSep = StrUtil.nullToEmpty(segment.getRefSep());
                StringBuilder r = new StringBuilder();
                StringBuilder d = new StringBuilder();
                List<AiSegmentRef> refs = segment.getRefs();
                if (CollUtil.isNotEmpty(refs)) {
                    for (int i = 0; i < refs.size(); i++) {
                        if (i > 0) {
                            r.append(refSep);
                            d.append(refSep);
                        }
                        String[] ref = evalRef(refs.get(i), config, variables, displayVars,
                            rowValues, rowDisplays, headers, rt);
                        r.append(ref[0]);
                        d.append(ref[1]);
                    }
                }
                real = r.toString();
                display = d.toString();
            }
            case "3" -> {
                // 时间戳：单位 + 偏移秒数 + 格式（数字或 ISO8601）
                real = timestampValue(segment.getUnit(), segment.getOffset(), segment.getFormat());
                display = real;
            }
            case "4" -> {
                // 随机串：UUID / 十六进制（可定长度），每次求值重新生成
                real = nonceValue(segment.getMode(), segment.getLength());
                display = real;
            }
            case "5" -> {
                // 密钥字段：服务端解密注入；值里不出现明文密钥，展示一律掩码
                real = keyField(config, segment.getKeyRef());
                display = SECRET_MASK;
            }
            case "6" -> {
                // 签名结果：签名关闭时为空串，页面红字提示由前端负责
                real = StrUtil.nullToEmpty(rt.signature());
                display = real;
            }
            case "7" -> {
                real = rt.method();
                display = real;
            }
            case "8" -> {
                real = rt.path();
                display = real;
            }
            case "10" -> {
                real = rt.canonicalQuery();
                display = real;
            }
            case "11" -> {
                // 请求体摘要：multipart 按原始字节算，其余按请求体文本算
                real = bodyDigestByAlg(rt, segment.getDigestAlg());
                display = real;
            }
            case "12" -> {
                real = runtimeHeaderValue(headers, rt.contentType(), segment.getRuntimeHeader());
                display = maskByName(segment.getRuntimeHeader(), real);
            }
            default -> {
                // 未知段类型：求值为空串，让调试回显暴露问题而不是抛错中断
                real = "";
                display = "";
            }
        }
        if (segment.getEncrypt() != null) {
            real = encryptValue(real, segment.getEncrypt(), config, rowValues);
            // 摘要输出不是明文密钥，展示与真实一致（签名结果本就回显，口径相同）
            display = real;
        }
        return new String[]{real, display};
    }

    /**
     * 求一个引用项的值
     *
     * @param ref         引用项
     * @param config      算法配置
     * @param variables   参数变量表
     * @param displayVars 参数展示值表
     * @param rowValues   前面各行的真实值
     * @param rowDisplays 前面各行的展示值
     * @param headers     已落位的请求头
     * @param rt          运行时上下文
     * @return [真实值, 展示值]
     */
    private String[] evalRef(AiSegmentRef ref, AiConfig config,
                             Map<String, String> variables, Map<String, String> displayVars,
                             Map<String, String> rowValues, Map<String, String> rowDisplays,
                             Map<String, String> headers, RowRuntime rt) {
        String kind = StringUtils.blankToDefault(ref.getKind(), "");
        return switch (kind) {
            case "text" -> new String[]{StrUtil.nullToEmpty(ref.getValue()), StrUtil.nullToEmpty(ref.getValue())};
            case "param" -> {
                // 输入参数叶子全路径：真实值取变量表，展示值按参数分类脱敏
                String real = variables.get(ref.getValue());
                String display = displayVars.getOrDefault(ref.getValue(), StrUtil.nullToEmpty(real));
                yield new String[]{StrUtil.nullToEmpty(real), display};
            }
            case "row" -> {
                String real = rowValues.get(ref.getValue());
                String display = rowDisplays.getOrDefault(ref.getValue(), StrUtil.nullToEmpty(real));
                yield new String[]{StrUtil.nullToEmpty(real), display};
            }
            case "ts" -> new String[]{timestampValue(ref.getUnit(), null, "1"),
                timestampValue(ref.getUnit(), null, "1")};
            case "nonce" -> new String[]{nonceValue("2", null), nonceValue("2", null)};
            case "key" -> new String[]{keyField(config, ref.getValue()), SECRET_MASK};
            case "sign" -> new String[]{StrUtil.nullToEmpty(rt.signature()), StrUtil.nullToEmpty(rt.signature())};
            case "method" -> new String[]{rt.method(), rt.method()};
            case "path" -> new String[]{rt.path(), rt.path()};
            case "query" -> new String[]{rt.canonicalQuery(), rt.canonicalQuery()};
            case "digest" -> new String[]{bodyDigestByAlg(rt, ref.getDigestAlg()),
                bodyDigestByAlg(rt, ref.getDigestAlg())};
            case "runtimeHeader" -> {
                String real = runtimeHeaderValue(headers, rt.contentType(), ref.getValue());
                yield new String[]{real, maskByName(ref.getValue(), real)};
            }
            default -> new String[]{"", ""};
        };
    }

    /**
     * 取密钥字段：appId / appKey / appSecret（appKey 与 appSecret 同源，库里只有一份密文）
     *
     * @param config 算法配置
     * @param name   密钥字段名
     * @return 明文值，未配置返回空串
     */
    private String keyField(AiConfig config, String name) {
        String ref = StringUtils.trim(name);
        if ("appId".equalsIgnoreCase(ref)) {
            return StrUtil.nullToEmpty(config.getAppId());
        }
        if (StringUtils.isBlank(ref) || "appKey".equalsIgnoreCase(ref) || "appSecret".equalsIgnoreCase(ref)) {
            String cipher = config.getAppKey();
            return cipher == null ? "" : StrUtil.nullToEmpty(aiKeyCipher.decrypt(cipher));
        }
        return "";
    }

    /**
     * 段级加密：对段内容求摘要并按输出编码输出
     * <p>
     * 1 MD5 / 2 SHA256 / 3 HMAC-SHA256 / 4 HMAC-SHA1 / 5 HMAC-MD5；
     * 输出编码 1 小写 hex（默认）/ 2 大写 hex / 3 Base64。
     *
     * @param content   段内容
     * @param encrypt   加密配置
     * @param config    算法配置（密钥来源=密钥字段时用）
     * @param rowValues 前面各行的真实值（密钥来源=引用前面的行时用）
     * @return 摘要文本
     */
    private String encryptValue(String content, AiSegmentEncrypt encrypt, AiConfig config,
                                Map<String, String> rowValues) {
        byte[] plain = StrUtil.nullToEmpty(content).getBytes(StandardCharsets.UTF_8);
        byte[] digest;
        String alg = StringUtils.blankToDefault(encrypt.getAlg(), "1");
        switch (alg) {
            case "2" -> digest = DigestUtil.sha256(plain);
            case "3", "4", "5" -> {
                byte[] key = hmacKey(encrypt, config, rowValues).getBytes(StandardCharsets.UTF_8);
                HmacAlgorithm algorithm = switch (alg) {
                    case "3" -> HmacAlgorithm.HmacSHA256;
                    case "4" -> HmacAlgorithm.HmacSHA1;
                    default -> HmacAlgorithm.HmacMD5;
                };
                digest = new HMac(algorithm, key).digest(plain);
            }
            default -> digest = DigestUtil.md5(plain);
        }
        if ("3".equals(encrypt.getOutput())) {
            return Base64.getEncoder().encodeToString(digest);
        }
        String hex = HexUtil.encodeHexStr(digest);
        return "2".equals(encrypt.getOutput()) ? hex.toUpperCase() : hex;
    }

    /**
     * 取 HMAC 密钥：密钥来源 1 密钥字段（默认）/ 2 引用前面的行（支持两轮 HMAC）
     *
     * @param encrypt   加密配置
     * @param config    算法配置
     * @param rowValues 前面各行的真实值
     * @return 密钥明文
     */
    private String hmacKey(AiSegmentEncrypt encrypt, AiConfig config, Map<String, String> rowValues) {
        if ("2".equals(encrypt.getKeySource())) {
            return StrUtil.nullToEmpty(rowValues.get(encrypt.getKeyRowRef()));
        }
        return keyField(config, encrypt.getSecretRef());
    }

    /**
     * 请求体摘要（按算法编码）：1 SHA256 / 2 MD5 / 3 SHA1，缺省 SHA256
     *
     * @param rt 运行时上下文
     * @param alg 算法编码
     * @return 小写 hex 摘要
     */
    private String bodyDigestByAlg(RowRuntime rt, String alg) {
        byte[] bytes = rt.bodyBytes() != null
            ? rt.bodyBytes()
            : StrUtil.nullToEmpty(rt.bodyText()).getBytes(StandardCharsets.UTF_8);
        return switch (StringUtils.blankToDefault(alg, "1")) {
            case "2" -> DigestUtil.md5Hex(bytes);
            case "3" -> DigestUtil.sha1Hex(bytes);
            default -> DigestUtil.sha256Hex(bytes);
        };
    }

    /**
     * 规范化查询串：query 按 key 字典序排序后 URL 编码、用 & 连接（对应签名里的 canonicalQueryString）
     *
     * @param query query 参数
     * @return 规范化串，无参数为空串
     */
    private String canonicalQuery(Map<String, String> query) {
        if (query == null || query.isEmpty()) {
            return "";
        }
        Map<String, String> sorted = new TreeMap<>(query);
        return JsonPathSupport.toQuery(sorted);
    }

    /**
     * 取运行时请求头的值：先查已落位请求头，Content-Type 用计算出的传输类型
     *
     * @param headers     已落位请求头
     * @param contentType 计算出的 Content-Type
     * @param name        头名称
     * @return 头值，取不到为空串
     */
    private String runtimeHeaderValue(Map<String, String> headers, String contentType, String name) {
        String target = StringUtils.trim(name);
        if (StringUtils.isBlank(target)) {
            return "";
        }
        String exact = headers.get(target);
        if (exact != null) {
            return exact;
        }
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(target)) {
                return StrUtil.nullToEmpty(entry.getValue());
            }
        }
        if ("Content-Type".equalsIgnoreCase(target)) {
            return StrUtil.nullToEmpty(contentType);
        }
        return "";
    }

    /**
     * 按头名判断是否要掩码（与 InvokeRequest.getDisplayHeaders 的关键词规则同口径）
     *
     * @param name  头名称
     * @param value 头值
     * @return 展示值
     */
    private String maskByName(String name, String value) {
        String lower = StrUtil.nullToEmpty(name).toLowerCase();
        if ((lower.contains("key") || lower.contains("auth") || lower.contains("token")
            || lower.contains("secret")) && StringUtils.isNotBlank(value)) {
            return SECRET_MASK;
        }
        return value;
    }

    /**
     * 时间戳求值：单位（1秒 2毫秒）+ 偏移秒数 + 格式（1数字 2 ISO8601）
     *
     * @param unit   单位编码
     * @param offset 偏移秒数（前端传字符串，统一转数字）
     * @param format 格式编码
     * @return 时间戳文本
     */
    private String timestampValue(String unit, Object offset, String format) {
        long offsetSeconds = 0;
        if (offset instanceof Number number) {
            offsetSeconds = number.longValue();
        } else if (offset != null) {
            try {
                offsetSeconds = Long.parseLong(StringUtils.trim(offset.toString()));
            } catch (NumberFormatException ignored) {
                // 偏移写坏按 0 处理，不让整次请求失败
            }
        }
        long millis = System.currentTimeMillis() + offsetSeconds * 1000L;
        if ("2".equals(format)) {
            return Instant.ofEpochMilli(millis).toString();
        }
        return "1".equals(unit) ? String.valueOf(millis / 1000L) : String.valueOf(millis);
    }

    /**
     * 随机串求值：1 UUID / 2（默认）三十二位十六进制，可定长度
     *
     * @param mode   形态编码
     * @param length 自定义十六进制位数（留空按形态默认）
     * @return 随机串
     */
    private String nonceValue(String mode, String length) {
        if ("1".equals(mode)) {
            return IdUtil.randomUUID();
        }
        int size = 0;
        if (length != null) {
            try {
                size = Integer.parseInt(StringUtils.trim(length.toString()));
            } catch (NumberFormatException ignored) {
                // 长度写坏按默认 32 位处理
            }
        }
        if (size <= 0 || size == 32) {
            return IdUtil.fastSimpleUUID();
        }
        StringBuilder sb = new StringBuilder(size);
        while (sb.length() < size) {
            sb.append(IdUtil.fastSimpleUUID());
        }
        return sb.substring(0, size);
    }

    /**
     * 参数值的展示形态：图片占位 / 密钥掩码 / 来源占位（占位串口径见第 48 条）
     *
     * @param param 参数行
     * @param value 参数真实值
     * @param forms 图片形态
     * @return 展示值
     */
    private String displayValueOf(AiParam param, String value, ImageForms forms) {
        if (AiParamCategoryEnum.IMAGE.getCode().equals(param.getParamCategory())) {
            return "<image: " + (forms.raw() == null ? 0 : forms.raw().length) + " bytes>";
        }
        if ("32".equals(param.getValueSource())) {
            return SECRET_MASK;
        }
        if (StringUtils.isBlank(value) && StringUtils.isNotBlank(param.getValueSource())) {
            // 配了来源但取不到值的叶子：显示来源占位，让配置者一眼看出「这里拼不出来」
            return "${source:" + param.getValueSource() + "}";
        }
        return StrUtil.nullToEmpty(value);
    }

    /**
     * 登记参数展示值（与 putVariables 同键），供请求头清单引用项 kind=param 脱敏
     *
     * @param param      参数行
     * @param displayVars 展示值表（就地写入）
     * @param value      参数真实值
     * @param forms      图片形态
     */
    private void putDisplayVariables(AiParam param, Map<String, String> displayVars, String value, ImageForms forms) {
        String display = displayValueOf(param, value, forms);
        String key = StringUtils.blankToDefault(param.getParamKey(), param.getKeySegment());
        if (StringUtils.isNotBlank(key)) {
            displayVars.put(key, display);
        }
        if (StringUtils.isNotBlank(param.getVarName())) {
            displayVars.put(param.getVarName(), display);
        }
    }

    /**
     * 请求头清单求值的运行时上下文
     * <p>
     * method / path / query 与签名要素同源；bodyBytes 是 multipart 原始字节（摘要用它），
     * bodyText 是 JSON/form 请求体文本；signature 是签名规则算出的结果（段类型 6 用）。
     *
     * @param method         请求方法
     * @param path           请求路径（不含协议与域名）
     * @param canonicalQuery 规范化查询串
     * @param bodyBytes      请求体字节（multipart 非空）
     * @param bodyText       请求体文本
     * @param signature      签名结果
     * @param contentType    计算出的 Content-Type
     */
    private record RowRuntime(String method, String path, String canonicalQuery,
                              byte[] bodyBytes, String bodyText, String signature, String contentType) {
    }

    /**
     * 取鉴权令牌：token_expr 支持 ${appId} / ${appKey} / ${deviceUuid} / ${region}
     *
     * @param auth   鉴权配置
     * @param config 算法配置
     * @return 令牌
     */
    private String tokenOf(AiAuth auth, AiConfig config) {
        Map<String, String> vars = new LinkedHashMap<>();
        vars.put("appId", StrUtil.nullToEmpty(config.getAppId()));
        vars.put("appKey", config.getAppKey() == null ? "" : StrUtil.nullToEmpty(aiKeyCipher.decrypt(config.getAppKey())));
        vars.put("deviceUuid", StrUtil.nullToEmpty(config.getDeviceUuid()));
        vars.put("region", StrUtil.nullToEmpty(config.getRegion()));
        String expr = StringUtils.trim(auth.getTokenExpr());
        if (StringUtils.isBlank(expr)) {
            return vars.get("appKey");
        }
        return ParamOrderResolver.fillVariables(expr, vars);
    }

    /**
     * 默认请求头名
     *
     * @param type 鉴权类型
     * @return 请求头名
     */
    private String defaultHeaderName(String type) {
        if (AiAuthTypeEnum.X_API_KEY.getCode().equals(type)) {
            return "x-api-key";
        }
        return "Authorization";
    }

    /**
     * 默认前缀
     *
     * @param type 鉴权类型
     * @return 前缀
     */
    private String defaultPrefix(String type) {
        if (AiAuthTypeEnum.BEARER.getCode().equals(type)) {
            return "Bearer ";
        }
        if (AiAuthTypeEnum.BASIC.getCode().equals(type)) {
            return "Basic ";
        }
        return "";
    }

    /**
     * 取路径部分（用于签名原串）
     *
     * @param apiUrl    接口地址
     * @param pathExtra 追加路径
     * @return 路径
     */
    private String pathOf(String apiUrl, String pathExtra) {
        if (StringUtils.isBlank(apiUrl)) {
            return StrUtil.nullToEmpty(pathExtra);
        }
        try {
            return URI.create(apiUrl).getPath() + StrUtil.nullToEmpty(pathExtra);
        } catch (Exception e) {
            return StrUtil.nullToEmpty(pathExtra);
        }
    }

    /**
     * 拼完整 URL：路径追加 + query
     *
     * @param apiUrl    接口地址
     * @param pathExtra 追加路径
     * @param query     query 参数
     * @return 完整地址
     */
    private String appendQuery(String apiUrl, String pathExtra, Map<String, String> query) {
        String url = StrUtil.nullToEmpty(apiUrl) + StrUtil.nullToEmpty(pathExtra);
        String qs = JsonPathSupport.toQuery(query);
        if (StringUtils.isBlank(qs)) {
            return url;
        }
        return url + (url.contains("?") ? "&" : "?") + qs;
    }

    /**
     * 决定 Content-Type
     *
     * @param auth       鉴权与传输配置
     * @param parts      multipart 段
     * @param formFields form 字段
     * @return content-type
     */
    private String resolveContentType(AiAuth auth, List<Part> parts, Map<String, String> formFields) {
        if (!parts.isEmpty()) {
            return "multipart/form-data; boundary=" + Part.BOUNDARY;
        }
        if (!formFields.isEmpty()) {
            return "application/x-www-form-urlencoded;charset=UTF-8";
        }
        return StringUtils.blankToDefault(auth.getContentType(), "application/json;charset=UTF-8");
    }

    /**
     * 是否密钥类参数：值要按 ****** 回显
     *
     * @param param 参数
     * @return true 密钥
     */
    private boolean isSecret(AiParam param) {
        return "32".equals(param.getValueSource());
    }

    /**
     * 生成最终请求体
     *
     * @param method     请求方法
     * @param json       已渲染的 JSON 请求体
     * @param formFields form 字段
     * @param parts      multipart 段
     * @return 请求体文本
     */
    private String renderPayload(String method, String json, Map<String, String> formFields, List<Part> parts) {
        if (!AiHttpMethodEnum.hasBody(methodCode(method))) {
            return null;
        }
        if (!parts.isEmpty()) {
            return Part.render(parts, null);
        }
        if (!formFields.isEmpty()) {
            return JsonPathSupport.toFormBody(formFields);
        }
        return json;
    }

    /**
     * 生成给配置者看的请求体：图片占位、密钥掩码
     *
     * @param method     请求方法
     * @param body       JSON 构造器（含展示根）
     * @param formFields 脱敏后的 form 字段
     * @param parts      multipart 段
     * @return 展示用请求体
     */
    private String renderDisplayPayload(String method, RequestBody body, Map<String, String> formFields,
                                        List<Part> parts) {
        if (!AiHttpMethodEnum.hasBody(methodCode(method))) {
            return null;
        }
        if (!parts.isEmpty()) {
            return Part.render(parts, SECRET_MASK);
        }
        if (!formFields.isEmpty()) {
            return JsonPathSupport.toFormBody(formFields);
        }
        return body.renderDisplay();
    }

    /**
     * 方法名转回编码（供 hasBody 判断）
     *
     * @param method 方法名
     * @return 编码
     */
    private String methodCode(String method) {
        for (Map.Entry<String, String> entry : METHOD_NAMES.entrySet()) {
            if (entry.getValue().equals(method)) {
                return entry.getKey();
            }
        }
        return "2";
    }

    /**
     * 默认鉴权配置：POST + JSON + 无鉴权
     *
     * @return 鉴权配置
     */
    public AiAuth defaultAuth() {
        AiAuth auth = new AiAuth();
        auth.setHttpMethod(AiHttpMethodEnum.POST.getCode());
        auth.setContentType("application/json;charset=UTF-8");
        auth.setAuthType(AiAuthTypeEnum.NONE.getCode());
        return auth;
    }

    /**
     * 截断回显报文
     *
     * @param text 原文
     * @return 截断后的文本
     */
    private String truncate(String text) {
        if (text == null) {
            return null;
        }
        return text.length() <= RESPONSE_DISPLAY_LIMIT ? text : text.substring(0, RESPONSE_DISPLAY_LIMIT);
    }

    /**
     * 短摘要
     *
     * @param text   原文
     * @param length 上限
     * @return 摘要
     */
    private String abbreviate(String text, int length) {
        if (text == null) {
            return "";
        }
        String flat = text.replaceAll("\\s+", " ");
        return flat.length() <= length ? flat : flat.substring(0, length) + "…";
    }

    /**
     * 超时兜底
     *
     * @param timeout 配置秒数
     * @return 可用秒数
     */
    private int resolveTimeout(Integer timeout) {
        return timeout != null && timeout > 0 ? timeout : DEFAULT_TIMEOUT_SECONDS;
    }

    /**
     * 是否 body 参数
     *
     * @param param 参数
     * @return body 返回 true
     */
    private boolean isBody(AiParam param) {
        return AiParamTypeEnum.BODY.getCode().equals(normalizedParamType(param));
    }

    /**
     * param_type 兜底为 body（树保存时所有节点都带位置，这里防脏数据）
     *
     * @param param 参数
     * @return 位置编码
     */
    private String normalizedParamType(AiParam param) {
        return StringUtils.blankToDefault(param.getParamType(), AiParamTypeEnum.BODY.getCode());
    }

    /**
     * 是否「需要传值」的叶子：required=1 或 need_input=1
     *
     * @param param 参数
     * @return 需要传值返回 true
     */
    private boolean needsInput(AiParam param) {
        return "1".equals(param.getRequired()) || "1".equals(param.getNeedInput());
    }

    /**
     * 展示名：中文名 → 本段键名 → 全路径
     *
     * @param param 参数
     * @return 展示名
     */
    private String displayName(AiParam param) {
        if (StringUtils.isNotBlank(param.getParamName())) {
            return param.getParamName();
        }
        return StringUtils.blankToDefault(param.getKeySegment(), param.getParamKey());
    }

    /**
     * 拼接键值对
     *
     * @param values  键值表
     * @param joiner  项间分隔
     * @param kvJoin  键值分隔
     * @return 拼接结果
     */
    private String joinPairs(Map<String, String> values, String joiner, String kvJoin) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            if (sb.length() > 0) {
                sb.append(joiner);
            }
            sb.append(entry.getKey()).append(kvJoin).append(StrUtil.nullToEmpty(entry.getValue()));
        }
        return sb.toString();
    }

    /**
     * 调用上下文：与算法无关的现场信息
     */
    @Data
    public static class InvokeContext {
        /** 设备编码 */
        private String deviceCode;
        /** 设备名称 */
        private String deviceName;
        /** 节点编码 */
        private String nodeCode;
        /** 帧序号 */
        private Integer frameNo;
        /** 抽帧时间 */
        private java.util.Date grabTime;
        /** 任务号 */
        private String taskNo;
    }

    /**
     * 拼装好的请求
     */
    @Data
    public static class InvokeRequest {
        private Long configId;
        private String algoName;
        private String method;
        /** 实际请求地址 */
        private String url;
        /** 请求地址（query 里的密钥已脱敏，供回显） */
        private String displayUrl;
        private Map<String, String> headers = new LinkedHashMap<>();
        /** 请求头展示值：有清单时密钥字段段已按掩码产出，回显优先用这份 */
        private Map<String, String> headerDisplay = new LinkedHashMap<>();
        private String payload;
        /** multipart 二进制请求体：非空时优先于 payload 发送 */
        private byte[] payloadBytes;
        private String contentType;
        private List<AiOutput> outputs;
        private List<String> emptyParams = new ArrayList<>();
        private String bodyForDisplay;
        /** 签名原文（仅签名鉴权有值） */
        private String signSource;
        /** 签名结果（仅签名鉴权有值） */
        private String signResult;
        /** 图片字节数，用于回显 <image: N bytes> */
        private int imageLength;

        /**
         * 给人看的请求体：图片换成占位符，避免把 base64 塞回浏览器
         *
         * @return 可回显的请求体
         */
        public String getDisplayPayload() {
            return StringUtils.isBlank(bodyForDisplay) ? null : bodyForDisplay;
        }

        /**
         * 回显地址：没有单独给脱敏地址时退回真实地址
         *
         * @return 可回显地址
         */
        public String getDisplayUrl() {
            return StringUtils.blankToDefault(displayUrl, url);
        }

        /**
         * 给人看的请求头：清单展示值优先（密钥字段段已掩码），其余按关键词掩码
         *
         * @return 掩码后的请求头
         */
        public Map<String, String> getDisplayHeaders() {
            Map<String, String> masked = new LinkedHashMap<>();
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                String key = StrUtil.nullToEmpty(entry.getKey());
                String override = headerDisplay.get(key);
                if (override != null) {
                    masked.put(key, override);
                    continue;
                }
                String lower = key.toLowerCase();
                if ((lower.contains("key") || lower.contains("auth") || lower.contains("token")
                    || lower.contains("secret")) && StringUtils.isNotBlank(entry.getValue())) {
                    masked.put(key, SECRET_MASK);
                } else {
                    masked.put(key, entry.getValue());
                }
            }
            return masked;
        }
    }

    /**
     * 一次调用的结果
     */
    @Data
    public static class InvokeResult {
        /** 是否调用成功（HTTP 层面） */
        private boolean success;
        /** 请求方法 */
        private String method;
        /** 请求地址 */
        private String url;
        /** 请求头（已掩码） */
        private Map<String, String> headers = new LinkedHashMap<>();
        /** 请求体（图片已占位） */
        private String requestPayload;
        /** HTTP 状态码 */
        private Integer statusCode;
        /** 耗时（毫秒） */
        private Long costMs;
        /** 原始报文（截断后） */
        private String rawBody;
        /** 原始报文是否被截断 */
        private boolean rawTruncated;
        /** 原始报文完整字节数 */
        private Integer rawLength;
        /** 原始报文完整字符数 */
        private Integer rawFullLength;
        /** 解析结果 */
        private ResultParser.Result parsed;
        /** 有键无值的参数名 */
        private List<String> emptyParams = new ArrayList<>();
        /** 一句话结论 */
        private String conclusion;
        /** 签名原文 */
        private String signSource;
        /** 签名结果 */
        private String signResult;
    }

    /**
     * 图片的三种形态
     *
     * @param raw     原始字节
     * @param base64  base64 文本
     * @param dataUri data URI 文本
     */
    public record ImageForms(byte[] raw, String base64, String dataUri) {

        /**
         * 由字节构造
         *
         * @param raw 原始字节
         * @return 形态对象
         */
        public static ImageForms of(byte[] raw) {
            if (raw == null || raw.length == 0) {
                return new ImageForms(null, null, null);
            }
            String b64 = Base64.getEncoder().encodeToString(raw);
            return new ImageForms(raw, b64, "data:image/jpeg;base64," + b64);
        }
    }

    /**
     * JSON 请求体构造器
     * <p>
     * 用树承载而不是自己拼字符串：嵌套路径、数组下标、类型转换都要正确。
     * 真实树是唯一真相——展示形态（脱敏）不在写入阶段另建一棵树，而是渲染展示时
     * 从真实树深拷贝派生，杜绝两棵树各自写入导致的口径漂移与类型降级。
     */
    private static class RequestBody {

        /** 请求体序列化配置：null 必须按位保留（数组稀疏下标的空槽语义），hutool 默认序列化会过滤掉 */
        private static final JSONConfig BODY_JSON_CONFIG = JSONConfig.create().setIgnoreNullValue(false);

        /**
         * 请求体树：java 集合承载（LinkedHashMap 保序）。
         * 不用 hutool 容器：其 add 会把 null/JSONNull 过滤掉，数组下标补位会死循环（详见 JsonPathSupport.write）
         */
        private final Map<String, Object> root = new LinkedHashMap<>();

        /**
         * 展示替换表：路径 → 占位文本。只登记需要脱敏的叶子（图片/密钥/来源占位），
         * 不在表里的叶子渲染展示时按真实值与真实类型呈现
         */
        private final Map<String, String> displayReplacements = new LinkedHashMap<>();

        /** 图片字节数，用于展示占位 */
        private final int imageLength;

        /**
         * 构造
         *
         * @param imageLength 图片字节数
         */
        RequestBody(int imageLength) {
            this.imageLength = imageLength;
        }

        /**
         * 写一个已渲染好的值（外壳已解析）：真实树只写一次；若该叶子属于脱敏范围，
         * 只登记替换表，展示形态由 {@link #renderDisplay()} 派生时统一替换
         *
         * @param param 参数
         * @param path  写入路径
         * @param value 原始值
         * @param wrap  值外壳模板
         * @param type  节点类型
         */
        void write(AiParam param, String path, String value, String wrap, String type) {
            Object finalValue = StringUtils.isNotBlank(wrap)
                ? renderWrap(wrap, value) : JsonPathSupport.wrap(value, type);
            String writeType = (finalValue instanceof Map || finalValue instanceof List)
                ? AiParamNodeTypeEnum.OBJECT.getCode() : type;
            JsonPathSupport.write(root, path, finalValue, writeType);
            String replacement = displayReplacementOf(param, value);
            if (replacement != null) {
                displayReplacements.put(path, replacement);
            }
        }

        /**
         * 按指定类型写值（容器预建专用，只写真实树，展示形态由真实树派生）
         *
         * @param path 写入路径
         * @param value 值
         * @param type  类型
         */
        void writeRaw(String path, Object value, String type) {
            JsonPathSupport.write(root, path, value, type);
        }

        /**
         * 计算脱敏叶子的占位文本；不属于脱敏范围返回 null（渲染展示时按真实值与真实类型呈现）
         *
         * @param param 参数
         * @param value 原始值文本
         * @return 占位文本，不需要脱敏返回 null
         */
        private String displayReplacementOf(AiParam param, String value) {
            if (AiParamCategoryEnum.IMAGE.getCode().equals(param.getParamCategory())) {
                return "<image: " + imageLength + " bytes>";
            }
            if ("32".equals(param.getValueSource())) {
                return SECRET_MASK;
            }
            if (StringUtils.isBlank(value) && StringUtils.isNotBlank(param.getValueSource())) {
                // 配了来源但取不到值的叶子：预演里显示来源占位（来源 55 必有固定值，不会落到这里）
                return "${source:" + param.getValueSource() + "}";
            }
            return null;
        }

        /**
         * 渲染值外壳
         *
         * @param wrap  外壳模板
         * @param value 实际值
         * @return 渲染后的对象
         */
        private Object renderWrap(String wrap, String value) {
            String escaped = JSONUtil.quote(StrUtil.nullToEmpty(value));
            String replaced = wrap.replace("${v}", escaped.substring(1, escaped.length() - 1));
            try {
                return JSONUtil.parse(replaced.isEmpty() ? JSONUtil.quote("") : replaced);
            } catch (Exception e) {
                log.warn("参数值外壳不是合法 JSON，按字符串处理: {}", abbreviateLocal(wrap));
                return value;
            }
        }

        /**
         * 输出 JSON 字符串
         *
         * @return JSON 文本
         */
        String render() {
            return root.isEmpty() ? null : JSONUtil.toJsonStr(root, BODY_JSON_CONFIG);
        }

        /**
         * 输出展示用 JSON：从真实树深拷贝派生，再替换脱敏叶子。
         * 非脱敏叶子与真实请求逐字一致（含 JSON 类型：数字不带引号、布尔保持布尔），
         * 展示是真实树的视图，不存在第二次写入造成类型漂移的可能
         *
         * @return JSON 文本，请求体为空返回 null
         */
        @SuppressWarnings("unchecked")
        String renderDisplay() {
            if (root.isEmpty()) {
                return null;
            }
            Map<String, Object> display = (Map<String, Object>) deepCopy(root);
            displayReplacements.forEach((path, replacement)
                -> JsonPathSupport.write(display, path, replacement, "1"));
            return JSONUtil.toJsonStr(display, BODY_JSON_CONFIG);
        }

        /**
         * 深拷贝请求体树：容器逐层复制、不可变值（字符串/数字/布尔/null）直接共享。
         * 替换脱敏叶子不能污染真实树，所以展示形态必须先拷贝再改
         *
         * @param node 树节点
         * @return 拷贝结果
         */
        private static Object deepCopy(Object node) {
            if (node instanceof Map) {
                Map<String, Object> copy = new LinkedHashMap<>();
                for (Map.Entry<String, Object> entry : ((Map<String, Object>) node).entrySet()) {
                    copy.put(entry.getKey(), deepCopy(entry.getValue()));
                }
                return copy;
            }
            if (node instanceof List) {
                List<Object> copy = new ArrayList<>(((List<?>) node).size());
                for (Object item : (List<Object>) node) {
                    copy.add(deepCopy(item));
                }
                return copy;
            }
            return node;
        }
    }

    /**
     * multipart 段
     *
     * @param name  字段名
     * @param value 文本值
     * @param image 图片字节
     * @param forms 图片形态
     * @param param 参数行
     * @param wrap  外壳模板
     */
    private record Part(String name, String value, byte[] image, ImageForms forms, AiParam param, String wrap) {

        /** multipart 分隔符：固定值便于回显与排查 */
        static final String BOUNDARY = "----RuoyiAiBoundary7d91";

        /**
         * 判断这一段是否为文件段
         *
         * @return true 二进制段
         */
        boolean isFile() {
            return image != null && AiParamCategoryEnum.IMAGE.getCode().equals(param.getParamCategory())
                && AiImageModeEnum.MULTIPART.getCode().equals(param.getImageMode());
        }

        /**
         * 文本段的值（应用外壳）
         *
         * @param secretMask 非空时按展示模式：密钥掩码、图片占位、来源占位
         * @return 文本
         */
        String textValue(String secretMask) {
            String text = value;
            if (StringUtils.isNotBlank(wrap)) {
                text = wrap.replace("${v}", StrUtil.nullToEmpty(value));
            }
            if (secretMask != null) {
                if ("32".equals(param.getValueSource())) {
                    return secretMask;
                }
                if (AiParamCategoryEnum.IMAGE.getCode().equals(param.getParamCategory())) {
                    return "<image: " + (image == null ? 0 : image.length) + " bytes>";
                }
                if (StringUtils.isBlank(value) && StringUtils.isNotBlank(param.getValueSource())) {
                    return "${source:" + param.getValueSource() + "}";
                }
            }
            return StrUtil.nullToEmpty(text);
        }

        /**
         * 渲染整段请求体
         *
         * @param parts      段列表
         * @param secretMask 非空时按展示模式渲染：图片只写占位、密钥写掩码
         * @return multipart 文本
         */
        static String render(List<Part> parts, String secretMask) {
            StringBuilder sb = new StringBuilder();
            for (Part part : parts) {
                sb.append("--").append(BOUNDARY).append("\r\n");
                if (part.isFile()) {
                    sb.append("Content-Disposition: form-data; name=\"").append(part.name())
                        .append("\"; filename=\"image.jpg\"\r\n");
                    sb.append("Content-Type: image/jpeg\r\n\r\n");
                    if (secretMask != null) {
                        sb.append("<image: ").append(part.forms().raw().length).append(" bytes>");
                    } else {
                        sb.append(part.forms().base64());
                    }
                    sb.append("\r\n");
                } else {
                    sb.append("Content-Disposition: form-data; name=\"").append(part.name()).append("\"\r\n\r\n");
                    sb.append(part.textValue(secretMask)).append("\r\n");
                }
            }
            sb.append("--").append(BOUNDARY).append("--\r\n");
            return sb.toString();
        }

        /**
         * 渲染真正要发送的 multipart 字节流
         * <p>
         * 文件段写原始图片字节，文本段写 UTF-8 文本：与 String 版 {@link #render} 的区别就在这里。
         *
         * @param parts 段列表
         * @return 二进制请求体
         */
        static byte[] renderBytes(List<Part> parts) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            for (Part part : parts) {
                writeText(out, "--" + BOUNDARY + "\r\n");
                if (part.isFile()) {
                    writeText(out, "Content-Disposition: form-data; name=\"" + part.name()
                        + "\"; filename=\"image.jpg\"\r\n");
                    writeText(out, "Content-Type: image/jpeg\r\n\r\n");
                    out.write(part.image(), 0, part.image().length);
                    writeText(out, "\r\n");
                } else {
                    writeText(out, "Content-Disposition: form-data; name=\"" + part.name() + "\"\r\n\r\n");
                    writeText(out, part.textValue(null) + "\r\n");
                }
            }
            writeText(out, "--" + BOUNDARY + "--\r\n");
            return out.toByteArray();
        }

        /**
         * 按 UTF-8 写一段文本
         *
         * @param out  输出流
         * @param text 文本
         */
        private static void writeText(ByteArrayOutputStream out, String text) {
            byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
            out.write(bytes, 0, bytes.length);
        }
    }

    /**
     * 本地短摘要（静态方法里不能用实例方法）
     *
     * @param text 原文
     * @return 摘要
     */
    private static String abbreviateLocal(String text) {
        return text == null || text.length() <= 120 ? text : text.substring(0, 120) + "…";
    }
}
