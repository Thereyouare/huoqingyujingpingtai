package plus.ruoyi.business.algorithmgateway.support;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSON;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONConfig;
import cn.hutool.json.JSONNull;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import plus.ruoyi.business.algorithmgateway.domain.AiParam;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiParamBo;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiParamTreeBo;
import plus.ruoyi.business.algorithmgateway.domain.vo.SampleTreeNodeVo;
import plus.ruoyi.business.algorithmgateway.enums.AiParamCategoryEnum;
import plus.ruoyi.business.algorithmgateway.enums.AiParamNodeTypeEnum;
import plus.ruoyi.business.algorithmgateway.enums.AiParamTypeEnum;
import plus.ruoyi.business.algorithmgateway.enums.AiParamSourceEnum;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.IdGeneratorUtil;
import plus.ruoyi.common.core.utils.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 参数树纯逻辑支撑：派生列计算、结构校验、样例解析
 * <p>
 * 这里刻意不依赖 Spring 容器与数据库：保存树时先把整棵树在内存里算明白、校验干净，
 * 再交给 DAO 落库；单元测试可以直接构造 BO 调这些静态方法。
 * 规则全部来自需求第 20 条，报错文案与规格保持一致。
 */
public final class AiParamTreeSupport {

    /** 顶层层级 */
    public static final int ROOT_LEVEL = 1;

    /** 图片分类编码 */
    private static final String CATEGORY_IMAGE = "2";

    /** 分类：设备参数 */
    private static final String CATEGORY_DEVICE = "1";

    /** 取值方式：图片 */
    private static final String SOURCE_IMAGE = "21";

    /** 取值方式：固定值 */
    private static final String SOURCE_FIXED = "31";

    /** 分类：固定参数 */
    private static final String CATEGORY_FIXED = "3";

    /** 分类：自定义参数 */
    private static final String CATEGORY_CUSTOM = "4";

    /** 取值方式：密钥 */
    private static final String SOURCE_SECRET = "32";

    /** 取值方式：加密值（值为配置里的固定值，运行时按密钥加密） */
    private static final String SOURCE_ENCRYPTED = "55";

    private AiParamTreeSupport() {
    }

    /**
     * 参数树计算结果
     *
     * @param nodes 重新分配好 id、parent_id、node_level、param_key 的节点（按提交顺序）
     * @param byId  新 id 到节点的索引
     */
    public record Prepared(List<AiParam> nodes, Map<Long, AiParam> byId) {
    }

    /**
     * 计算并校验一棵参数树
     * <p>
     * 步骤：解析临时 id → 重建父子关系 → 判环 → 同层重名 → 逐节点业务规则 → 分配雪花 id →
     * 派生 param_key/node_level/sort_no。任何一步不通过都抛业务异常，调用方不会写库。
     *
     * @param treeBo 前端提交的树
     * @return 可落库的节点列表
     */
    public static Prepared prepare(AiParamTreeBo treeBo) {
        return prepare(treeBo, Set.of(), Set.of());
    }

