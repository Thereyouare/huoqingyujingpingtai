package plus.ruoyi.business.workorder.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 确认火情弹窗的默认值视图对象（1207 告警管理 R2）
 * <p>
 * 前端打开「确认火情」时先读这个接口，把设备分组负责人预填成处置人。
 * 这里只做「带默认值」，不做拦截：分组缺失、分组没配负责人、负责人全部停用，
 * 都通过 {@code ownerConfigured} 与 {@code tip} 告诉前端，由页面提示用户手动指定，
 * 真正的拦截仍在 confirmFire 里。
 */
@Data
public class AlarmConfirmDefaultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 告警ID
     */
    private Long ticketId;

    /**
     * 派发对象所在设备分组ID（定位不到时为 null）
     */
    private Long groupId;

    /**
     * 设备分组名称（定位不到时为 null）
     */
    private String groupName;

    /**
     * 分组是否配置了负责人ID串（只有配置了才可能带出默认处置人）
     */
    private Boolean ownerConfigured;

    /**
     * 分组负责人数量（含已停用/已删除的账号）
     */
    private Integer ownerCount;

    /**
     * 默认处置人用户ID：取第一位「存在且启用」的负责人，取不到为 null
     */
    private Long defaultAssigneeUserId;

    /**
     * 默认处置人展示名（优先昵称），取不到为 null
     */
    private String defaultAssigneeUserName;

    /**
     * 是否多位负责人（为 true 时页面提示「已带出第一位可用负责人，可修改」）
     */
    private Boolean multipleOwner;

    /**
     * 给页面直接展示的提示语
     */
    private String tip;
}
