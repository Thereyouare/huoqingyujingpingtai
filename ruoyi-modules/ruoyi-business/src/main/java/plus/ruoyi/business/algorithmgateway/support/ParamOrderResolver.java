package plus.ruoyi.business.algorithmgateway.support;

import plus.ruoyi.business.algorithmgateway.domain.AiParam;
import plus.ruoyi.common.core.utils.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 参数树顺序工具
 * <p>
 * v2 参数是树：真正的顺序由 parent_id + sort_no 决定，不再有独立的 step_no 求值序号。
 * 这里只负责把平铺节点整理成「父节点在前、子节点在后」的展开顺序，
 * 供落库前排序、调试回显、执行端快照按树遍历等场景复用。
 * <p>
 * 依赖环的判定放在 {@link AiParamTreeSupport#prepare} 里：那里同时掌握临时 id 与派生 key，
 * 能给出「引用了不存在的参数」这种更准确的文案。
 */
public final class ParamOrderResolver {

    /** 表达式里的变量引用，形如 ${var_name} */
    private static final Pattern VAR_PATTERN = Pattern.compile("\\$\\{([A-Za-z][A-Za-z0-9_]*)}");

    /** 变量名规范：小写字母开头，字母数字下划线 */
    public static final Pattern VAR_NAME_PATTERN = Pattern.compile("^[a-z][a-z0-9_]{1,63}$");

    private ParamOrderResolver() {
    }

    /**
     * 按树展开顺序整理节点
     * <p>
     * 先按 sort_no 稳定排序，再从每个根节点深度优先展开：父节点一定排在子节点前，
     * 同层顺序保持用户提交的 sort_no。parent_id 指向不在本批里的节点时按根节点处理，
     * 这样「只提交子树」的调用也不会丢节点。
     *
     * @param params 平铺节点（就地回填 sortNo，保证同层连续）
     */
    public static void resolve(List<AiParam> params) {
        if (params == null || params.isEmpty()) {
            return;
        }
        List<AiParam> source = new ArrayList<>(params);
        source.sort((a, b) -> {
            int sa = a.getSortNo() == null ? 0 : a.getSortNo();
            int sb = b.getSortNo() == null ? 0 : b.getSortNo();
            if (sa != sb) {
                return Integer.compare(sa, sb);
            }
            return Long.compare(a.getId() == null ? 0L : a.getId(), b.getId() == null ? 0L : b.getId());
        });

        Map<Long, AiParam> byId = new LinkedHashMap<>();
        for (AiParam param : source) {
            if (param.getId() != null) {
                byId.put(param.getId(), param);
            }
        }
        Map<Long, List<AiParam>> children = new LinkedHashMap<>();
        List<AiParam> roots = new ArrayList<>();
        for (AiParam param : source) {
            Long parentId = param.getParentId();
            if (parentId == null || !byId.containsKey(parentId)) {
                roots.add(param);
            } else {
                children.computeIfAbsent(parentId, k -> new ArrayList<>()).add(param);
            }
        }

        List<AiParam> ordered = new ArrayList<>(source.size());
        for (AiParam root : roots) {
            append(root, children, ordered);
        }
        // 理论上不会有孤儿（父不在本批就按根处理），这里仍兜底防遗漏
        for (AiParam param : source) {
            if (!ordered.contains(param)) {
                ordered.add(param);
            }
        }

        // 同层 sort_no 按展开后的自然顺序重排，避免前端提交的序号有空洞
        Map<Long, Integer> sortCounter = new LinkedHashMap<>();
        for (AiParam param : ordered) {
            Long parentId = param.getParentId() == null ? -1L : param.getParentId();
            int sortNo = sortCounter.merge(parentId, 1, Integer::sum);
            param.setSortNo(sortNo);
        }
    }

    /**
     * 深度优先追加节点
     *
     * @param node     当前节点
     * @param children 父 → 子列表
     * @param ordered  结果
     */
    private static void append(AiParam node, Map<Long, List<AiParam>> children, List<AiParam> ordered) {
        ordered.add(node);
        for (AiParam child : children.getOrDefault(node.getId(), List.of())) {
            append(child, children, ordered);
        }
    }

    /**
     * 取参数的展示名（优先中文名，其次变量名，最后键名）
     *
     * @param param 参数
     * @return 展示名
     */
    public static String displayName(AiParam param) {
        if (param == null) {
            return "未知参数";
        }
        if (StringUtils.isNotBlank(param.getParamName())) {
            return param.getParamName();
        }
        if (StringUtils.isNotBlank(param.getVarName())) {
            return param.getVarName();
        }
        return StringUtils.isNotBlank(param.getParamKey()) ? param.getParamKey() : "未知参数";
    }

    /**
     * 解析逗号分隔的 id 串
     *
     * @param text 形如 "1,2,3"
     * @return id 列表，解析失败的段直接跳过
     */
    public static List<Long> splitIds(String text) {
        List<Long> list = new ArrayList<>();
        if (StringUtils.isBlank(text)) {
            return list;
        }
        for (String part : text.split(",")) {
            String item = part.trim();
            if (item.isEmpty()) {
                continue;
            }
            try {
                list.add(Long.valueOf(item));
            } catch (NumberFormatException ignored) {
                // 脏数据不阻断整批：忽略这一段
            }
        }
        return list;
    }

    /**
     * 从表达式里抽取所有变量引用
     *
     * @param expr 表达式
     * @return 变量名列表（按出现顺序，可能重复）
     */
    public static List<String> extractVarNames(String expr) {
        List<String> names = new ArrayList<>();
        if (StringUtils.isBlank(expr)) {
            return names;
        }
        Matcher m = VAR_PATTERN.matcher(expr);
        while (m.find()) {
            names.add(m.group(1));
        }
        return names;
    }

    /**
     * 按变量表替换表达式里的 ${var} 占位
     * <p>
     * 找不到的变量替换为空串而不是报错：调试时用户可能故意留一个未填的值看结果，
     * 报错会打断这次的调试流程；真正必须齐的校验放在保存时做。
     *
     * @param template  含 ${var} 的文本
     * @param variables 变量表
     * @return 替换后的文本
     */
    public static String fillVariables(String template, Map<String, String> variables) {
        if (StringUtils.isBlank(template)) {
            return template;
        }
        Matcher m = VAR_PATTERN.matcher(template);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String value = variables.get(m.group(1));
            m.appendReplacement(sb, Matcher.quoteReplacement(value == null ? "" : value));
        }
        m.appendTail(sb);
        return sb.toString();
    }
}
