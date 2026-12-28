package plus.ruoyi.business.notify.support.sender;

import cn.hutool.core.util.StrUtil;
import plus.ruoyi.system.core.domain.SysUser;

import java.util.List;

/**
 * 接收人手机号收集工具
 * <p>
 * 只取有手机号的接收人；去重后以英文逗号连接。手机号只在调用服务商时使用，不落库、不导出。
 *
 */
public final class NotifyReceiverPhones {

    private NotifyReceiverPhones() {
    }

    /**
     * 把接收人的手机号拼成逗号串。
     *
     * @param receivers 接收人
     * @return 逗号分隔的手机号串，一个都没有时返回空串
     */
    public static String joinPhones(List<SysUser> receivers) {
        StringBuilder sb = new StringBuilder();
        for (SysUser user : receivers) {
            String phone = user.getPhone();
            if (StrUtil.isBlank(phone)) {
                continue;
            }
            String trimmed = phone.trim();
            if (sb.indexOf(trimmed) >= 0) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(",");
            }
            sb.append(trimmed);
        }
        return sb.toString();
    }
}
