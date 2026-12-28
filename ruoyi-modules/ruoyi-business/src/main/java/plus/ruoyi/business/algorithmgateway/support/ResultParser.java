package plus.ruoyi.business.algorithmgateway.support;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import plus.ruoyi.business.algorithmgateway.domain.AiOutput;
import plus.ruoyi.business.algorithmgateway.enums.AiOutputSlotEnum;
import plus.ruoyi.business.algorithmgateway.enums.AiOutputValueTypeEnum;
import plus.ruoyi.common.core.utils.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 算法返回结果解析工具
 * <p>
 * 输入是原始响应报文 + 一组「读取规则」，输出是四个槽位（告警类型 / 置信度 / 是否命中 / 检测框）
 * 以及任意多个附加字段。所有取值都按配置走路径，不猜字段名——
 * 老实现按 confidence / score / prob 逐个试，算法换个字段名就静默失效，那是本次要消除的问题。
 * <p>
 * 置信度统一归一化到 0~1：算法可能返回 0.95、95、"95%" 三种写法，
 * 不统一压量纲就没法和告警阈值比较。
 */
public final class ResultParser {

    /** 置信度归一化：上限，超过判定为非法 */
    private static final BigDecimal PERCENT_MAX = BigDecimal.valueOf(100);

    /** 置信度归一化：判定为百分比的分界（大于 1 一律当百分数） */
    private static final BigDecimal ONE = BigDecimal.ONE;

    /** 置信度保留位数 */
    private static final int CONFIDENCE_SCALE = 4;

    /** 布尔真值表（小写比对） */
    private static final List<String> TRUE_WORDS = List.of("1", "true", "yes", "y", "on", "是", "有");

    /** 布尔假值表（小写比对） */
    private static final List<String> FALSE_WORDS = List.of("0", "false", "no", "n", "off", "否", "无");

    private ResultParser() {
    }

    /**
     * 解析结果
     *
     * @param rawBody 原始响应报文
     * @param outputs 输出读取规则
     * @return 解析结果（非空，槽位取不到时对应字段为 null）
     */
    public static Result parse(String rawBody, List<AiOutput> outputs) {
        Result result = new Result();
        if (StringUtils.isBlank(rawBody)) {
            result.setMessage("响应报文为空");
            return result;
        }
        if (outputs == null || outputs.isEmpty()) {
            result.setMessage("该算法未配置输出字段，无法解析返回结果");
            return result;
        }

        Object root = buildRoot(rawBody);
        if (root == null) {
            result.setMessage("响应报文不是合法 JSON，且未能从文本中提取到 JSON");
            return result;
        }

        for (AiOutput rule : outputs) {
            RuleRead read = readRule(root, rule);
            if (AiOutputSlotEnum.EXTRA.getCode().equals(rule.getSlot())) {
                if (StringUtils.isNotBlank(read.aggregated())) {
                    result.getExtras().put(fieldNameOf(rule), read.aggregated());
                }
                // 附加字段也参与逐条输出的行对齐（检测框多目标场景里常伴有附加字段）
                recordRows(result, rule, read);
                continue;
            }
            recordSlot(result, rule, read);
        }

        // 「有没有结果」的判定优先级：显式配了「是否命中」就以它为准；
        // 没配就看有没有取到告警类型。两步都不成立才算无结果，算法名兜底放在下游做。
        if (result.getHasAlarm() == null) {
            result.setHasAlarm(StringUtils.isNotBlank(result.getAlarmType()));
        }
        return result;
    }

    /**
     * 把报文解析成可查询的根节点
     * <p>
     * 先按纯 JSON 解析，失败再尝试从自然语言里抠 JSON——大模型类算法的返回常常是
     * 「识别结果为：{...}」，两种都要认，否则这类算法永远解析不出结果。
     *
     * @param rawBody 原始报文
     * @return 根节点，解析失败返回 null
     */
    private static Object buildRoot(String rawBody) {
        String text = rawBody.trim();
        if (JsonPathSupport.isValidJson(text)) {
            return JSONUtil.parse(text);
        }
        String extracted = JsonPathSupport.extractJson(text);
        if (extracted != null) {
            return JSONUtil.parse(extracted);
        }
        return null;
    }

