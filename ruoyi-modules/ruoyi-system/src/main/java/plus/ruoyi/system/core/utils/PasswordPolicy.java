package plus.ruoyi.system.core.utils;

import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.StringUtils;

import java.util.regex.Pattern;

/**
 * 强密码策略校验工具
 * <p>
 * 规则：长度 8-20 位，必须同时包含数字、大写字母、小写字母和特殊字符，
 * 且不允许包含空格与非法字符（&lt; &gt; " ' \ |）。
 * 所有涉及设置/修改密码的入口（新增用户、管理员重置密码、个人中心修改密码）统一调用本校验，作为后端兜底。
 *
 * @author 抓蛙师
 * @date 2026-09-08
 */
public final class PasswordPolicy {

    /**
     * 强密码正则：
     * (?=.*\d)                至少一个数字
     * (?=.*[a-z])             至少一个小写字母
     * (?=.*[A-Z])             至少一个大写字母
     * (?=.*[^a-zA-Z0-9<>"'|\\]) 至少一个特殊字符（排除非法字符后）
     * [^\s<>"'|\\]{8,20}      主体：8-20位，不含空格与非法字符
     */
    private static final Pattern STRONG_PASSWORD =
        Pattern.compile("^(?=.*\\d)(?=.*[a-z])(?=.*[A-Z])(?=.*[^a-zA-Z0-9<>\"'|\\\\])[^^\\s<>\"'|\\\\]{8,20}$");

    /** 校验失败提示文案（前端 rules 使用相同文案） */
    public static final String MESSAGE = "密码长度8-20位，且必须包含数字、大写字母、小写字母和特殊字符";

    private PasswordPolicy() {
    }

    /**
     * 校验密码是否符合强密码策略
     *
     * @param password 明文密码
     * @return true=符合
     */
    public static boolean isValid(String password) {
        return StringUtils.isNotBlank(password) && STRONG_PASSWORD.matcher(password).matches();
    }

    /**
     * 校验密码是否符合强密码策略，不符合则抛出业务异常
     *
     * @param password 明文密码
     * @throws ServiceException 不符合策略时抛出
     */
    public static void check(String password) {
        if (!isValid(password)) {
            throw ServiceException.of(MESSAGE);
        }
    }
}