    /**
     * 参数树准备（带同配置其它位置的已知节点）
     * <p>
     * 整表替换只换一个 param_type，但 depends_on 与基础参数变量名是按「整条配置」解析的：
     * body 里的参数可以依赖 header 里的节点。因此校验必须把其它位置现存节点的
     * param_key / var_name 作为外部可见集合传进来，否则会误报「引用不存在」。
     *
     * @param treeBo            整树提交对象
     * @param externalKeys      其它位置现存节点的 param_key
     * @param externalVarNames  其它位置现存基础参数的变量名
     * @return 可落库的节点列表
     */
    public static Prepared prepare(AiParamTreeBo treeBo, Set<String> externalKeys, Set<String> externalVarNames) {
        if (treeBo == null || treeBo.getConfigId() == null) {
            throw ServiceException.of("所属算法配置不能为空");
        }
        String paramType = normalizedParamType(treeBo.getParamType());
        List<AiParamBo> submitted = treeBo.getNodes() == null
            ? new ArrayList<>() : new ArrayList<>(treeBo.getNodes());

        int size = submitted.size();
        Map<Long, Integer> submittedIndex = new HashMap<>();
        for (int i = 0; i < size; i++) {
            Long id = submitted.get(i).getId();
            if (id == null) {
                continue;
            }
            if (submittedIndex.put(id, i) != null) {
                throw ServiceException.of("提交的节点 id 重复：" + id);
            }
        }

        // 父子关系：parentId 只能指向本次提交内的节点（整表替换语义下，旧树的父节点不算数）
        int[] parent = new int[size];
        for (int i = 0; i < size; i++) {
            AiParamBo node = submitted.get(i);
            Long parentId = node.getParentId();
            if (parentId == null || parentId == 0L) {
                parent[i] = -1;
                continue;
            }
            Integer idx = submittedIndex.get(parentId);
            if (idx == null) {
                throw ServiceException.of("参数『" + node.getKeySegment() + "』的上级参数不存在");
            }
            if (idx == i) {
                throw ServiceException.of("参数『" + node.getKeySegment() + "』不能引用自己作为上级");
            }
            parent[i] = idx;
        }

        int[] depth = new int[size];
        for (int i = 0; i < size; i++) {
            fillDepth(i, parent, depth, new HashSet<>());
        }

        // 同层重名：同一父节点下 key_segment 不能重复（数组下标也一样）
        Map<String, Integer> sibling = new HashMap<>();
        for (int i = 0; i < size; i++) {
            AiParamBo node = submitted.get(i);
            String keySegment = StrUtil.trim(node.getKeySegment());
            if (StringUtils.isBlank(keySegment)) {
                throw ServiceException.of("参数段名不能为空");
            }
            if (keySegment.contains(".") || keySegment.contains("[") || keySegment.contains("]")) {
                throw ServiceException.of("参数『" + keySegment + "』的键名不能包含 . 或 [ ]");
            }
            String slotKey = parent[i] + "#" + keySegment;
            if (sibling.put(slotKey, i) != null) {
                throw ServiceException.of("同一层级下已存在同名节点『" + keySegment + "』");
            }
        }

        // 逐节点规则校验，并归一化取值方式/图片分类
        boolean hasImage = false;
        for (int i = 0; i < size; i++) {
            AiParamBo node = submitted.get(i);
            String type = normalizedNodeType(node.getNodeType());
            if (!AiParamNodeTypeEnum.isValid(type)) {
                throw ServiceException.of("参数『" + node.getKeySegment() + "』的节点类型不合法");
            }
            validateNodeRules(node, type, paramType);
            if (isImageNode(node)) {
                if (hasImage) {
                    throw ServiceException.of("只能有一个参数承载图片");
                }
                hasImage = true;
            }
        }

        // 数组元素类型校验（v3 接线口径）：数组必须定元素类型，子节点 node_type 必须与之一致；执行端按它拼数组
        for (int i = 0; i < size; i++) {
            AiParamBo node = submitted.get(i);
            if (!AiParamNodeTypeEnum.ARRAY.getCode().equals(normalizedNodeType(node.getNodeType()))) {
                continue;
            }
            String elementType = StrUtil.trim(node.getElementType());
            if (StringUtils.isBlank(elementType) || !AiParamNodeTypeEnum.isValid(elementType)) {
                throw ServiceException.of("数组节点『" + node.getKeySegment() + "』必须选择元素类型");
            }
            node.setElementType(elementType);
        }
        for (int i = 0; i < size; i++) {
            AiParamBo node = submitted.get(i);
            int parentIdx = parent[i];
            if (parentIdx < 0) {
                continue;
            }
            AiParamBo parentNode = submitted.get(parentIdx);
            if (!AiParamNodeTypeEnum.ARRAY.getCode().equals(normalizedNodeType(parentNode.getNodeType()))) {
                continue;
            }
            String elementType = StrUtil.trim(parentNode.getElementType());
            if (StringUtils.isNotBlank(elementType)
                && !normalizedNodeType(node.getNodeType()).equals(elementType)) {
                throw ServiceException.of("数组节点『" + parentNode.getKeySegment() + "』的元素类型是"
                    + AiParamNodeTypeEnum.labelOf(elementType) + "，『" + node.getKeySegment() + "』却是"
                    + AiParamNodeTypeEnum.labelOf(normalizedNodeType(node.getNodeType())));
            }
        }

        // 基础参数的变量名是表达式引用锚点，重复会让 ${var} 指到哪一条变成运气
        Map<String, Integer> baseVars = new HashMap<>();
        for (String varName : externalVarNames) {
            baseVars.put(varName, -1);
        }
        for (int i = 0; i < size; i++) {
            AiParamBo node = submitted.get(i);
            if (!"1".equals(node.getIsBase())) {
                continue;
            }
            String varName = StrUtil.trim(node.getVarName());
            if (StringUtils.isBlank(varName)) {
                continue;
            }
            if (baseVars.put(varName, i) != null) {
                throw ServiceException.of("基础参数变量名『" + varName + "』重复");
            }
        }

        // 分配雪花 id，并建立临时 id → 新 id 的映射；父指针一起重写
        long[] newIds = new long[size];
        Map<Long, Long> idMapping = new HashMap<>();
        for (int i = 0; i < size; i++) {
            newIds[i] = IdGeneratorUtil.nextId();
            Long submittedId = submitted.get(i).getId();
            if (submittedId != null) {
                idMapping.put(submittedId, newIds[i]);
            }
        }

        // 派生列：param_key 是方括号路径；父节点是数组时子段写成 [下标]，对象节点写成 .键名
        // 例如 messages 的子节点 0 → messages[0]，再往下 content → messages[0].content。
        // 这里用带记忆的递归而不是正序拼串：前端可能先提交子节点再提交父节点，
        // 正序拼串会因为父节点 key 尚未计算而得到 "null.xxx"。
        // 该格式与 AiInvokeSupport.accessPath() 完全一致，库里存的就是写 JSON 用的路径。
        String[] paramKeys = new String[size];
        for (int i = 0; i < size; i++) {
            paramKeys[i] = keyPath(i, parent, submitted, paramKeys);
        }

        // 同层 sort_no：按提交次序从 1 开始
        Map<String, Integer> sortCounter = new HashMap<>();
        List<AiParam> entities = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            AiParamBo node = submitted.get(i);
            AiParam entity = toEntity(node);
            entity.setId(newIds[i]);
            entity.setConfigId(treeBo.getConfigId());
            entity.setParamType(paramType);
            entity.setParentId(parent[i] < 0 ? null : newIds[parent[i]]);
            entity.setKeySegment(StrUtil.trim(node.getKeySegment()));
            entity.setNodeLevel(depth[i]);
            entity.setParamKey(paramKeys[i]);
            String type = normalizedNodeType(node.getNodeType());
            entity.setNodeType(type);
            // 同层排序按「同一个父节点」分组，与节点类型无关，避免同父不同类型各自从 1 重新编号
            String sortKey = parent[i] + "#";
            int sortNo = sortCounter.merge(sortKey, 1, Integer::sum);
            entity.setSortNo(sortNo);
            entities.add(entity);
        }

