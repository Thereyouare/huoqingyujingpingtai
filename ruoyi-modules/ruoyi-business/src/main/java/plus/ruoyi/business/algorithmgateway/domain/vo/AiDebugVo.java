package plus.ruoyi.business.algorithmgateway.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 接口调试视图对象
 * <p>
 * 固定四段：请求段、响应段、解析段、结论段。
 * 字段名与前端 aiParamTypes.ts 的 AiDebugVo 对齐，页面按段展示，
 * 使用者能一眼看出「请求发的是什么、返回的是什么、解析到了什么、结论是什么」。
 */
@Data
public class AiDebugVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 请求段
     */
    private RequestPart request = new RequestPart();

    /**
     * 响应段
     */
    private ResponsePart response = new ResponsePart();

    /**
     * 解析段
     */
    private ParsePart parse = new ParsePart();

    /**
     * 结论段
     */
    private ConclusionPart conclusion = new ConclusionPart();

    /**
     * 请求段：发出去的是什么
     */
    @Data
    public static class RequestPart implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /** HTTP 方法 */
        private String httpMethod;

        /** 完整请求地址（密钥已脱敏） */
        private String url;

        /** 请求头（已脱敏） */
        private Map<String, String> headers = new LinkedHashMap<>();

        /** 请求体（图片已占位、密钥已掩码） */
        private String bodyText;

        /** 签名原文 */
        private String signSource;

        /** 签名结果 */
        private String signResult;

        /** 有键无值的参数名 */
        private List<String> emptyParams = new ArrayList<>();
    }

    /**
     * 响应段：返回的是什么
     */
    @Data
    public static class ResponsePart implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /** HTTP 状态码，未发出请求时为 null */
        private Integer statusCode;

        /** 耗时（毫秒） */
        private Long costMs;

        /** 响应报文（超长截断） */
        private String bodyText;

        /** 响应完整字符数 */
        private Integer bodyLength;

        /** 是否被截断 */
        private boolean truncated;
    }

    /**
     * 解析段：从返回里读到了什么
     */
    @Data
    public static class ParsePart implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /** 槽位 + 附加字段的取值明细 */
        private List<ParseSlot> slots = new ArrayList<>();

        /** 附加字段的取值清单（附加字段槽位命中值的汇总） */
        private Map<String, String> extras = new LinkedHashMap<>();

        /** 逐条输出的行（每行一条识别结果；未配「逐条输出」时至多一行） */
        private List<Map<String, String>> rows = new ArrayList<>();

        /** 必填槽位缺失的字段名 */
        private List<String> missing = new ArrayList<>();

        /** 解析失败原因（正常时为空） */
        private String message;
    }

    /**
     * 单个槽位的解析明细
     */
    @Data
    public static class ParseSlot implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /** 槽位编码 */
        private String slot;

        /** 槽位/字段中文名 */
        private String fieldName;

        /** 配置的首选路径 */
        private String fieldPath;

        /** 实际命中的路径 */
        private String hitPath;

        /** 是否取到 */
        private boolean found;

        /** 原始值 */
        private String rawValue;

        /** 归一化后的值（置信度已归一到 0~1） */
        private String normalizedValue;

        /** 是否被判为命中（仅「是否命中」槽位有意义） */
        private Boolean hasAlarm;
    }

    /**
     * 结论段：一句话说清本次调试成不成、为什么
     */
    @Data
    public static class ConclusionPart implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /** 有没有结果 */
        private Boolean hasResult;

        /** 告警类型 */
        private String alarmType;

        /** 置信度 */
        private BigDecimal confidence;

        /** 是否命中告警 */
        private Boolean hasAlarm;

        /** 解析是否失败 */
        private Boolean parseFailed;

        /** 失败原因 / 附加说明 */
        private String reason;

        /** 一句话结论（页面优先展示） */
        private String text;
    }
}
