package plus.ruoyi.business.integrationlog.aspect;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;
import plus.ruoyi.business.integrationlog.annotation.IntegrationLogging;
import plus.ruoyi.business.integrationlog.util.IntegrationLogHelper;
import plus.ruoyi.common.core.domain.R;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 对接日志切面
 * <p>
 * 拦截标注 {@link IntegrationLogging} 的服务方法，自动收集并落库：
 * 请求参数（方法入参JSON，超长值占位）、返回参数（返回值JSON）、耗时、成功失败、失败原因、业务键。
 * 新平台对接标准场景只需在方法上加注解即可，无需手写埋点代码。
 * <p>
 * 约束：
 * 1. 异常原样重抛，不改变业务行为；埋点自身异常全部吞掉（仅打日志），不影响主流程；
 * 2. 仅对外部 Bean 调用生效（Spring AOP 限制，同类内部自调用不触发）；
 * 3. SpEL 上下文变量：方法参数按名引用（如 #deviceCode），成功后可用 #result 引用返回值。
 *
 * @author fire
 */
@Slf4j
@Aspect
@Component
public class IntegrationLoggingAspect {

    /** 顶层参数序列化超过该长度按占位符记录（避免base64图片等大参数占满摘要） */
    private static final int ARG_PLACEHOLDER_THRESHOLD = 200;

    /** 请求参数摘要最大长度 */
    private static final int REQ_SUMMARY_MAX = 1000;

    /** 返回参数摘要最大长度 */
    private static final int RESP_SUMMARY_MAX = 2000;

    private final SpelExpressionParser spelParser = new SpelExpressionParser();

    @Around("@annotation(integrationLogging)")
    public Object around(ProceedingJoinPoint point, IntegrationLogging integrationLogging) throws Throwable {
        long startMs = System.currentTimeMillis();
        String reqSummary = buildReqSummary(point);
        try {
            Object result = point.proceed();
            // 成功路径埋点（埋点异常吞掉，不影响返回）
            try {
                recordSuccess(integrationLogging, result, reqSummary, System.currentTimeMillis() - startMs, point);
            } catch (Exception e) {
                log.error("对接日志注解埋点(成功路径)异常: {}", integrationLogging.apiName(), e);
            }
            return result;
        } catch (Throwable e) {
            // 失败路径埋点后原样重抛，不改变业务异常行为
            try {
                recordFail(integrationLogging, e, reqSummary, System.currentTimeMillis() - startMs);
            } catch (Exception ex) {
                log.error("对接日志注解埋点(失败路径)异常: {}", integrationLogging.apiName(), ex);
            }
            throw e;
        }
    }

    /**
     * 正常返回：记录请求参数/返回参数/耗时/业务成功状态。
     * respCode 取 R.code（非R包装返回为空）；success 默认成功，
     * 指定 successField 时从返回体（R.data或返回对象）反射读取boolean字段判定。
     */
    private void recordSuccess(IntegrationLogging anno, Object result, String reqSummary, long costMs, ProceedingJoinPoint point) {
        String respCode = null;
        Object respTarget = result;
        if (result instanceof R<?> r) {
            respCode = String.valueOf(r.getCode());
            respTarget = r.getData();
        }
        boolean success = true;
        String failReason = null;
        if (StrUtil.isNotBlank(anno.successField())) {
            Boolean fieldVal = readBooleanField(respTarget, anno.successField());
            success = fieldVal == null || fieldVal;
            failReason = success ? null : ("业务返回" + anno.successField() + "=false，详见返回参数");
        }
        IntegrationLogHelper.record(anno.logType(), anno.apiName(), evalSpel(anno.apiUrlSpel(), point, result),
            anno.direction(), reqSummary, respCode, toJsonLimited(respTarget, RESP_SUMMARY_MAX),
            costMs, success, failReason, evalSpel(anno.bizKeySpel(), point, result));
    }

    /**
     * 异常返回：记录失败原因（异常消息），respCode=EXCEPTION，返回参数无。
     */
    private void recordFail(IntegrationLogging anno, Throwable e, String reqSummary, long costMs) {
        // 落库只存「类型 + message」给页面看（trace 太长也放不下），
        // 但控制台必须打出异常类型和完整堆栈，否则线上只能看到一句被截断的文案
        String failReason = StrUtil.blankToDefault(e.getMessage(), e.getClass().getSimpleName());
        log.error("对接失败：logType={}, apiName={}, failReason={}",
            anno.logType(), anno.apiName(), failReason, e);
        IntegrationLogHelper.record(anno.logType(), anno.apiName(), null,
            anno.direction(), reqSummary, "EXCEPTION", null,
            costMs, false, failReason, null);
    }

