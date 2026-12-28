package plus.ruoyi.business.algorithmgateway.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import plus.ruoyi.business.algorithmgateway.dao.IAiConfigDao;
import plus.ruoyi.business.algorithmgateway.dao.IAiResultDao;
import plus.ruoyi.business.algorithmgateway.domain.AiConfig;
import plus.ruoyi.business.algorithmgateway.domain.AiResult;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiResultBo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiResultVo;
import plus.ruoyi.business.algorithmgateway.enums.AlgoResultTypeEnum;
import plus.ruoyi.business.algorithmgateway.service.IAiResultService;
import plus.ruoyi.business.workorder.dao.IAlarmRuleDao;
import plus.ruoyi.business.workorder.domain.AlarmRule;
import plus.ruoyi.common.core.dict.DictEnableStatus;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 算法结果服务实现
 * <p>
 * 算法结果回答「这个算法能认出哪些东西」：一条记录 = 一个算法下的一个识别结果（如烟雾、明火），
 * 由算法ID + 结果编码做复合唯一键。告警规则、算法识别请求、算法结果页都按这对键取用，
 * 因此所属算法一经录入不可更换，删除前也要先解除告警规则的引用。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiResultServiceImpl implements IAiResultService {

    private final IAiResultDao aiResultDao;
    private final IAiConfigDao aiConfigDao;
    private final IAlarmRuleDao alarmRuleDao;

    /**
     * 分页查询
     * <p>
     * 按算法名、结果编码排序，同一算法的结果聚在一起，方便配置告警规则时对照。
     *
     * @param bo        查询参数
     * @param pageQuery 分页参数
     * @return 分页结果，附带类型中文名与引用次数
     */
    @Override
    public PageResult<AiResultVo> page(AiResultBo bo, PageQuery pageQuery) {
        PlusLambdaQuery<AiResult> lqw = aiResultDao.buildQueryWrapper(bo);
        lqw.orderByAsc(AiResult::getAlgoId);
        lqw.orderByAsc(AiResult::getResultCode);
        PageResult<AiResult> entityPage = aiResultDao.page(lqw, pageQuery);
        PageResult<AiResultVo> voPage = entityPage.convert(AiResultVo.class);
        Map<Long, String> nameMap = loadAlgoNames(entityPage.getRecords().stream().map(AiResult::getAlgoId).toList());
        voPage.getRecords().forEach(vo -> fillDerived(vo, nameMap));
        return voPage;
    }

    /**
     * 根据ID查询
     *
     * @param id 结果主键
     * @return 结果视图，附带类型中文名与引用次数
     * @throws ServiceException 结果不存在时抛出
     */
    @Override
    public AiResultVo get(Long id) {
        AiResult entity = aiResultDao.getById(id);
        if (entity == null) {
            throw ServiceException.of("算法结果不存在");
        }
        AiResultVo vo = MapstructUtils.convert(entity, AiResultVo.class);
        fillDerived(vo, loadAlgoNames(List.of(entity.getAlgoId())));
        return vo;
    }

    /**
     * 新增（同一算法下结果编码唯一；所属算法必须已登记）
     * <p>
     * 先校验算法在目录里存在，避免录出一个挂不到算法上的孤儿结果；未指定状态时默认启用。
     *
     * @param bo 新增参数
     * @return 新记录主键
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(AiResultBo bo) {
        requireAlgoExists(bo.getAlgoId());
        checkCodeUnique(bo.getAlgoId(), bo.getResultCode(), null);
        AiResult entity = MapstructUtils.convert(bo, AiResult.class);
        if (StringUtils.isBlank(entity.getStatus())) {
            entity.setStatus(DictEnableStatus.ENABLE.getValue());
        }
        aiResultDao.insert(entity);
        return entity.getId();
    }

    /**
     * 修改（所属算法不可改：改了等于在另一棵树上新建一条，历史告警会失去对应关系）
     * <p>
     * 落库时强制沿用库里的算法名，即使入参里带了其它值也不会被写入。
     *
     * @param bo 修改参数
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int update(AiResultBo bo) {
        if (bo.getId() == null) {
            throw ServiceException.of("算法结果ID不能为空");
        }
        AiResult old = aiResultDao.getById(bo.getId());
        if (old == null) {
            throw ServiceException.of("算法结果不存在");
        }
        if (bo.getAlgoId() != null && !bo.getAlgoId().equals(old.getAlgoId())) {
            throw ServiceException.of("不允许更换所属算法，请删除后在新算法下重新录入");
        }
        checkCodeUnique(old.getAlgoId(), bo.getResultCode(), bo.getId());
        AiResult entity = MapstructUtils.convert(bo, AiResult.class);
        entity.setAlgoId(old.getAlgoId());
        return aiResultDao.updateById(entity);
    }

    /**
     * 批量删除（被告警规则引用的结果不允许删除）
     * <p>
     * 先整体校验再一次性删除：任一条被引用就整批拒绝，避免删掉一半又要回头核对。
     *
     * @param ids 结果主键集合
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchDelete(Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw ServiceException.of("ID集合不能为空");
        }
        for (Long id : ids) {
            AiResult entity = aiResultDao.getById(id);
            if (entity == null) {
                continue;
            }
            Long ruleCount = countRuleReferences(entity.getAlgoId(), entity.getResultCode());
            if (ruleCount > 0) {
                throw ServiceException.of("识别结果「" + entity.getResultName() + "」已被 " + ruleCount
                    + " 条告警规则引用，请先在「告警规则配置」中解除关联后再删除");
            }
        }
        return aiResultDao.deleteByIds(ids);
    }

    /**
     * 启用/停用
     * <p>
     * 停用不会自动解除告警规则的引用，只是不再出现在「新建规则」的下拉里；
     * 还挂着规则的停用会打一条告警日志留痕，避免有人静默把在用的结果关掉。
     *
     * @param id     结果主键
     * @param status 目标状态，只接受 0停用 / 1启用
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int changeStatus(Long id, String status) {
        AiResult entity = aiResultDao.getById(id);
        if (entity == null) {
            throw ServiceException.of("算法结果不存在");
        }
        if (!DictEnableStatus.ENABLE.getValue().equals(status)
            && !DictEnableStatus.DISABLED.getValue().equals(status)) {
            throw ServiceException.of("状态取值只能是 0停用 1启用");
        }
        // 停用不断链，所以只在「停用」时提示引用关系；仍允许停用，避免把历史规则绑死
        if (DictEnableStatus.DISABLED.getValue().equals(status)) {
            Long ruleCount = countRuleReferences(entity.getAlgoId(), entity.getResultCode());
            if (ruleCount > 0) {
                log.warn("停用仍被告警规则引用的识别结果：algoId={} code={} ruleCount={}",
                    entity.getAlgoId(), entity.getResultCode(), ruleCount);
            }
        }
        AiResult update = new AiResult();
        update.setId(id);
        update.setStatus(status);
        return aiResultDao.updateById(update);
    }

    /**
     * 查询某算法下已启用的结果
     * <p>
     * 告警规则配置页选择识别结果时使用，停用的结果不再出现。
     *
     * @param algoId 算法ID
     * @return 启用中的结果列表，按编码正序
     */
    @Override
    public List<AiResultVo> listEnabledByAlgoId(Long algoId) {
        PlusLambdaQuery<AiResult> lqw = PlusLambdaQuery.of();
        lqw.eq(AiResult::getAlgoId, algoId);
        lqw.eq(AiResult::getStatus, DictEnableStatus.ENABLE.getValue());
        lqw.orderByAsc(AiResult::getResultCode);
        List<AiResult> list = aiResultDao.list(lqw);
        List<AiResultVo> vos = MapstructUtils.convert(list, AiResultVo.class);
        if (vos != null) {
            Map<Long, String> nameMap = loadAlgoNames(list.stream().map(AiResult::getAlgoId).toList());
            for (AiResultVo vo : vos) {
                fillDerived(vo, nameMap);
            }
        }
        return vos;
    }

    /**
     * 统计某条结果被告警规则引用的次数
     *
     * @param id 结果主键
     * @return 引用次数，结果不存在时返回 0
     */
    @Override
    public Long countResultReferences(Long id) {
        AiResult entity = aiResultDao.getById(id);
        if (entity == null) {
            return 0L;
        }
        return countRuleReferences(entity.getAlgoId(), entity.getResultCode());
    }

    /**
     * 填充派生字段：算法名称、类型中文名、被规则引用数
     * <p>
     * 都不落库，列表每行现算；结果条数很少，开销可忽略，换来的是规则改动后立即反映。
     *
     * @param vo          待填充的视图，方法内直接改写
     * @param algoNameMap 算法ID → 算法名称映射（批量回填用）
     */
    private void fillDerived(AiResultVo vo, Map<Long, String> algoNameMap) {
        if (vo == null) {
            return;
        }
        vo.setAlgoName(algoNameMap.get(vo.getAlgoId()));
        vo.setResultTypeName(AlgoResultTypeEnum.labelOf(vo.getResultType()));
        vo.setRuleCount(countRuleReferences(vo.getAlgoId(), vo.getResultCode()));
    }

    /**
     * 校验结果编码在同一算法下唯一
     *
     * @param algoId     算法ID
     * @param resultCode 结果编码
     * @param excludeId  校验时排除的自身主键，新增时传 null
     * @throws ServiceException 同一算法下编码已存在时抛出
     */
    private void checkCodeUnique(Long algoId, String resultCode, Long excludeId) {
        PlusLambdaQuery<AiResult> lqw = PlusLambdaQuery.of();
        lqw.eq(AiResult::getAlgoId, algoId);
        lqw.eq(AiResult::getResultCode, resultCode);
        lqw.ne(AiResult::getId, excludeId);
        if (aiResultDao.exists(lqw)) {
            throw ServiceException.of("该算法下已存在相同结果编码「" + resultCode + "」");
        }
    }

    /**
     * 校验所属算法已在算法目录登记
     * <p>
     * 结果以算法ID挂在算法上，ID不存在会得到一个在识别链路里永远取不到的结果。
     *
     * @param algoId 算法ID
     * @throws ServiceException 算法目录里查不到该ID时抛出
     */
    private void requireAlgoExists(Long algoId) {
        if (algoId == null || aiConfigDao.getById(algoId) == null) {
            throw ServiceException.of("算法不存在，请先在「算法目录管理」中登记");
        }
    }

    /**
     * 统计告警规则对某结果的引用数（规则存的是 algo + alarmType 组合）
     * <p>
     * 规则的 alarmType 存的就是结果编码，因此两列都要对上才算引用。
     *
     * @param algoId     算法ID
     * @param resultCode 结果编码
     * @return 引用条数，任一参数为空时返回 0
     */
    private Long countRuleReferences(Long algoId, String resultCode) {
        if (algoId == null || StringUtils.isBlank(resultCode)) {
            return 0L;
        }
        PlusLambdaQuery<AlarmRule> lqw = PlusLambdaQuery.of();
        lqw.eq(AlarmRule::getAlgoId, algoId);
        lqw.eq(AlarmRule::getAlarmType, resultCode);
        return alarmRuleDao.count(lqw);
    }

    /**
     * 批量取「算法ID → 算法名称」，供列表回填展示名
     *
     * @param algoIds 算法ID集合
     * @return 名称映射，入参为空时返回空映射
     */
    private Map<Long, String> loadAlgoNames(Collection<Long> algoIds) {
        if (CollUtil.isEmpty(algoIds)) {
            return Map.of();
        }
        Map<Long, String> map = new HashMap<>();
        for (AiConfig config : aiConfigDao.listByIds(algoIds)) {
            map.put(config.getId(), config.getConfigName());
        }
        return map;
    }
}