        validateDependencies(entities, externalKeys);

        Map<Long, AiParam> byId = new LinkedHashMap<>();
        for (AiParam entity : entities) {
            byId.put(entity.getId(), entity);
        }
        return new Prepared(entities, byId);
    }

    /**
     * 手工字段拷贝（不依赖 Spring 容器，保证纯逻辑可单测）
     * <p>
     * 这里刻意不调用 MapstructUtils：它需要容器里的转换器实例，
     * 而参数树的派生/校验要在单元测试里独立跑，不能为了一个 getter 把整条链路拖进 Spring。
     *
     * @param node 提交节点
     * @return 实体
     */
    private static AiParam toEntity(AiParamBo node) {
        AiParam entity = new AiParam();
        entity.setParentId(node.getParentId());
        entity.setKeySegment(node.getKeySegment());
        entity.setNodeLevel(node.getNodeLevel());
        entity.setParamKey(node.getParamKey());
        entity.setNodeType(node.getNodeType());
        entity.setElementType(node.getElementType());
        entity.setParamCategory(node.getParamCategory());
        entity.setParamName(node.getParamName());
        entity.setValueSource(node.getValueSource());
        entity.setValueExpr(node.getValueExpr());
        entity.setFixedValue(node.getFixedValue());
        entity.setImageMode(node.getImageMode());
        entity.setValueWrap(node.getValueWrap());
        entity.setIsBase(node.getIsBase());
        entity.setNeedInput(node.getNeedInput());
        entity.setVarName(node.getVarName());
        entity.setDependsOn(node.getDependsOn());
        entity.setRequired(node.getRequired());
        entity.setSecretRef(node.getSecretRef());
        entity.setEncryptFlag(node.getEncryptFlag());
        entity.setSortNo(node.getSortNo());
        return entity;
    }

    /**
     * 递归计算层级，同时用 visiting 集合兜住父子环
     *
     * @param index   节点下标
     * @param parent  父节点下标数组
     * @param depth   层级结果（就地写入）
     * @param visiting 当前递归链
     * @return 层级
     */
    private static int fillDepth(int index, int[] parent, int[] depth, Set<Integer> visiting) {
        if (depth[index] > 0) {
            return depth[index];
        }
        if (!visiting.add(index)) {
            throw ServiceException.of("参数树存在循环依赖");
        }
        int value;
        int parentIndex = parent[index];
        if (parentIndex < 0) {
            value = ROOT_LEVEL;
        } else {
            if (depth[parentIndex] == 0) {
                fillDepth(parentIndex, parent, depth, visiting);
            }
            value = depth[parentIndex] + 1;
        }
        visiting.remove(index);
        depth[index] = value;
        return value;
    }

    /**
     * 递归计算 param_key（带记忆）
     * <p>
     * 父节点的 key 可能尚未计算，必须沿 parent 链向上递归；
     * 循环引用已在 fillDepth 阶段拦截，这里不再重复判环。
     * 父节点是数组（nodeType=5）时，子段写成 {@code [下标]}；否则写成 {@code .键名}。
     *
     * @param index     当前节点下标
     * @param parent    父节点下标数组
     * @param submitted 提交节点
     * @param computed  已计算的 param_key 数组（就地写入）
     * @return 当前节点的 param_key
     */
    private static String keyPath(int index, int[] parent, List<AiParamBo> submitted, String[] computed) {
        if (computed[index] != null) {
            return computed[index];
        }
        String keySegment = StrUtil.trim(submitted.get(index).getKeySegment());
        int parentIndex = parent[index];
        if (parentIndex < 0) {
            computed[index] = keySegment;
            return computed[index];
        }
        String parentKey = keyPath(parentIndex, parent, submitted, computed);
        String parentNodeType = normalizedNodeType(submitted.get(parentIndex).getNodeType());
        // 与 AiInvokeSupport.accessPath() 完全一致：数组下标用方括号，对象字段用点号
        computed[index] = AiParamNodeTypeEnum.ARRAY.getCode().equals(parentNodeType)
            ? parentKey + "[" + keySegment + "]"
            : parentKey + "." + keySegment;
        return computed[index];
    }

    /**
     * 单节点业务规则（第 20 条）
     *
     * @param node      节点
     * @param nodeType  节点类型
     * @param paramType 参数位置
     */
    private static void validateNodeRules(AiParamBo node, String nodeType, String paramType) {
        String name = StrUtil.trim(node.getKeySegment());
        boolean container = AiParamNodeTypeEnum.isContainer(nodeType);
        String source = StrUtil.trim(node.getValueSource());
        String fixedValue = node.getFixedValue();
        String category = StrUtil.trim(node.getParamCategory());

        if (container) {
            // 图片必须是叶子：容器节点没有具体值，挂图片分类等于配了一条永远发不出去的参数
            if (CATEGORY_IMAGE.equals(category)) {
                throw ServiceException.of("图片参数『" + name + "』必须是叶子节点");
            }
            if (StringUtils.isNotBlank(fixedValue)) {
                throw ServiceException.of("对象/数组节点不能直接配固定值");
            }
            if (StringUtils.isNotBlank(source)) {
                throw ServiceException.of("对象/数组节点不能配置取值方式");
            }
            if (StringUtils.isNotBlank(node.getValueExpr())) {
                throw ServiceException.of("对象/数组节点不能配置表达式");
            }
            return;
        }

        // 叶子必须先回答「这个值从哪来」：分类决定可选来源（方案 B），没有分类就没法判组合成立
        if (StringUtils.isBlank(category)) {
            throw ServiceException.of("请先选择参数『" + name + "』的参数分类");
        }

        // 图片分类与取值方式要互相对上，避免出现「分类是图片但取固定值」这种跑不通的配置
        boolean image = CATEGORY_IMAGE.equals(category) || SOURCE_IMAGE.equals(source);
        if (image) {
            if (!CATEGORY_IMAGE.equals(category)) {
                throw ServiceException.of("图片参数『" + name + "』必须选择图片分类");
            }
            if (!AiParamNodeTypeEnum.STRING.getCode().equals(nodeType)) {
                throw ServiceException.of("图片参数『" + name + "』的节点类型必须是字符");
            }
            if (!AiParamTypeEnum.BODY.getCode().equals(paramType)
                && !AiParamTypeEnum.MULTIPART.getCode().equals(paramType)) {
                throw ServiceException.of("图片参数『" + name + "』的请求位置只能是 body 或 multipart");
            }
            if (StringUtils.isBlank(node.getImageMode())) {
                throw ServiceException.of("图片参数『" + name + "』必须选择图片形态");
            }
            if (StringUtils.isNotBlank(fixedValue)) {
                throw ServiceException.of("图片参数『" + name + "』不能填写固定值");
            }
        } else if (!AiParamSourceEnum.isValid(source)) {
            throw ServiceException.of("参数『" + name + "』的取值方式不合法");
        }

        // 分类约束来源（方案 B）：分类与来源必须属于同一条目，旧草稿留下的不匹配组合统一挡掉
        if (!categoryMatchesSource(category, source)) {
            throw ServiceException.of("节点『" + name + "』的分类是" + AiParamCategoryEnum.labelOf(category)
                + "，不能使用来源『" + AiParamSourceEnum.labelOf(source) + "』");
        }

        // 固定值只属于「固定值(31) / 加密值(55)」两个来源；其它来源带固定值视为脏数据
        if (StringUtils.isNotBlank(fixedValue) && StringUtils.isNotBlank(source)
            && !SOURCE_FIXED.equals(source) && !SOURCE_ENCRYPTED.equals(source)) {
            throw ServiceException.of("参数『" + name + "』的固定值与取值方式冲突");
        }

        // 固定参数必须填固定值；来源 55（加密值）的值就是配置里的固定值，同样必填（与前端保存校验同口径）
        if (SOURCE_FIXED.equals(source) && StringUtils.isBlank(fixedValue)) {
            throw ServiceException.of("固定参数『" + name + "』必须填写固定值");
        }
        if (SOURCE_ENCRYPTED.equals(source) && StringUtils.isBlank(fixedValue)) {
            throw ServiceException.of("取值来源为固定值/加密值的参数『" + name + "』必须填写固定值");
        }
        if (SOURCE_SECRET.equals(source) && StringUtils.isBlank(node.getSecretRef())) {
            throw ServiceException.of("密钥参数『" + name + "』必须选择密钥来源");
        }
        // 54 表达式 / 56 签名中间值随表达式一并下线（列随表保留）；旧数据若仍带这两个来源，按契约要求表达式
        if (("54".equals(source) || "56".equals(source)) && StringUtils.isBlank(node.getValueExpr())) {
            throw ServiceException.of("参数『" + name + "』必须填写表达式");
        }

        // 基础参数必须有变量名，且本次提交内不能重名（跨位置的唯一性在 Service 落库前再查）
        if ("1".equals(node.getIsBase()) && StringUtils.isBlank(node.getVarName())) {
            throw ServiceException.of("基础参数『" + name + "』必须填写变量名");
        }
        // 必须传值的叶子，得有一个能取到值的出处，否则现场永远发空
        if ("1".equals(node.getRequired()) && StringUtils.isBlank(fixedValue)
            && StringUtils.isBlank(node.getValueExpr()) && StringUtils.isBlank(source)) {
            throw ServiceException.of("必填参数『" + name + "』必须填写固定值或配置取值方式");
        }
    }

    /**
     * 分类约束来源（方案 B，见 1207 需求开发第 20 条）：
     * 设备=41~46 / 图片=21 / 固定=31 / 自定义=32/33/34/51/52/53/55
     *
     * @param category 参数分类
     * @param source   取值来源（空来源放行，由分类必填规则兜底）
     * @return true 组合成立
     */
    private static boolean categoryMatchesSource(String category, String source) {
        if (StrUtil.isBlank(source)) {
            return true;
        }
        return switch (category) {
            case CATEGORY_DEVICE -> Set.of("41", "42", "43", "44", "45", "46").contains(source);
            case CATEGORY_IMAGE -> SOURCE_IMAGE.equals(source);
            case CATEGORY_FIXED -> SOURCE_FIXED.equals(source);
            case CATEGORY_CUSTOM -> Set.of("32", "33", "34", "51", "52", "53", "55").contains(source);
            default -> false;
        };
    }

    /**
     * 依赖校验：节点保存的是 param_key，必须指向本次提交里的节点；再判一次依赖环
     *
     * @param entities     已算好 param_key 的节点
     * @param externalKeys 其它位置现存节点的 param_key（可空）
     */
    private static void validateDependencies(List<AiParam> entities, Set<String> externalKeys) {
        Map<String, AiParam> byKey = new LinkedHashMap<>();
        for (AiParam entity : entities) {
            byKey.put(entity.getParamKey(), entity);
        }
        Map<String, Set<String>> edges = new LinkedHashMap<>();
        for (AiParam entity : entities) {
            if (StringUtils.isBlank(entity.getDependsOn())) {
                continue;
            }
            Set<String> deps = new LinkedHashSet<>();
            for (String token : StrUtil.split(entity.getDependsOn(), ',')) {
                String dep = StrUtil.trim(token);
                if (StringUtils.isBlank(dep)) {
                    continue;
                }
                if (dep.equals(entity.getParamKey())) {
                    throw ServiceException.of("参数『" + entity.getKeySegment() + "』不能依赖自己");
                }
                if (!byKey.containsKey(dep) && !externalKeys.contains(dep)) {
                    throw ServiceException.of("参数『" + entity.getKeySegment()
                        + "』引用了不存在的参数『" + dep + "』");
                }
                deps.add(dep);
            }
            edges.put(entity.getParamKey(), deps);
        }
        Set<String> visiting = new LinkedHashSet<>();
        Set<String> visited = new LinkedHashSet<>();
        for (String key : edges.keySet()) {
            detectCycle(key, edges, visiting, visited);
        }
    }

    /**
     * 依赖图判环
     *
     * @param key      当前节点
     * @param edges    依赖边
     * @param visiting 递归链
     * @param visited  已完成
     */
    private static void detectCycle(String key, Map<String, Set<String>> edges,
                                    Set<String> visiting, Set<String> visited) {
        if (visited.contains(key)) {
            return;
        }
        if (!visiting.add(key)) {
            throw ServiceException.of("参数树存在循环依赖");
        }
        for (String dep : edges.getOrDefault(key, Set.of())) {
            detectCycle(dep, edges, visiting, visited);
        }
        visiting.remove(key);
        visited.add(key);
    }

    /**
     * 解析出参样例为节点列表（对象 4、数组 5、布尔 3、数字 2、字符串与 null 1）
     * <p>
     * 只根据 JSON 结构判定，不发真实请求；数组元素路径用方括号（data.items[0].score）。
     *
     * @param sampleJson 样例 JSON
     * @return 平铺节点列表（先父后子）
     */
    public static List<SampleTreeNodeVo> parseSample(String sampleJson) {
        if (StringUtils.isBlank(sampleJson)) {
            throw ServiceException.of("出参样例不能为空");
        }
        JSON parsed;
        try {
            // 关闭忽略 null 值，保证样例里显式写出的 null 字段也能作为节点输出（类型 1）
            parsed = JSONUtil.parse(sampleJson, JSONConfig.create().setIgnoreNullValue(false));
        } catch (Exception e) {
            throw ServiceException.of("出参样例不是合法的 JSON");
        }
        List<SampleTreeNodeVo> nodes = new ArrayList<>();
        if (parsed instanceof JSONObject object) {
            walkObject(object, "", 1, nodes);
        } else if (parsed instanceof JSONArray array) {
            walkArray(array, "", 1, nodes);
        } else {
            throw ServiceException.of("出参样例必须是 JSON 对象或数组");
        }
        return nodes;
    }

    /**
     * 遍历对象节点
     *
     * @param object     对象
     * @param parentPath 父路径（顶层为空串）
     * @param depth      层级（顶层 1）
     * @param nodes      结果（就地追加）
     */
    private static void walkObject(JSONObject object, String parentPath, int depth,
                                   List<SampleTreeNodeVo> nodes) {
        for (Map.Entry<String, Object> entry : object.entrySet()) {
            String key = entry.getKey();
            String path = parentPath.isEmpty() ? key : parentPath + "." + key;
            SampleTreeNodeVo node = new SampleTreeNodeVo();
            node.setKeySegment(key);
            node.setParentPath(parentPath);
            node.setPath(path);
            node.setDepth(depth);
            node.setNodeType(nodeTypeOf(entry.getValue()));
            nodes.add(node);
            walkChildren(entry.getValue(), path, depth + 1, nodes);
        }
    }

    /**
     * 遍历数组节点：路径用括号下标（data[0]），与 param_key/JSONPath 一致
     *
     * @param array      数组
     * @param parentPath 父路径（顶层为空串）
     * @param depth      层级
     * @param nodes      结果（就地追加）
     */
    private static void walkArray(JSONArray array, String parentPath, int depth,
                                  List<SampleTreeNodeVo> nodes) {
        for (int i = 0; i < array.size(); i++) {
            String key = String.valueOf(i);
            String path = parentPath.isEmpty() ? key : parentPath + "[" + key + "]";
            SampleTreeNodeVo node = new SampleTreeNodeVo();
            node.setKeySegment(key);
            node.setParentPath(parentPath);
            node.setPath(path);
            node.setDepth(depth);
            node.setNodeType(nodeTypeOf(array.get(i)));
            nodes.add(node);
            walkChildren(array.get(i), path, depth + 1, nodes);
        }
    }

    /**
     * 递归子节点
     *
     * @param value 值
     * @param path  当前路径
     * @param depth 子节点层级
     * @param nodes 结果
     */
    private static void walkChildren(Object value, String path, int depth,
                                     List<SampleTreeNodeVo> nodes) {
        if (value instanceof JSONObject child) {
            walkObject(child, path, depth, nodes);
        } else if (value instanceof JSONArray child) {
            walkArray(child, path, depth, nodes);
        }
    }

    /**
     * JSON 值 → 节点类型：对象 4、数组 5、布尔 3、数字 2、其余（字符串/null）1
     *
     * @param value JSON 值
     * @return 节点类型编码
     */
    public static String nodeTypeOf(Object value) {
        if (value instanceof JSONObject) {
            return AiParamNodeTypeEnum.OBJECT.getCode();
        }
        if (value instanceof JSONArray) {
            return AiParamNodeTypeEnum.ARRAY.getCode();
        }
        if (value instanceof Boolean) {
            return AiParamNodeTypeEnum.BOOLEAN.getCode();
        }
        if (value instanceof Number) {
            return AiParamNodeTypeEnum.NUMBER.getCode();
        }
        if (value instanceof JSONNull || value == null) {
            return AiParamNodeTypeEnum.STRING.getCode();
        }
        return AiParamNodeTypeEnum.STRING.getCode();
    }

    /**
     * 是否图片节点
     *
     * @param node 节点
     * @return 图片节点返回 true
     */
    public static boolean isImageNode(AiParamBo node) {
        return CATEGORY_IMAGE.equals(StrUtil.trim(node.getParamCategory()))
            || SOURCE_IMAGE.equals(StrUtil.trim(node.getValueSource()));
    }

    /**
     * 是否图片节点（实体版，供已落库的节点复用同一判定）
     *
     * @param node 节点实体
     * @return 图片节点返回 true
     */
    public static boolean isImageNode(AiParam node) {
        return node != null && (CATEGORY_IMAGE.equals(StrUtil.trim(node.getParamCategory()))
            || SOURCE_IMAGE.equals(StrUtil.trim(node.getValueSource())));
    }

    /**
     * 节点列表里是否有图片节点
     *
     * @param nodes 节点列表
     * @return 有图片节点返回 true
     */
    public static boolean hasImageNode(List<AiParam> nodes) {
        if (nodes == null) {
            return false;
        }
        return nodes.stream().anyMatch(AiParamTreeSupport::isImageNode);
    }

    /**
     * 节点类型兜底：空值按字符处理
     *
     * @param nodeType 节点类型
     * @return 节点类型编码
     */
    private static String normalizedNodeType(String nodeType) {
        return StringUtils.blankToDefault(StrUtil.trim(nodeType), AiParamNodeTypeEnum.STRING.getCode());
    }

    /**
     * 参数位置兜底与合法性校验
     *
     * @param paramType 参数位置
     * @return 参数位置编码
     */
    public static String normalizedParamType(String paramType) {
        String value = StringUtils.blankToDefault(StrUtil.trim(paramType), AiParamTypeEnum.BODY.getCode());
        if (!AiParamTypeEnum.isValid(value)) {
            throw ServiceException.of("参数位置不合法");
        }
        return value;
    }
}