    /**
     * 构建请求参数摘要：参数名→值 JSON，顶层值序列化超长按占位符记录。
     */
    private String buildReqSummary(ProceedingJoinPoint point) {
        try {
            MethodSignature signature = (MethodSignature) point.getSignature();
            String[] paramNames = signature.getParameterNames();
            Object[] args = point.getArgs();
            Map<String, Object> map = new LinkedHashMap<>();
            for (int i = 0; i < args.length; i++) {
                String name = (paramNames != null && i < paramNames.length && StrUtil.isNotBlank(paramNames[i]))
                    ? paramNames[i] : "arg" + i;
                String serialized;
                try {
                    serialized = args[i] == null ? "null" : JSONUtil.toJsonStr(args[i]);
                } catch (Exception e) {
                    // JSON 化失败不是致命问题，退回 toString 继续记日志，但异常本身要留痕
                    log.warn("对接日志请求参数序列化失败，已退回 toString: arg={}", name, e);
                    serialized = String.valueOf(args[i]);
                }
                if (serialized != null && serialized.length() > ARG_PLACEHOLDER_THRESHOLD) {
                    map.put(name, StrUtil.subPre(serialized, ARG_PLACEHOLDER_THRESHOLD) + "...(len=" + serialized.length() + ")");
                } else {
                    map.put(name, args[i]);
                }
            }
            return StrUtil.subPre(JSONUtil.toJsonStr(map), REQ_SUMMARY_MAX);
        } catch (Exception e) {
            log.warn("对接日志请求参数收集失败", e);
            return null;
        }
    }

    /**
     * SpEL 求值：上下文含方法参数与 #result（可能为null），失败返回null不影响业务。
     */
    private String evalSpel(String spel, ProceedingJoinPoint point, Object result) {
        if (StrUtil.isBlank(spel)) {
            return null;
        }
        try {
            MethodSignature signature = (MethodSignature) point.getSignature();
            StandardEvaluationContext ctx = new StandardEvaluationContext();
            String[] paramNames = signature.getParameterNames();
            Object[] args = point.getArgs();
            if (paramNames != null) {
                for (int i = 0; i < paramNames.length && i < args.length; i++) {
                    ctx.setVariable(paramNames[i], args[i]);
                }
            }
            ctx.setVariable("result", result);
            Object value = spelParser.parseExpression(spel).getValue(ctx);
            return value == null ? null : String.valueOf(value);
        } catch (Exception e) {
            log.warn("对接日志SpEL解析失败: {}", spel, e);
            return null;
        }
    }

    /**
     * 从返回对象（R.data或返回对象本身）按字段名读取boolean值：优先getter（getSuccess/isSuccess），退回字段反射。
     * 字段不存在返回null（视为不判定）。
     */
    private Boolean readBooleanField(Object target, String fieldName) {
        if (target == null || StrUtil.isBlank(fieldName)) {
            return null;
        }
        String cap = StrUtil.upperFirst(fieldName);
        try {
            try {
                Method getter = target.getClass().getMethod("get" + cap);
                return (Boolean) getter.invoke(target);
            } catch (NoSuchMethodException ignored) {
                // getter/getXxx 不存在，退回 isXxx，属控制流而非错误
                try {
                    Method isGetter = target.getClass().getMethod("is" + cap);
                    return (Boolean) isGetter.invoke(target);
                } catch (NoSuchMethodException ignored2) {
                    // isXxx 也没有，最后退回字段反射
                    Field field = findField(target.getClass(), fieldName);
                    if (field == null) {
                        return null;
                    }
                    field.setAccessible(true);
                    Object value = field.get(target);
                    return value instanceof Boolean b ? b : null;
                }
            }
        } catch (Exception e) {
            log.warn("对接日志successField读取失败: {}#{}", target.getClass().getSimpleName(), fieldName, e);
            return null;
        }
    }

    private Field findField(Class<?> clazz, String fieldName) {
        for (Class<?> c = clazz; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                return c.getDeclaredField(fieldName);
            } catch (NoSuchFieldException ignored) {
                // 本层没声明就继续往父类找，找不到由调用方按「字段不存在」处理
            }
        }
        return null;
    }

    /**
     * JSON序列化并限长（null返回null）。
     */
    private String toJsonLimited(Object value, int max) {
        if (value == null) {
            return null;
        }
        try {
            return StrUtil.subPre(JSONUtil.toJsonStr(value), max);
        } catch (Exception e) {
            // 返回体不是可序列化结构（如包装了流对象）时退回 toString，但异常必须留痕
            log.warn("对接日志返回参数序列化失败，已退回 toString: type={}", value.getClass().getSimpleName(), e);
            return StrUtil.subPre(String.valueOf(value), max);
        }
    }
}
