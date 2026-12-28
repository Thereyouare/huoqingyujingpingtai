package plus.ruoyi.business.integrationlog.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 对接日志注解
 * <p>
 * 标注在"调用外部平台的服务方法"上，由 {@link plus.ruoyi.business.integrationlog.aspect.IntegrationLoggingAspect}
 * 自动记录：请求参数（方法入参JSON）、返回参数（返回值JSON）、耗时、成功失败与失败原因。
 * 新平台接入时标准场景只需加本注解即可，无需手写埋点代码；
 * 复杂场景（一次流程多次外部调用、需脱敏精简）仍使用 IntegrationLogHelper 手动埋点。
 * <p>
 * 注意：仅对外部 Bean 调用生效（Spring AOP 限制，同类内部自调用不触发切面）。
 *
 * @author fire
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface IntegrationLogging {

    /**
     * 日志类型（video_sync/video_stream/ai_recognize/alarm_push/notify_send，可扩展新平台自定义类型）
     */
    String logType();

    /**
     * 接口名称（如"XX平台设备同步"）
     */
    String apiName();

    /**
     * 请求方向（outbound调用方出站 inbound被调用方入站），默认出站
     */
    String direction() default "outbound";

    /**
     * 业务关联键的 SpEL 表达式（基于方法参数与 #result，如 "#deviceCode"、"#result.data.channelCode"），可选
     */
    String bizKeySpel() default "";

    /**
     * 接口地址的 SpEL 表达式（基于方法参数与 #result，如 "#result.apiUrl"），可选。
     * 注解方法内真实URL在方法体内拼接时，可将地址透传到返回对象后经此表达式取出。
     */
    String apiUrlSpel() default "";

    /**
     * 返回体中的业务成功字段名（boolean类型，从 R.data 或返回对象反射读取，如 "success"），可选。
     * 为空时默认：正常返回=成功、抛异常=失败。
     * 适用于"失败不抛异常、通过返回字段表达"的外部接口（如AI识别返回 success=false）。
     */
    String successField() default "";
}
