package plus.ruoyi.business.notify.service.impl;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.algorithmgateway.teleai.AiKeyCipher;
import plus.ruoyi.business.notify.NotifyConstants;
import plus.ruoyi.business.notify.dao.INotifyChannelDao;
import plus.ruoyi.business.notify.domain.NotifyChannel;
import plus.ruoyi.business.notify.domain.bo.NotifyChannelBo;
import plus.ruoyi.business.notify.domain.vo.NotifyChannelVo;
import plus.ruoyi.business.notify.enums.NotifyChannelTypeEnum;
import plus.ruoyi.business.notify.service.INotifyChannelService;
import plus.ruoyi.business.notify.support.INotifySender;
import plus.ruoyi.business.notify.support.NotifyConfigChecker;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.satoken.utils.LoginHelper;
import plus.ruoyi.system.core.dao.ISysUserDao;
import plus.ruoyi.system.core.domain.SysUser;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;

/**
 * 通知渠道配置服务实现。
 * <p>
 * 维护「平台能通过哪些通道把消息送出去」：短信、外呼、对讲、推送、站内消息各一行，
 * 每行记录该通道的接口地址、凭证与降级顺序。派发服务在告警产生时按这里的配置选通道，
 * 因此本服务管的是「能不能发」，不关心「发给谁」（收件人由设备分组负责人决定）。
 * <p>
 * 三条硬约束：
 * <ul>
 *   <li>一种渠道类型只允许一行：同类型配两行时派发不知道该用哪一行的凭证。</li>
 *   <li>凭证只存密文、页面只回显掩码；编辑时凭证留空或原样回传掩码，都表示「不改动」。</li>
 *   <li>「可用渠道」= 启用 + 参数齐全 + 凭证已配，由本服务统一判定，页面不重算。</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotifyChannelServiceImpl implements INotifyChannelService {

    /** 连通性测试的通知标题 */
    private static final String TEST_TITLE = "连通性测试";

    /** 连通性测试的通知正文 */
    private static final String TEST_CONTENT = "这是一条来自火情预警平台的连通性测试通知，收到即说明渠道配置可用。";

    /** 测试状态：成功 */
    private static final int TEST_STATUS_SUCCESS = 1;

    /** 测试状态：失败 */
    private static final int TEST_STATUS_FAIL = 0;

    private final INotifyChannelDao notifyChannelDao;
    private final ISysUserDao sysUserDao;
    private final AiKeyCipher aiKeyCipher;
    private final List<INotifySender> senders;

    /**
     * 分页查询渠道，页面按创建时间倒序。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 带类型中文名、凭证掩码与参数齐全度的渠道分页结果
     */
    @Override
    public PageResult<NotifyChannelVo> page(NotifyChannelBo bo, PageQuery pageQuery) {
        PageResult<NotifyChannelVo> result = notifyChannelDao.page(notifyChannelDao.buildQueryWrapper(bo), pageQuery)
            .convert(NotifyChannelVo.class);
        result.getRecords().forEach(this::fillDerived);
        return result;
    }

    /**
     * 列出启用的渠道，不判断参数是否齐全。
     * <p>
     * 渠道管理页的筛选下拉用它——停用的渠道不该出现在下拉里，但参数不齐的仍要能看到并去补配。
     *
     * @return 启用的渠道列表
     */
    @Override
    public List<NotifyChannelVo> listEnabled() {
        return toVoList(notifyChannelDao.listEnabled());
    }

    /**
     * 列出真正能发出去的渠道，即启用且参数齐全。
     * <p>
     * 告警规则的「触达渠道」多选用它：让配规则的人只看得到有效渠道，选不到那些配了一半的。
     *
     * @return 可用渠道列表
     */
    @Override
    public List<NotifyChannelVo> listAvailableChannels() {
        List<NotifyChannelVo> available = new ArrayList<>();
        for (NotifyChannel channel : notifyChannelDao.listEnabled()) {
            NotifyChannelVo vo = MapstructUtils.convert(channel, NotifyChannelVo.class);
            fillDerived(vo);
            if (Boolean.TRUE.equals(vo.getConfigComplete())) {
                available.add(vo);
            }
        }
        return available;
    }

    /**
     * 查询渠道详情。
     *
     * @param id 渠道主键
     * @return 渠道视图对象；不存在时返回 null
     */
    @Override
    public NotifyChannelVo get(Long id) {
        NotifyChannelVo vo = MapstructUtils.convert(notifyChannelDao.getById(id), NotifyChannelVo.class);
        fillDerived(vo);
        return vo;
    }

    /**
     * 新增渠道。
     * <p>
     * 先校验类型合法、名称不重复、同类型不重复；再补默认值（默认启用、降级顺序未设置）并把凭证加密入库。
     *
     * @param bo 渠道表单
     * @return 新渠道主键
     * @throws ServiceException 类型非法、名称重复或该类型已存在
     */
    @Override
    public Long add(NotifyChannelBo bo) {
        requireValidType(bo.getChannelType());
        if (notifyChannelDao.existsByChannelName(bo.getChannelName(), null)) {
            throw ServiceException.of("渠道名称已存在：" + bo.getChannelName());
        }
        if (notifyChannelDao.existsByChannelType(bo.getChannelType(), null)) {
            throw ServiceException.of("该渠道类型已配置，一种渠道类型只允许一行：" + NotifyChannelTypeEnum.labelOf(bo.getChannelType()));
        }
        NotifyChannel entity = MapstructUtils.convert(bo, NotifyChannel.class);
        entity.setId(null);
        if (entity.getChannelStatus() == null) {
            entity.setChannelStatus(NotifyConstants.CHANNEL_STATUS_ENABLED);
        }
        if (entity.getDegradeOrder() == null) {
            entity.setDegradeOrder(NotifyConstants.DEGRADE_ORDER_UNSET);
        }
        entity.setAppKeyCipher(encryptCredential(bo.getAppKey()));
        notifyChannelDao.insert(entity);
        return entity.getId();
    }

    /**
     * 修改渠道。
     * <p>
     * 允许改渠道类型，但改成另一类型时要保证目标类型还没有别的行；名称同样不能与其它渠道重复。
     * 凭证的处理是「留空即不改」：页面回显的是掩码，用户不动它就不能把真实凭证覆盖成一串星号。
     *
     * @param bo 渠道表单
     * @return 影响行数
     * @throws ServiceException 渠道不存在、类型非法、名称或类型重复
     */
    @Override
    public int update(NotifyChannelBo bo) {
        NotifyChannel old = notifyChannelDao.getById(bo.getId());
        if (old == null) {
            throw ServiceException.of("通知渠道不存在");
        }
        requireValidType(bo.getChannelType());
        if (!old.getChannelType().equals(bo.getChannelType())
            && notifyChannelDao.existsByChannelType(bo.getChannelType(), bo.getId())) {
            throw ServiceException.of("该渠道类型已配置，一种渠道类型只允许一行：" + NotifyChannelTypeEnum.labelOf(bo.getChannelType()));
        }
        if (notifyChannelDao.existsByChannelName(bo.getChannelName(), bo.getId())) {
            throw ServiceException.of("渠道名称已存在：" + bo.getChannelName());
        }
        NotifyChannel entity = MapstructUtils.convert(bo, NotifyChannel.class);
        // 凭证未传或传的是掩码，沿用原密文；传了新值才覆盖
        if (StrUtil.isBlank(bo.getAppKey()) || NotifyConstants.APP_KEY_MASK.equals(bo.getAppKey())) {
            entity.setAppKeyCipher(old.getAppKeyCipher());
        } else {
            entity.setAppKeyCipher(encryptCredential(bo.getAppKey()));
        }
        return notifyChannelDao.updateById(entity);
    }

    /**
     * 批量删除渠道。
     * <p>
     * 不做引用检查：告警规则引用的是渠道 ID，删掉后被引用的渠道在派发时会被当作「不可用」跳过，
     * 规则本身仍在，重新建一条渠道再改规则即可恢复，因此这里不做拦截。
     *
     * @param ids 渠道主键集合
     * @return 影响行数
     */
    @Override
    public int batchDelete(Collection<Long> ids) {
        return notifyChannelDao.deleteByIds(ids);
    }

    /**
     * 启用或停用渠道。
     * <p>
     * 停用后派发会直接跳过该渠道，已配好的参数与凭证都保留，重新启用即可恢复。
     *
     * @param id            渠道主键
     * @param channelStatus 目标状态
     * @return 影响行数
     * @throws ServiceException 渠道不存在
     */
    @Override
    public int changeStatus(Long id, Integer channelStatus) {
        NotifyChannel entity = notifyChannelDao.getById(id);
        if (entity == null) {
            throw ServiceException.of("通知渠道不存在");
        }
        entity.setChannelStatus(channelStatus);
        return notifyChannelDao.updateById(entity);
    }

    /**
     * 连通性测试：用当前操作人当收件人，真发一条测试消息。
     * <p>
     * 先查参数齐全度，缺什么直接把缺失项报出来，不再浪费一次调用；齐全则解密凭证真实发送一次。
     * 无论成功失败都会把结果与时间写回渠道行，方便页面直接看到「上次测试是什么时候、结果如何」。
     * 失败时抛错让页面弹提示，而不是只把失败写库后静默返回。
     *
     * @param id 渠道主键
     * @return 成功时的结果说明
     * @throws ServiceException 渠道不存在、参数不齐或发送失败
     */
    @Override
    public String testChannel(Long id) {
        NotifyChannel channel = notifyChannelDao.getById(id);
        if (channel == null) {
            throw ServiceException.of("通知渠道不存在");
        }
        INotifySender sender = findSender(channel.getChannelType());
        List<String> missing = NotifyConfigChecker.missingItems(channel, sender);
        if (!missing.isEmpty()) {
            String message = NotifyConfigChecker.describeMissing(missing);
            saveTestResult(channel.getId(), false, message);
            throw ServiceException.of(message);
        }
        String message;
        boolean success;
        try {
            List<SysUser> operator = currentOperatorAsReceiver();
            String credential = StrUtil.isBlank(channel.getAppKeyCipher())
                ? null : aiKeyCipher.decrypt(channel.getAppKeyCipher());
            success = sender.send(channel, credential, operator, TEST_TITLE, TEST_CONTENT);
            message = success ? "发送成功，测试通知已发往当前操作人" : "发送失败，渠道未接受本次测试";
        } catch (Exception e) {
            success = false;
            message = "测试失败：" + StrUtil.nullToDefault(e.getMessage(), e.getClass().getSimpleName());
            // 渠道连通性测试失败要能看出是网络、密钥还是服务商返回异常，必须带堆栈
            log.warn("渠道连通性测试失败：channel={} {}", channel.getChannelName(), message, e);
        }
        saveTestResult(channel.getId(), success, message);
        if (!success) {
            throw ServiceException.of(message);
        }
        return message;
    }

    /**
     * 填充派生字段：类型中文名、凭证掩码、参数齐全度与缺失项。
     *
     * @param vo 渠道视图对象
     */
    private void fillDerived(NotifyChannelVo vo) {
        if (vo == null) {
            return;
        }
        vo.setChannelTypeName(NotifyChannelTypeEnum.labelOf(vo.getChannelType()));
        vo.setAppKeyMasked(StrUtil.isBlank(vo.getAppKeyMasked()) ? "" : vo.getAppKeyMasked());
        NotifyChannel channel = new NotifyChannel();
        channel.setChannelType(vo.getChannelType());
        channel.setApiConfig(vo.getApiConfig());
        INotifySender sender = findSenderOrNull(vo.getChannelType());
        if (sender == null) {
            vo.setConfigComplete(Boolean.FALSE);
            vo.setMissingConfig("未知渠道类型");
            return;
        }
        // 凭证是否已配由数据库列决定，视角对象里只有掩码，这里回查一次
        NotifyChannel entity = notifyChannelDao.getById(vo.getId());
        if (entity != null) {
            channel.setAppKeyCipher(entity.getAppKeyCipher());
            vo.setAppKeyMasked(StrUtil.isBlank(entity.getAppKeyCipher()) ? "" : NotifyConstants.APP_KEY_MASK);
        }
        List<String> missing = NotifyConfigChecker.missingItems(channel, sender);
        vo.setConfigComplete(missing.isEmpty());
        vo.setMissingConfig(NotifyConfigChecker.describeMissing(missing));
    }

    /**
     * 按渠道类型找发送器。
     *
     * @param channelType 渠道类型编码
     * @return 发送器
     */
    private INotifySender findSender(String channelType) {
        INotifySender sender = findSenderOrNull(channelType);
        if (sender == null) {
            throw ServiceException.of("未知渠道类型：" + channelType);
        }
        return sender;
    }

    /**
     * 按渠道类型找发送器，找不到返回 null。
     *
     * @param channelType 渠道类型编码
     * @return 发送器或 null
     */
    private INotifySender findSenderOrNull(String channelType) {
        NotifyChannelTypeEnum type = NotifyChannelTypeEnum.of(channelType);
        if (type == null) {
            return null;
        }
        for (INotifySender sender : senders) {
            if (sender.type() == type) {
                return sender;
            }
        }
        return null;
    }

    /**
     * 当前操作人作为测试接收人。
     *
     * @return 只含当前操作人的列表
     */
    private List<SysUser> currentOperatorAsReceiver() {
        Long userId = LoginHelper.getUserId();
        SysUser user = userId == null ? null : sysUserDao.getById(userId);
        if (user == null) {
            throw ServiceException.of("无法确定当前操作人，请重新登录后再测试");
        }
        List<SysUser> list = new ArrayList<>();
        list.add(user);
        return list;
    }

    /**
     * 保存测试结果。
     *
     * @param id      渠道主键
     * @param success 是否成功
     * @param message 结果说明
     */
    private void saveTestResult(Long id, boolean success, String message) {
        NotifyChannel update = new NotifyChannel();
        update.setId(id);
        update.setTestStatus(success ? TEST_STATUS_SUCCESS : TEST_STATUS_FAIL);
        update.setTestTime(new Date());
        update.setTestMessage(StrUtil.sub(message, 0, 500));
        notifyChannelDao.updateById(update);
    }

    /**
     * 校验渠道类型合法性。
     *
     * @param channelType 渠道类型编码
     */
    private void requireValidType(String channelType) {
        if (!NotifyChannelTypeEnum.isValid(channelType)) {
            throw ServiceException.of("渠道类型不合法：" + channelType);
        }
    }

    /**
     * 加密凭证；空值返回 null。
     *
     * @param appKey 凭证明文
     * @return 密文或 null
     */
    private String encryptCredential(String appKey) {
        return StrUtil.isBlank(appKey) ? null : aiKeyCipher.encrypt(appKey.trim());
    }

    /**
     * 批量转视图对象并填充派生字段。
     *
     * @param entities 渠道实体列表
     * @return 视图对象列表
     */
    private List<NotifyChannelVo> toVoList(List<NotifyChannel> entities) {
        List<NotifyChannelVo> list = new ArrayList<>();
        for (NotifyChannel entity : entities) {
            NotifyChannelVo vo = MapstructUtils.convert(entity, NotifyChannelVo.class);
            fillDerived(vo);
            list.add(vo);
        }
        return list;
    }
}
