package plus.ruoyi.business.algorithmgateway.support;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import plus.ruoyi.common.core.utils.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 请求体拼装与路径写入工具
 * <p>
 * 参数配置的键名支持嵌套路径，如 messages[0].content[0].image_url.url。
 * 把它写入一个 JSON 树时，需要按段创建对象和数组——数组下标跨越太大时要补 null，
 * 否则第 3 个元素先写会让 JSON 变成稀疏对象。
 * <p>
 * 为什么不用第三方库的 JSONPointer：JSONPointer 只能读不能建，而且对 [n] 的补位语义
 * 各家实现不一致；这里的路径规则只有本系统用，自己实现反而可控。
 */
public final class JsonPathSupport {

    /** 键名里的路径段：name 或 [n] */
    private static final Pattern SEGMENT_PATTERN = Pattern.compile("([^.\\[\\]]+)|\\[(\\d+)]");

    private JsonPathSupport() {
    }

    /**
     * 把值写入目标 JSON 树
     * <p>
     * 树统一用 java 集合承载（Map/List；hutool 的 JSONObject/JSONArray 本身就是它们的实现，兼容作值）。
     * 不用 hutool 容器做树的原因：其 {@code add} 会把 null/JSONNull 过滤掉
     * （值先经 {@code JSONUtil.wrap}，null 直接丢弃），数组下标补位的 {@code add(null)}
     * 永远无法让数组变长，写入 {@code a[0]} 这类路径会陷入死循环；
     * java 集合补位天然成立，序列化由调用方用 {@code toJsonStr(tree, ignoreNullValue=false)}
     * 完成（null 按位保留，已实验验证）。
     * <p>
     * 路径为空时直接覆盖根节点（调用方保证 root 是可变的 Map / List）。
     *
     * @param root      目标树（Map 或 List，值里可嵌 hutool 容器）
     * @param path      路径，如 a.b[0].c
     * @param value     待写入的值（已是正确的 JSON 类型）
     * @param valueType 值类型（1字符 2数字 3布尔 4对象 5数组），决定要不要包成 JSON 字符串
     */
    public static void write(Object root, String path, Object value, String valueType) {
        if (root == null || StringUtils.isBlank(path)) {
            return;
        }
        List<Object> segments = parse(path);
        if (segments.isEmpty()) {
            return;
        }
        Object current = root;
        for (int i = 0; i < segments.size(); i++) {
            Object seg = segments.get(i);
            boolean last = (i == segments.size() - 1);
            if (seg instanceof Integer) {
                @SuppressWarnings("unchecked")
                List<Object> arr = (List<Object>) current;
                int index = (Integer) seg;
                // 数组下标可能跳跃（先配 [2] 再配 [0]），中间补 null 保持长度语义；java List 的 add(null) 天然成立
                while (arr.size() <= index) {
                    arr.add(null);
                }
                if (last) {
                    arr.set(index, wrap(value, valueType));
                    return;
                }
                Object next = arr.get(index);
                if (!(next instanceof Map) && !(next instanceof List)) {
                    next = segments.get(i + 1) instanceof Integer ? new ArrayList<>() : new LinkedHashMap<String, Object>();
                    arr.set(index, next);
                }
                current = next;
            } else {
                @SuppressWarnings("unchecked")
                Map<String, Object> obj = (Map<String, Object>) current;
                String key = (String) seg;
                if (last) {
                    obj.put(key, wrap(value, valueType));
                    return;
                }
                Object next = obj.get(key);
                if (!(next instanceof Map) && !(next instanceof List)) {
                    next = segments.get(i + 1) instanceof Integer ? new ArrayList<>() : new LinkedHashMap<String, Object>();
                    obj.put(key, next);
                }
                current = next;
            }
        }
    }

    /**
     * 按值类型包装写入值
     * <p>
     * 关键在于「数字/布尔按原文写，其它按字符串写」：如果一律当字符串，
     * 算法侧收到 "30" 而不是 30，多数平台会直接报参数类型错误。
     *
     * @param value     原始值（字符串）
     * @param valueType 值类型
     * @return 可直接放进 JSON 树的值
     */
    public static Object wrap(Object value, String valueType) {
        if (value == null) {
            return null;
        }
        if (value instanceof Map || value instanceof List) {
            // 容器原样放入：java Map/List 与 hutool JSONObject/JSONArray（前两者的实现）都接受
            return value;
        }
        String text = value.toString();
        if (StringUtils.isBlank(valueType)) {
            return text;
        }
        switch (valueType) {
            case "2" -> {
                // 数字：能转就转成真正的数值类型（BigDecimal），序列化才不会带引号——
                // 接口侧的整型参数（如 max_tokens）收到 "4096" 会按类型错误拒绝；
                // 转不了保留原文，避免「空串转 0」这类静默差错
                try {
                    return Long.valueOf(text.trim());
                } catch (NumberFormatException e) {
                    return text;
                }
            }
            case "3" -> {
                return Boolean.parseBoolean(text.trim()) || "1".equals(text.trim());
            }
            case "4", "5" -> {
                // 对象/数组：原样按 JSON 解析；解析失败按字符串写，让算法侧自己报错，
                // 这里不替用户决定「格式错了要不要拦」
                try {
                    return JSONUtil.parse(text);
                } catch (Exception e) {
                    return text;
                }
            }
            default -> {
                return text;
            }
        }
    }