    /**
     * 按一条规则读取全部命中值
     * <p>
     * 路径解析走「集合/对象自动适配 + 通配键」口径（resolveAll），候选路径按顺序试、
     * 取第一个有命中的；取值内容（字段值 / 对象键名）逐个命中处理，值映射与归一化
     * 先逐个值做、再聚合。正则与「从文本里抠 JSON」的兜底顺序与旧口径一致。
     *
     * @param root 根节点
     * @param rule 读取规则
     * @return 读取结果
     */
    private static RuleRead readRule(Object root, AiOutput rule) {
        // 文本提取方式：正则优先于路径，因为正则是对整段原文做的，不是对某个字段做的
        if ("3".equals(rule.getTextExtract()) && StringUtils.isNotBlank(rule.getRegexExpr())) {
            String candidate = applyRegex(root.toString(), rule.getRegexExpr());
            if (StringUtils.isNotBlank(candidate)) {
                return singleRead(candidate, "regex:" + rule.getRegexExpr(), rule);
            }
        }

        String matchedPath = rule.getFieldPath();
        List<JsonPathSupport.PathHit> hits = JsonPathSupport.resolveAll(root, rule.getFieldPath());
        if (noText(hits, rule) && StringUtils.isNotBlank(rule.getAltPaths())) {
            for (String raw : StrUtil.split(rule.getAltPaths(), '\n')) {
                String alt = StringUtils.trim(raw);
                if (StringUtils.isBlank(alt)) {
                    continue;
                }
                List<JsonPathSupport.PathHit> altHits = JsonPathSupport.resolveAll(root, alt);
                if (!noText(altHits, rule)) {
                    hits = altHits;
                    matchedPath = alt;
                    break;
                }
            }
        }

        // 直接取值取不到，且配了「从文本里抠 JSON」，再把根节点当文本兜一次
        if (noText(hits, rule) && "2".equals(rule.getTextExtract())) {
            String extracted = JsonPathSupport.extractJson(root.toString());
            if (extracted != null) {
                hits = JsonPathSupport.resolveAll(JSONUtil.parse(extracted), rule.getFieldPath());
                matchedPath = matchedPath + "（先抠 JSON）";
            }
        }

        if (noText(hits, rule) && StringUtils.isNotBlank(rule.getRegexExpr())) {
            String candidate = applyRegex(root.toString(), rule.getRegexExpr());
            if (StringUtils.isNotBlank(candidate)) {
                return singleRead(candidate, "regex:" + rule.getRegexExpr(), rule);
            }
        }

        if (noText(hits, rule) && StringUtils.isNotBlank(rule.getDefaultValue())) {
            return singleRead(rule.getDefaultValue(), "默认值", rule);
        }

        // 值映射与归一化先逐个值做、再聚合
        List<String> values = new ArrayList<>();
        for (JsonPathSupport.PathHit hit : hits) {
            Object picked = "2".equals(rule.getValueFrom()) ? hit.key() : hit.value();
            String text = textOf(picked, rule);
            if (text != null) {
                values.add(mapValue(text, rule));
            }
        }
        return aggregateValues(values, rule, matchedPath);
    }

    /**
     * 把单个兜底值包成读取结果（正则 / 默认值分支）
     *
     * @param value       兜底文本
     * @param matchedPath 命中说明
     * @param rule        规则
     * @return 读取结果
     */
    private static RuleRead singleRead(String value, String matchedPath, AiOutput rule) {
        String text = textOf(value, rule);
        List<String> values = text == null ? List.of() : List.of(mapValue(text, rule));
        return aggregateValues(values, rule, matchedPath);
    }

    /**
     * 命中列表是否「一条可用文本都没有」
     *
     * @param hits 命中列表
     * @param rule 规则
     * @return true 全空
     */
    private static boolean noText(List<JsonPathSupport.PathHit> hits, AiOutput rule) {
        for (JsonPathSupport.PathHit hit : hits) {
            Object picked = "2".equals(rule.getValueFrom()) ? hit.key() : hit.value();
            if (textOf(picked, rule) != null) {
                return false;
            }
        }
        return true;
    }

