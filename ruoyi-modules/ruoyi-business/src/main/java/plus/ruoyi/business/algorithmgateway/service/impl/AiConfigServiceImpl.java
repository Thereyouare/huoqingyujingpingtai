package plus.ruoyi.business.algorithmgateway.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import plus.ruoyi.business.algorithmgateway.dao.IAiConfigDao;
import plus.ruoyi.business.algorithmgateway.dao.IAiResultDao;
import plus.ruoyi.business.algorithmgateway.domain.AiConfig;
import plus.ruoyi.business.algorithmgateway.domain.AiResult;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiConfigBo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiConfigVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiRecognizeVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiAuthVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiOutputVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiParamVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AlgoOptionVo;
import plus.ruoyi.business.algorithmgateway.enums.AlgoCallModeEnum;
import plus.ruoyi.business.algorithmgateway.enums.AlgoSceneEnum;
import plus.ruoyi.business.algorithmgateway.enums.AlgoStatusEnum;
import plus.ruoyi.business.algorithmgateway.service.IAiConfigService;
import plus.ruoyi.business.algorithmgateway.service.IAiAuthService;
import plus.ruoyi.business.algorithmgateway.service.IAiOutputConfigService;
import plus.ruoyi.business.algorithmgateway.service.IAiParamService;
import plus.ruoyi.business.algorithmgateway.teleai.AiKeyCipher;
import plus.ruoyi.business.framestrategy.dao.IFrameStrategyDao;
import plus.ruoyi.business.framestrategy.domain.FrameStrategy;
import plus.ruoyi.business.workorder.dao.IAlarmRuleDao;
import plus.ruoyi.business.workorder.domain.AlarmRule;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 算法目录（AI接口配置）服务实现
 * <p>
 * 算法目录是识别链路的源头：一条记录 = 一个算法版本，记录了调用地址、鉴权方式、
 * 超时与输入输出约定；执行端按任务快照里的完整接口地址与密钥去认图（不再查部署侧的算法清单）。
 * <p>
 * 三条约束决定了这个类的大部分逻辑：
 * 1. 算法名称 + 版本唯一——名称是展示标识，抽帧策略、告警规则、算法结果一律按主键 id 关联；
 * 2. 同一算法名称下同一时刻只允许一个版本启用——保证「算法ID → 告警规则」是单值指向，
 *    启用一个版本时把同名的其它版本自动停用；
 * 3. 被抽帧策略引用、名下还有算法结果、被告警规则引用时，不允许停用与删除，
 *    避免策略在运行期默默取不到算法。
 * <p>
 * appKey 在库里是密文，对外回显一律掩码，只有内部取地址时解密。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiConfigServiceImpl implements IAiConfigService {

    /** 探测请求的超时兜底（毫秒） */
    private static final long DEFAULT_PROBE_TIMEOUT_MILLIS = 5000L;

    /** 连通性探测用的 HTTP 客户端（只发一个 GET，不建连接池） */
    private final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofMillis(DEFAULT_PROBE_TIMEOUT_MILLIS)).build();

    /** appKey 前端回显掩码（提交掩码值时保留原密文，不覆盖） */
    private static final String APP_KEY_MASK = "******";

    private final IAiConfigDao aiConfigDao;
    private final IAiResultDao aiResultDao;
    private final IFrameStrategyDao frameStrategyDao;
    private final IAlarmRuleDao alarmRuleDao;
    private final AiKeyCipher aiKeyCipher;
    private final IAiParamService aiParamService;
    private final IAiAuthService aiAuthService;
    private final IAiOutputConfigService aiOutputConfigService;
    /**
     * 根据ID查询（appKey 脱敏为掩码，不回传明文/密文）
     */
    @Override
    public AiConfigVo get(Long id) {
        AiConfig entity = aiConfigDao.getById(id);
        if (entity == null) {
            throw ServiceException.of("算法不存在");
        }
        AiConfigVo vo = maskAppKey(MapstructUtils.convert(entity, AiConfigVo.class));
        fillDerived(vo);
        return vo;
    }

    /**
     * 查询列表（appKey 脱敏）
     * <p>
     * 不分页，供下拉与导出使用；每条都附带引用次数等派生字段，便于页面直接展示「能不能删」。
     */
    @Override
    public List<AiConfigVo> list(AiConfigBo bo) {
        List<AiConfig> entities = aiConfigDao.list(aiConfigDao.buildQueryWrapper(bo));
        List<AiConfigVo> vos = maskAppKeyList(MapstructUtils.convert(entities, AiConfigVo.class));
        vos.forEach(this::fillDerived);
        return vos;
    }

    /**
     * 分页查询（appKey 脱敏，附带引用次数与结果条数）
     */
    @Override
    public PageResult<AiConfigVo> page(AiConfigBo bo, PageQuery pageQuery) {
        PageResult<AiConfig> entityPage = aiConfigDao.page(aiConfigDao.buildQueryWrapper(bo), pageQuery);
        PageResult<AiConfigVo> voPage = entityPage.convert(AiConfigVo.class);
        List<AiConfigVo> records = maskAppKeyList(voPage.getRecords());
        records.forEach(this::fillDerived);
        voPage.setRecords(records);
        return voPage;
    }

    /**
     * 新增算法
     * <p>
     * 校验名称+版本唯一；若直接以「启用」状态入库，先把同名称的其它版本停用。
     * 未指定状态时按草稿入库：新算法通常还要配地址与密钥，没配完就被识别链路取到会直接失败。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(AiConfigBo bo) {
        checkNameVersionUnique(bo.getConfigName(), bo.getVersion(), null);
        AiConfig entity = MapstructUtils.convert(bo, AiConfig.class);
        // 未显式指定状态时按「草稿」入库，避免新算法未配完就被识别链路取到
        if (StringUtils.isBlank(entity.getStatus())) {
            entity.setStatus(AlgoStatusEnum.DRAFT.getCode());
        }
        beforeSave(entity);
        if (AlgoStatusEnum.ENABLED.getCode().equals(entity.getStatus())) {
            disableSameName(entity.getConfigName());
        }
        aiConfigDao.insert(entity);
        return entity.getId();
    }

    /**
     * 修改算法（appKey 为空或掩码时保留原密文）
     * <p>
     * 页面拿到的是掩码，原样提交回来不能当成新密钥写库；只有本次从「非启用」改为「启用」时才
     * 处理同名版本的停用，已在启用状态下的编辑不重复触发。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int update(AiConfigBo bo) {
        if (bo.getId() == null) {
            throw ServiceException.of("算法ID不能为空");
        }
        AiConfig old = aiConfigDao.getById(bo.getId());
        if (old == null) {
            throw ServiceException.of("算法不存在");
        }
        checkNameVersionUnique(bo.getConfigName(), bo.getVersion(), bo.getId());
        AiConfig entity = MapstructUtils.convert(bo, AiConfig.class);
        // appKey 为空或为掩码：保留库中原密文，避免前端回显后提交把密钥覆盖成掩码
        if (StrUtil.isBlank(entity.getAppKey()) || APP_KEY_MASK.equals(entity.getAppKey())) {
            entity.setAppKey(old.getAppKey());
        }
        beforeSave(entity);
        if (AlgoStatusEnum.ENABLED.getCode().equals(entity.getStatus())
            && !AlgoStatusEnum.ENABLED.getCode().equals(old.getStatus())) {
            disableSameName(entity.getConfigName());
        }
        return aiConfigDao.updateById(entity);
    }

    /**
     * 批量删除
     * <p>
     * 三重拦截：名下还有算法结果 → 被抽帧策略引用 → 被告警规则引用。
     * 顺序不能反：结果与规则都以「算法ID」为外键，本算法存在的结果必须先清掉。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchDelete(Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw ServiceException.of("ID集合不能为空");
        }
        for (Long id : ids) {
            AiConfig entity = aiConfigDao.getById(id);
            if (entity == null) {
                continue;
            }
            String algoName = entity.getConfigName();
            Long resultCount = countResults(entity.getId());
            if (resultCount > 0) {
                throw ServiceException.of("算法「" + algoName + "」下还有 " + resultCount
                    + " 条算法结果，请先在「算法结果」中删除后再删算法");
            }
            Long strategyCount = countStrategyReferences(entity.getId());
            if (strategyCount > 0) {
                throw ServiceException.of("算法「" + algoName + "」已被 " + strategyCount
                    + " 条通道抽帧策略引用，请先在「通道抽帧策略」中更换算法后再删除");
            }
            Long ruleCount = countRuleReferences(entity.getId());
            if (ruleCount > 0) {
                throw ServiceException.of("算法「" + algoName + "」已被 " + ruleCount
                    + " 条告警规则引用，请先在「告警规则配置」中更换算法后再删除");
            }
        }
        return aiConfigDao.deleteByIds(ids);
    }

    /**
     * 启用算法（同名称其它版本自动停用）
     * <p>
     * 先把同名版本停用再置启用，保证任何时刻同名只有一个版本可用。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int enable(Long id) {
        AiConfig entity = aiConfigDao.getById(id);
        if (entity == null) {
            throw ServiceException.of("算法不存在");
        }
        // 启用闸门：没配好输入参数与鉴权方式的算法一旦启用，执行端拿到就是「发出去但认不出东西」，
        // 这种失败在运行期最难查，所以在启用这一刻挡住
        List<String> missing = aiParamService.checkIntegrity(id);
        if (!missing.isEmpty()) {
            throw ServiceException.of("算法「" + entity.getConfigName() + "」还不能启用：" + String.join("；", missing));
        }
        disableSameName(entity.getConfigName());
        AiConfig update = new AiConfig();
        update.setId(id);
        update.setStatus(AlgoStatusEnum.ENABLED.getCode());
        return aiConfigDao.updateById(update);
    }

    /**
     * 停用算法（允许带引用停用）
     * <p>
     * 停用是把算法从识别链路的「可取用集合」里摘掉；被抽帧策略引用时不再拦截——
     * 任务生成端（FrameScheduleServiceImpl.applyAlgoSnapshot）对取不到的算法放「只有ID的空占位项」，
     * 执行端按「该位置无可用算法」处理，不会调空地址、也不会中止整批任务；
     * 由前端在确认框里提示引用影响，让人自行权衡后停用。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int disable(Long id) {
        AiConfig entity = aiConfigDao.getById(id);
        if (entity == null) {
            throw ServiceException.of("算法不存在");
        }
        AiConfig update = new AiConfig();
        update.setId(id);
        update.setStatus(AlgoStatusEnum.DISABLED.getCode());
        return aiConfigDao.updateById(update);
    }

    /**
     * 获取当前启用的配置实体（appKey 已解密，仅供内部调用）
     * <p>
     * 不按名称筛选，取最近更新的一条：调用方没有指定算法时使用。
     *
     * @return 启用中的配置，一条都没有时返回 null
     */
    @Override
    public AiConfig getEnabled() {
        PlusLambdaQuery<AiConfig> lqw = PlusLambdaQuery.of();
        lqw.eq(AiConfig::getStatus, AlgoStatusEnum.ENABLED.getCode());
        lqw.orderByDesc(AiConfig::getUpdateTime);
        List<AiConfig> list = aiConfigDao.list(lqw);
        if (CollUtil.isEmpty(list)) {
            return null;
        }
        AiConfig config = list.get(0);
        config.setAppKey(aiKeyCipher.decrypt(config.getAppKey()));
        return config;
    }

    /**
     * 按算法名称取启用中的版本（appKey 已解密，仅供内部调用）
     * <p>
     * 名称未指定时回落到 {@link #getEnabled()}：调用点手上没有算法名称时，取全局最近启用的那条。
     *
     * @param algoName 算法名称，可为空
     * @return 启用中的配置，取不到时返回 null
     */
    @Override
    public AiConfig getEnabledByName(String algoName) {
        if (StringUtils.isBlank(algoName)) {
            return getEnabled();
        }
        PlusLambdaQuery<AiConfig> lqw = PlusLambdaQuery.of();
        lqw.eq(AiConfig::getConfigName, algoName);
        lqw.eq(AiConfig::getStatus, AlgoStatusEnum.ENABLED.getCode());
        lqw.orderByDesc(AiConfig::getUpdateTime);
        List<AiConfig> list = aiConfigDao.list(lqw);
        if (CollUtil.isEmpty(list)) {
            return null;
        }
        AiConfig config = list.get(0);
        config.setAppKey(aiKeyCipher.decrypt(config.getAppKey()));
        return config;
    }

    /**
     * 按主键取启用中的版本（appKey 已解密，仅供内部调用）
     *
     * @param id 算法主键
     * @return 启用中的配置，不存在或未启用返回 null
     */
    @Override
    public AiConfig getEnabledById(Long id) {
        if (id == null) {
            return null;
        }
        AiConfig config = aiConfigDao.getById(id);
        if (config == null || !AlgoStatusEnum.ENABLED.getCode().equals(config.getStatus())) {
            return null;
        }
        config.setAppKey(aiKeyCipher.decrypt(config.getAppKey()));
        return config;
    }

    /**
     * 取算法目录用于生成任务的标识快照
     * <p>
     * 抽帧策略里的 algoIds 是逗号串，控制面生成任务时把它翻译成「算法名 + 平台 + 配置ID」的快照写进任务，
     * 执行端只认快照里的完整接口地址与密钥，运行期不再回查目录，策略改了也不影响已下发的任务。
     * <p>
     * 名称在算法目录里查不到（或未启用）时照样占位：
     * 少一条就会让后续算法全部错位，宁可让那一位空着。
     *
     * @param algoIds 策略上的算法ID串，逗号分隔，可为空
     * @return 与 algoIds 中有效项一一对应、顺序一致的快照列表
     */
    @Override
    public List<AlgoSnapshot> resolveAlgoSnapshots(String algoIds) {
        List<AlgoSnapshot> snapshots = new ArrayList<>();
        if (StringUtils.isBlank(algoIds)) {
            return snapshots;
        }
        Set<Long> seen = new LinkedHashSet<>();
        for (String raw : algoIds.split("[,，]")) {
            String trimmed = raw.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            Long configId;
            try {
                configId = Long.valueOf(trimmed);
            } catch (NumberFormatException e) {
                log.warn("策略里的算法ID非法，快照里按空占位: value={}", trimmed);
                snapshots.add(new AlgoSnapshot(trimmed, null, null, List.of(), new AiAuthVo(), List.of()));
                continue;
            }
            // 同一ID只展开一次：顺序去重，保证快照与策略串的位置一一对应
            if (!seen.add(configId)) {
                continue;
            }
            AiConfig config = getEnabledById(configId);
            if (config == null) {
                log.warn("策略引用的算法不在目录中或未启用，快照里按空占位: configId={}", configId);
                // 配置键始终写出：执行端按固定结构读，缺键会让它误判成「老版本快照」
                snapshots.add(new AlgoSnapshot(trimmed, null, configId, List.of(), new AiAuthVo(), List.of()));
                continue;
            }
            snapshots.add(new AlgoSnapshot(config.getConfigName(), config.getPlatform(), config.getId(),
                MapstructUtils.convert(aiParamService.listByConfigId(config.getId()), AiParamVo.class),
                aiAuthService.getAuth(config.getId()),
                MapstructUtils.convert(aiOutputConfigService.listEntities(config.getId()), AiOutputVo.class)));
        }
        return snapshots;
    }


    /**
     * 测试指定算法连通性
     * <p>
     * 业务识别本身由执行端完成，控制面不调算法认图；这个接口只服务于「填完参数点一下测试」，
     * 证明 <strong>地址可达 + 鉴权头能被接受</strong>，不解析业务结果。判定口径：
     * 1) 连不上、超时、DNS 失败 → 明确报网络问题；
     * 2) 返回 401/403 → 地址通了但 appKey 不对；
     * 3) 其它任何响应（含 4xx/5xx）都算「可达」，因为仅凭一个空请求无法判断算法本身是否正常，
     *    再往下就只能由执行端在真实现场验证。
     *
     * @param id 算法主键
     * @return 给用户看的一句话结论
     */
    @Override
    public String testConnection(Long id) {
        AiConfig config = aiConfigDao.getById(id);
        if (config == null) {
            throw ServiceException.of("算法不存在");
        }
        if (StrUtil.isBlank(config.getApiUrl())) {
            return "连接失败：还没有填写接口地址";
        }
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(config.getApiUrl()))
            .timeout(Duration.ofMillis(resolveTimeout(config.getTimeout())))
            .header("Content-Type", "application/json")
            .header("appId", StrUtil.nullToEmpty(config.getAppId()))
            .header("appKey", StrUtil.nullToEmpty(aiKeyCipher.decrypt(config.getAppKey())))
            .GET()
            .build();
        try {
            // HttpResponse 不是 AutoCloseable，不能写进 try-with-resources
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();
            if (status == 401 || status == 403) {
                return "连接失败：接口地址可达，但鉴权未通过（HTTP " + status + "），请检查 appId / appKey";
            }
            return "连接成功：接口地址可达（HTTP " + status + "），业务可用性请由执行端现场验证";
        } catch (Exception e) {
            return "连接失败：" + StrUtil.subPre(e.getClass().getSimpleName() + ": " + e.getMessage(), 200);
        }
    }

    /**
     * 超时兜底：配置为空或非正数时用 5 秒，避免探测请求挂住页面
     *
     * @param timeout 页面上配置的超时毫秒数，可为空
     * @return 可用的超时毫秒数
     */
    private long resolveTimeout(Integer timeout) {
        return timeout != null && timeout > 0 ? timeout : DEFAULT_PROBE_TIMEOUT_MILLIS;
    }

    /**
     * 查询选项列表（含停用项，供告警规则等按 status 自行过滤）
     * <p>
     * 只取编号、名称、版本、地址、状态五列，并禁用 appKey 脱敏，供下拉与摘要展示；
     * 需要完整字段的页面走分页接口。
     */
    @Override
    public List<AiConfigVo> listForOption() {
        PlusLambdaQuery<AiConfig> lqw = PlusLambdaQuery.of();
        lqw.select(AiConfig::getId, AiConfig::getConfigName, AiConfig::getVersion, AiConfig::getApiUrl,
            AiConfig::getStatus);
        lqw.orderByAsc(AiConfig::getConfigName);
        List<AiConfig> list = aiConfigDao.list(lqw);
        return MapstructUtils.convert(list, AiConfigVo.class);
    }

    /**
     * 查询可用算法下拉（只含启用中的算法）
     * <p>
     * value 是算法ID（b_ai_config.id）：抽帧策略与告警规则都按 ID 关联算法；
     * 同一时刻同名只可能有一个启用版本，ID 天然唯一，无需去重。
     */
    @Override
    public List<AlgoOptionVo> listAlgoOptions() {
        PlusLambdaQuery<AiConfig> lqw = PlusLambdaQuery.of();
        lqw.eq(AiConfig::getStatus, AlgoStatusEnum.ENABLED.getCode());
        lqw.orderByAsc(AiConfig::getConfigName);
        List<AiConfig> list = aiConfigDao.list(lqw);
        List<AlgoOptionVo> options = new ArrayList<>(list.size());
        for (AiConfig config : list) {
            options.add(new AlgoOptionVo(config.getConfigName(), config.getId()));
        }
        return options;
    }

    /**
     * 统计算法被通道抽帧策略引用的次数
     * <p>
     * 列表页用它决定删除按钮是否可用，只算本算法名称能出现几次，不展开策略里的其它算法。
     *
     * @param id 算法主键
     * @return 引用次数，算法不存在时返回 0
     */
    @Override
    public Long countReferences(Long id) {
        AiConfig entity = aiConfigDao.getById(id);
        if (entity == null) {
            return 0L;
        }
        return countStrategyReferences(entity.getId());
    }

    /**
     * 校验「算法名称 + 版本」唯一
     *
     * @param configName 算法名称
     * @param version    版本号
     * @param excludeId  校验时排除的自身主键，新增时传 null
     * @throws ServiceException 名称与版本已存在时抛出
     */
    @Override
    public void checkNameVersionUnique(String configName, String version, Long excludeId) {
        PlusLambdaQuery<AiConfig> lqw = PlusLambdaQuery.of();
        lqw.eq(AiConfig::getConfigName, configName);
        lqw.eq(AiConfig::getVersion, version);
        lqw.ne(AiConfig::getId, excludeId);
        if (aiConfigDao.exists(lqw)) {
            throw ServiceException.of("算法名称「" + configName + "」的版本「" + version
                + "」已存在，请修改版本号");
        }
    }

    /**
     * 停用同名称的其它版本
     * <p>
     * 用 lambdaUpdate 而不是逐条查改：一个 UPDATE 语句就能把同名称所有启用版本置停用，
     * 也避免「查出来再改」在并发下漏掉刚被启用的那条。
     */
    private void disableSameName(String configName) {
        aiConfigDao.lambdaUpdate()
            .set(AiConfig::getStatus, AlgoStatusEnum.DISABLED.getCode())
            .eq(AiConfig::getConfigName, configName)
            .eq(AiConfig::getStatus, AlgoStatusEnum.ENABLED.getCode())
            .update();
    }

    /**
     * 填充只读派生字段：被抽帧策略引用次数、名下结果条数、场景中文名
     * <p>
     * 这三项都不落库，按主键现算：数据量小，且引用关系随时会变，存下来反而要维护一致性。
     *
     * @param vo 待填充的视图
     */
    private void fillDerived(AiConfigVo vo) {
        if (vo == null) {
            return;
        }
        Long id = vo.getId();
        vo.setReferenceCount(id == null ? 0L : countStrategyReferences(id));
        vo.setResultCount(id == null ? 0L : countResults(id));
        vo.setSceneTagsName(String.join("/", AlgoSceneEnum.labelListOf(vo.getSceneTags())));
    }

    /**
     * 统计抽帧策略引用数（b_frame_strategy.algo_ids）
     *
     * @param configId 算法主键
     * @return 引用该算法的策略条数
     */
    private Long countStrategyReferences(Long configId) {
        if (configId == null) {
            return 0L;
        }
        // 策略侧是 algo_ids 逗号串（一条策略可挂多个算法），整词匹配交给 SQL 做，避免 LIKE 误伤相邻ID
        return frameStrategyDao.countByAlgoId(configId);
    }

    /**
     * 统计该算法下的结果条数
     *
     * @param configId 算法主键
     * @return 算法结果条数，有值即说明该算法已经跑出过识别记录
     */
    private Long countResults(Long configId) {
        if (configId == null) {
            return 0L;
        }
        PlusLambdaQuery<AiResult> lqw = PlusLambdaQuery.of();
        lqw.eq(AiResult::getAlgoId, configId);
        return aiResultDao.count(lqw);
    }

    /**
     * 统计告警规则引用数（b_alarm_rule.algo_id）
     *
     * @param configId 算法主键
     * @return 引用该算法的告警规则条数
     */
    private Long countRuleReferences(Long configId) {
        if (configId == null) {
            return 0L;
        }
        PlusLambdaQuery<AlarmRule> lqw = PlusLambdaQuery.of();
        lqw.eq(AlarmRule::getAlgoId, configId);
        return alarmRuleDao.count(lqw);
    }

    /**
     * 保存前处理：appKey 加密、调用方式兜底
     * <p>
     * 调用方式不在页面暴露，统一按同步调用落库，保证下游调度读到的 callMode 不为空。
     *
     * @param entity 待落库的实体，方法内直接改写
     */
    private void beforeSave(AiConfig entity) {
        entity.setAppKey(aiKeyCipher.encrypt(entity.getAppKey()));
        if (StringUtils.isBlank(entity.getCallMode())) {
            entity.setCallMode(AlgoCallModeEnum.SYNC.getCode());
        }
    }

    /**
     * appKey 脱敏（有值统一回显掩码）
     *
     * @param vo 视图对象，方法内直接改写
     * @return 同一个视图对象
     */
    private AiConfigVo maskAppKey(AiConfigVo vo) {
        if (vo != null && StringUtils.isNotBlank(vo.getAppKey())) {
            vo.setAppKey(APP_KEY_MASK);
        }
        return vo;
    }

    /**
     * 批量 appKey 脱敏
     */
    private List<AiConfigVo> maskAppKeyList(List<AiConfigVo> list) {
        if (CollUtil.isEmpty(list)) {
            return list;
        }
        for (AiConfigVo vo : list) {
            maskAppKey(vo);
        }
        return list;
    }

}