    /**
     * 把路径拆成段（字符串键 或 整数下标）
     *
     * @param path 路径
     * @return 段列表
     */
    public static List<Object> parse(String path) {
        List<Object> segments = new ArrayList<>();
        if (StringUtils.isBlank(path)) {
            return segments;
        }
        Matcher m = SEGMENT_PATTERN.matcher(path);
        while (m.find()) {
            if (m.group(1) != null) {
                segments.add(m.group(1));
            } else if (m.group(2) != null) {
                segments.add(Integer.valueOf(m.group(2)));
            }
        }
        return segments;
    }

    /**
     * 判断一段文本是否是 JSON 结构（对象或数组）
     *
     * @param text 文本
     * @return true 是 JSON
     */
    public static boolean looksLikeJson(String text) {
        if (StringUtils.isBlank(text)) {
            return false;
        }
        String t = text.trim();
        return (t.startsWith("{") && t.endsWith("}")) || (t.startsWith("[") && t.endsWith("]"));
    }

    /**
     * 从一段可能夹着自然语言的文本里抠出第一个 JSON 结构
     * <p>
     * 大模型类算法常见返回是「识别结果为：{...}」。这里按括号配对找最外层结构，
     * 而不是正则，因为嵌套对象用正则会截断。
     *
     * @param text 原始文本
     * @return 抠出的 JSON 文本；找不到返回 null
     */
    public static String extractJson(String text) {
        if (StringUtils.isBlank(text)) {
            return null;
        }
        if (looksLikeJson(text) && isValidJson(text)) {
            return text.trim();
        }
        int start = -1;
        char openChar = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '{' || c == '[') {
                start = i;
                openChar = c;
                break;
            }
        }
        if (start < 0) {
            return null;
        }
        char closeChar = openChar == '{' ? '}' : ']';
        int depth = 0;
        boolean inString = false;
        boolean escape = false;
        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);
            if (escape) {
                escape = false;
                continue;
            }
            if (c == '\\') {
                escape = true;
                continue;
            }
            if (c == '"') {
                inString = !inString;
                continue;
            }
            if (inString) {
                continue;
            }
            if (c == openChar) {
                depth++;
            } else if (c == closeChar) {
                depth--;
                if (depth == 0) {
                    String candidate = text.substring(start, i + 1);
                    return isValidJson(candidate) ? candidate : null;
                }
            }
        }
        return null;
    }

    /**
     * 是否是合法 JSON
     *
     * @param text 文本
     * @return true 合法
     */
    public static boolean isValidJson(String text) {
        if (StringUtils.isBlank(text)) {
            return false;
        }
        try {
            JSONUtil.parse(text.trim());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 按路径从 JSON 树里读值
     * <p>
     * 与 {@link #write} 共用同一套路径规则，保证「写的路径」和「读的路径」不会两套语法。
     *
     * @param root 根节点
     * @param path 路径
     * @return 读到的值，取不到返回 null
     */
    public static Object read(Object root, String path) {
        if (root == null || StringUtils.isBlank(path)) {
            return null;
        }
        Object current = root;
        for (Object seg : parse(path)) {
            if (current == null) {
                return null;
            }
            if (seg instanceof Integer) {
                if (!(current instanceof JSONArray arr)) {
                    return null;
                }
                int index = (Integer) seg;
                if (index < 0 || index >= arr.size()) {
                    return null;
                }
                current = arr.get(index);
            } else {
                if (!(current instanceof JSONObject obj)) {
                    return null;
                }
                current = obj.get((String) seg);
            }
        }
        return current;
    }

    /**
     * 按路径读取全部命中（集合/对象自动适配 + 通配键）
     * <p>
     * 与前端 resolveJsonPathAll 同口径：
     * `.键名` 命中数组时自动展开到每个元素继续取（老配置按对象返回也能取到）；
     * `[N]` 命中数组仍按下标取（越界丢弃），落在对象/标量上时跳过下标继续；
     * `*` 通配键遍历对象的所有键（命中数组则遍历每个元素），键名运行时自适应。
     * 每个命中都带完整路径与键名，「取值内容=对象键名」的规则直接取 key 当值。
     *
     * @param root 根节点
     * @param path 路径
     * @return 命中列表（按遍历顺序），无命中返回空列表
     */
    public static List<PathHit> resolveAll(Object root, String path) {
        List<PathHit> current = new ArrayList<>();
        if (root == null || StringUtils.isBlank(path)) {
            return current;
        }
        current.add(new PathHit("", "", root));
        for (Object seg : parse(path)) {
            List<PathHit> next = new ArrayList<>();
            if (seg instanceof Integer index) {
                for (PathHit hit : current) {
                    Object node = hit.value();
                    if (node == null) {
                        continue;
                    }
                    if (node instanceof JSONArray arr) {
                        if (index >= 0 && index < arr.size()) {
                            Object item = arr.get(index);
                            next.add(new PathHit(hit.path() + "[" + index + "]", String.valueOf(index), item));
                        }
                    } else {
                        // [N] 落在非数组（对象/标量）上：视为「老配置写死了下标、这次返回的是对象」，跳过下标继续
                        next.add(hit);
                    }
                }
            } else if ("*".equals(seg)) {
                for (PathHit hit : current) {
                    expandEntries(hit, hit.value(), next);
                }
            } else {
                String key = (String) seg;
                for (PathHit hit : current) {
                    Object node = hit.value();
                    if (node instanceof JSONArray arr) {
                        // `.键名` 命中数组：对每个元素继续取，元素不是含该键的对象则跳过
                        for (int i = 0; i < arr.size(); i++) {
                            Object item = arr.get(i);
                            if (item instanceof JSONObject obj && obj.containsKey(key)) {
                                next.add(new PathHit(hit.path() + "[" + i + "]." + key, key, obj.get(key)));
                            }
                        }
                    } else if (node instanceof JSONObject obj) {
                        if (obj.containsKey(key)) {
                            String childPath = hit.path().isEmpty() ? key : hit.path() + "." + key;
                            next.add(new PathHit(childPath, key, obj.get(key)));
                        }
                    }
                }
            }
            current = next;
        }
        return current;
    }

    /**
     * 通配键展开：数组逐元素、对象逐键展开一层
     *
     * @param hit  当前命中
     * @param node 当前节点
     * @param next 下一层命中列表（就地追加）
     */
    private static void expandEntries(PathHit hit, Object node, List<PathHit> next) {
        if (node instanceof JSONArray arr) {
            for (int i = 0; i < arr.size(); i++) {
                next.add(new PathHit(hit.path() + "[" + i + "]", String.valueOf(i), arr.get(i)));
            }
        } else if (node instanceof JSONObject obj) {
            for (String entryKey : obj.keySet()) {
                String entryPath = hit.path().isEmpty() ? entryKey : hit.path() + "." + entryKey;
                next.add(new PathHit(entryPath, entryKey, obj.get(entryKey)));
            }
        }
    }

    /**
     * 一次路径命中：完整路径 + 命中处的键名 + 值
     *
     * @param path  完整路径（数组下标用 [N]、对象键用 .key 连接）
     * @param key   命中处的键名（数组元素是下标文本，通配键展开时是实际键名）
     * @param value 命中值（可能为 null）
     */
    public record PathHit(String path, String key, Object value) {
    }

    /**
     * 把值拼成请求体字符串
     * <p>
     * 数值与布尔按 JSON 原文输出，字符串做转义，避免「引号里套引号」把报文拼坏。
     *
     * @param value 值
     * @return 请求体片段
     */
    public static String toToken(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof JSONObject || value instanceof JSONArray) {
            return value.toString();
        }
        if (value instanceof Boolean || value instanceof Number) {
            return value.toString();
        }
        return JSONUtil.quote(value.toString());
    }

    /**
     * 把 Map 按插入顺序拼成 form-urlencoded
     *
     * @param params 键值对
     * @return form 串
     */
    public static String toFormBody(Map<String, String> params) {
        if (params == null || params.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : params.entrySet()) {
            if (StrUtil.isNotEmpty(sb)) {
                sb.append('&');
            }
            sb.append(urlEncode(e.getKey())).append('=').append(urlEncode(e.getValue()));
        }
        return sb.toString();
    }

    /**
     * 拼 URL 查询串
     *
     * @param params 键值对
     * @return 查询串，无参数返回空串
     */
    public static String toQuery(Map<String, String> params) {
        return toFormBody(params);
    }

    /**
     * URL 编码（RFC 3986，空格编成 %20 而不是 +）
     *
     * @param text 原文
     * @return 编码结果
     */
    public static String urlEncode(String text) {
        if (text == null) {
            return "";
        }
        return java.net.URLEncoder.encode(text, java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20");
    }
}