    /**
     * 单个命中值转文本：数字去多余的零，置信度归一化，布尔按真值表；无法归一化返回 null
     *
     * @param value 命中值（取值内容=对象键名时是键名）
     * @param rule  规则
     * @return 文本，取不到返回 null
     */
    private static String textOf(Object value, AiOutput rule) {
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal.stripTrailingZeros().toPlainString();
        }
        if (value instanceof Number number) {
            return new BigDecimal(number.toString()).stripTrailingZeros().toPlainString();
        }
        if (value instanceof JSONObject || value instanceof JSONArray) {
            return value.toString();
        }
        String text = value.toString();
        if (rule != null && AiOutputValueTypeEnum.CONFIDENCE.getCode().equals(rule.getValueType())) {
            BigDecimal c = toConfidence(text);
            return c == null ? null : c.toPlainString();
        }
        if (rule != null && AiOutputValueTypeEnum.BOOLEAN.getCode().equals(rule.getValueType())) {
            Boolean b = toBoolean(text, rule);
            return b == null ? null : (b ? "true" : "false");
        }
        if (StringUtils.isBlank(text) || "null".equalsIgnoreCase(text.trim())) {
            return null;
        }
        return text;
    }

    /**
     * 按值映射转换文本（逐值做）
     *
     * @param text 文本
     * @param rule 规则
     * @return 映射后的文本，未配置映射或没命中时原样返回
     */
    private static String mapValue(String text, AiOutput rule) {
        if (rule == null || StringUtils.isBlank(rule.getValueMap())) {
            return text;
        }
        try {
            JSONObject map = JSONUtil.parseObj(rule.getValueMap());
            if (map.containsKey(text)) {
                return String.valueOf(map.get(text));
            }
            // 数字 1 与文本 "1" 在 JSON 里是两种类型，映射表按文本存的，这里兜一次
            String trimmed = StringUtils.trim(text);
            if (map.containsKey(trimmed)) {
                return String.valueOf(map.get(trimmed));
            }
        } catch (Exception ignored) {
            // 映射写坏了不该让整次识别失败：原样返回并留给人看报错
        }
        return text;
    }

    /**
     * 按聚合方式产出最终值
     * <p>
     * 1 第一个（未配聚合的默认值）/ 2 最大 / 3 最小（按归一化后的数值比）/
     * 4 全部拼接（逗号连成一个串）/ 5 逐条输出（命中几条产出几条结果）。
     *
     * @param values      逐值处理后的文本列表
     * @param rule        规则
     * @param matchedPath 命中说明
     * @return 读取结果
     */
    private static RuleRead aggregateValues(List<String> values, AiOutput rule, String matchedPath) {
        if (values.isEmpty()) {
            return new RuleRead(null, values, matchedPath);
        }
        String agg = StringUtils.blankToDefault(rule.getAggregate(), "1");
        switch (agg) {
            case "2", "3" -> {
                String best = null;
                BigDecimal bestNum = null;
                for (String text : values) {
                    BigDecimal num = toNumberOrNull(text);
                    if (num == null) {
                        continue;
                    }
                    if (bestNum == null || ("2".equals(agg) ? num.compareTo(bestNum) > 0 : num.compareTo(bestNum) < 0)) {
                        bestNum = num;
                        best = text;
                    }
                }
                return new RuleRead(best != null ? best : values.get(0), values, matchedPath);
            }
            case "4" -> {
                return new RuleRead(String.join(",", values), values, matchedPath);
            }
            case "5" -> {
                // 逐条输出：主值取第一条（第一条识别结果），全部值进入行对齐
                return new RuleRead(values.get(0), values, matchedPath);
            }
            default -> {
                return new RuleRead(values.get(0), values, matchedPath);
            }
        }
    }

    /**
     * 数值解析（聚合比大小用），解析不了返回 null
     *
     * @param text 文本
     * @return 数值或 null
     */
    private static BigDecimal toNumberOrNull(String text) {
        try {
            return new BigDecimal(StringUtils.trim(text));
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 一条规则的读取结果
     *
     * @param aggregated 聚合后的主值（取不到为 null）
     * @param perItem    逐条输出的全部值（未配逐条输出时与主值单元素一致）
     * @param matchedPath 命中说明
     */
    private record RuleRead(String aggregated, List<String> perItem, String matchedPath) {
    }

    /**
     * 正则取值
     *
     * @param text  原文
     * @param regex 正则（第一个分组为结果，无分组取整个匹配）
     * @return 匹配结果，未匹配返回 null
     */
    private static String applyRegex(String text, String regex) {
        try {
            Matcher m = Pattern.compile(regex).matcher(text);
            if (!m.find()) {
                return null;
            }
            return m.groupCount() >= 1 ? m.group(1) : m.group();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 把读取结果写入对应槽位
     *
     * @param result 解析结果
     * @param rule   规则
     * @param read   读取结果
     */
    private static void recordSlot(Result result, AiOutput rule, RuleRead read) {
        String slot = rule.getSlot();
        // 调试页要按槽位展示「是否取到 / 命中的哪条路径 / 原始值」，取不到也要留一条记录
        result.getMatchPaths().put(slot, read.matchedPath());
        result.getSlotRaw().put(slot, read.aggregated());
        result.getSlotHit().put(slot, read.aggregated() != null);
        if (read.aggregated() == null) {
            if ("1".equals(rule.getRequired())) {
                result.getMissing().add(fieldNameOf(rule));
            }
            return;
        }
        switch (slot) {
            case "1" -> result.setAlarmType(read.aggregated());
            case "2" -> result.setConfidence(toConfidence(read.aggregated()));
            case "3" -> result.setHasAlarm(toBoolean(read.aggregated(), rule));
            case "4" -> result.setBox(read.aggregated());
            case "5" -> result.setLongitude(read.aggregated());
            case "6" -> result.setLatitude(read.aggregated());
            default -> {
                // 未知槽位按附加字段处理，不丢数据
                result.getExtras().put(fieldNameOf(rule), read.aggregated());
            }
        }
        recordRows(result, rule, read);
    }

    /**
     * 逐条输出的行对齐
     * <p>
     * 配了「逐条输出」且命中多条的规则，每个值占一行、按命中顺序对齐；
     * 未配逐条输出的规则只把值放在第 1 行（多条结果时该字段只取一个值）。
     *
     * @param result 解析结果
     * @param rule   规则
     * @param read   读取结果
     */
    private static void recordRows(Result result, AiOutput rule, RuleRead read) {
        String column = fieldNameOf(rule);
        boolean perItem = "5".equals(StringUtils.blankToDefault(rule.getAggregate(), "1"))
            && read.perItem().size() > 1;
        List<String> values = perItem ? read.perItem() : List.of(read.aggregated());
        for (int i = 0; i < values.size(); i++) {
            while (result.getRows().size() <= i) {
                result.getRows().add(new LinkedHashMap<>());
            }
            result.getRows().get(i).put(column, values.get(i));
        }
    }

    /**
     * 取中文名（附加字段没有中文名时退回键名）
     *
     * @param rule 规则
     * @return 展示名
     */
    private static String fieldNameOf(AiOutput rule) {
        if (StringUtils.isNotBlank(rule.getFieldName())) {
            return rule.getFieldName();
        }
        if (StringUtils.isNotBlank(rule.getFieldPath())) {
            return rule.getFieldPath();
        }
        return "slot-" + rule.getSlot();
    }

    /**
     * 判定布尔值
     * <p>
     * 配了比较运算时，先把读到的值当数字比阈值（「分数大于 0.5 即命中」），
     * 没配比较运算就按真值表转换。
     *
     * @param text 读取值文本
     * @param rule 规则
     * @return 布尔值，无法判定返回 null
     */
    private static Boolean toBoolean(String text, AiOutput rule) {
        if (rule != null && StringUtils.isNotBlank(rule.getCompareOp()) && StringUtils.isNotBlank(rule.getCompareValue())) {
            return compare(text, rule.getCompareOp(), rule.getCompareValue());
        }
        String trimmed = StringUtils.trim(StrUtil.nullToEmpty(text));
        if (trimmed.isEmpty()) {
            return null;
        }
        String lower = trimmed.toLowerCase();
        if (TRUE_WORDS.contains(lower)) {
            return Boolean.TRUE;
        }
        if (FALSE_WORDS.contains(lower)) {
            return Boolean.FALSE;
        }
        // 数字非零也算命中，覆盖「返回 1 / 0」之外的返回值
        try {
            return new BigDecimal(lower).compareTo(BigDecimal.ZERO) != 0;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 按比较运算判定
     *
     * @param actual 实际值
     * @param op     运算编码
     * @param expect 目标值
     * @return 比较结果，无法比较返回 null
     */
    private static Boolean compare(String actual, String op, String expect) {
        if ("7".equals(op)) {
            try {
                return Pattern.compile(expect).matcher(actual).find();
            } catch (Exception e) {
                return null;
            }
        }
        if ("5".equals(op) || "6".equals(op)) {
            // 等值比较优先按数字比，再退回文本比：0.5 与 "0.50" 应该算相等
            int cmp = compareNumberOrText(actual, expect);
            return "5".equals(op) ? cmp == 0 : cmp != 0;
        }
        try {
            BigDecimal a = new BigDecimal(StringUtils.trim(actual));
            BigDecimal b = new BigDecimal(StringUtils.trim(expect));
            int c = a.compareTo(b);
            return switch (op) {
                case "1" -> c > 0;
                case "2" -> c >= 0;
                case "3" -> c < 0;
                case "4" -> c <= 0;
                default -> null;
            };
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 数字优先、退化为文本的等值比较
     *
     * @param actual 实际值
     * @param expect 目标值
     * @return 0 相等，负/正表示大小
     */
    private static int compareNumberOrText(String actual, String expect) {
        try {
            BigDecimal a = new BigDecimal(StringUtils.trim(actual));
            BigDecimal b = new BigDecimal(StringUtils.trim(expect));
            return a.compareTo(b);
        } catch (NumberFormatException e) {
            return StringUtils.trim(actual).compareTo(StringUtils.trim(expect));
        }
    }

    /**
     * 置信度归一化到 0~1
     * <p>
     * 规则：先去掉百分号与空白；大于 1 一律按百分数除以 100；0 或负数视为「无置信度」返回 null。
     * 大于 100 的是脏数据，也返回 null——返回 0.95 会把一条明显有问题的数据当成可信结果。
     *
     * @param text 原始文本
     * @return 归一化后的置信度，无法归一化返回 null
     */
    public static BigDecimal toConfidence(String text) {
        if (StringUtils.isBlank(text)) {
            return null;
        }
        String cleaned = StringUtils.trim(text).replace("%", "").replace("％", "");
        // 混在文本里的数字，如 "置信度 95"
        if (!cleaned.matches("^-?\\d+(\\.\\d+)?$")) {
            String num = applyRegex(cleaned, "(-?\\d+(?:\\.\\d+)?)");
            if (num == null) {
                return null;
            }
            cleaned = num;
        }
        BigDecimal value;
        try {
            value = new BigDecimal(cleaned);
        } catch (NumberFormatException e) {
            return null;
        }
        if (value.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        if (value.compareTo(ONE) > 0) {
            if (value.compareTo(PERCENT_MAX) > 0) {
                return null;
            }
            value = value.divide(PERCENT_MAX, CONFIDENCE_SCALE + 2, RoundingMode.HALF_UP);
        }
        return value.setScale(CONFIDENCE_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * 解析结果
     * <p>
     * 用普通类而不是 record：字段要能被逐步填充（先读告警类型、再读置信度），
     * record 是不可变的，写起来会把代码绕得很长。
     */
    public static class Result {

        /** 告警类型（算法返回的结果本身） */
        private String alarmType;

        /** 置信度（已归一化到 0~1） */
        private BigDecimal confidence;

        /** 是否告警 */
        private Boolean hasAlarm;

        /** 检测框 */
        private String box;

        /** 经度 */
        private String longitude;

        /** 纬度 */
        private String latitude;

        /** 附加字段 */
        private final Map<String, String> extras = new LinkedHashMap<>();

        /** 必填槽位缺失的字段名 */
        private final List<String> missing = new ArrayList<>();

        /** 各槽位命中的路径（仅调试回显用） */
        private final Map<String, String> matchPaths = new LinkedHashMap<>();

        /** 各槽位原始值文本（归一化之前，仅调试回显用） */
        private final Map<String, String> slotRaw = new LinkedHashMap<>();

        /** 各槽位是否取到值（仅调试回显用） */
        private final Map<String, Boolean> slotHit = new LinkedHashMap<>();

        /** 逐条输出的行（每行一条识别结果；未配逐条输出时至多一行） */
        private final List<Map<String, String>> rows = new ArrayList<>();

        /** 解析结论说明（正常时为空） */
        private String message;

        public String getAlarmType() {
            return alarmType;
        }

        public void setAlarmType(String alarmType) {
            this.alarmType = alarmType;
        }

        public BigDecimal getConfidence() {
            return confidence;
        }

        public void setConfidence(BigDecimal confidence) {
            this.confidence = confidence;
        }

        public Boolean getHasAlarm() {
            return hasAlarm;
        }

        public void setHasAlarm(Boolean hasAlarm) {
            this.hasAlarm = hasAlarm;
        }

        public String getBox() {
            return box;
        }

        public void setBox(String box) {
            this.box = box;
        }

        public String getLongitude() {
            return longitude;
        }

        public void setLongitude(String longitude) {
            this.longitude = longitude;
        }

        public String getLatitude() {
            return latitude;
        }

        public void setLatitude(String latitude) {
            this.latitude = latitude;
        }

        public Map<String, String> getExtras() {
            return extras;
        }

        public List<String> getMissing() {
            return missing;
        }

        public Map<String, String> getMatchPaths() {
            return matchPaths;
        }

        public Map<String, String> getSlotRaw() {
            return slotRaw;
        }

        public Map<String, Boolean> getSlotHit() {
            return slotHit;
        }

        public List<Map<String, String>> getRows() {
            return rows;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }
}
