package plus.ruoyi.business.workorder.service.impl;

import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import plus.ruoyi.business.algorithmgateway.dao.IAiConfigDao;
import plus.ruoyi.business.algorithmgateway.domain.AiConfig;
import plus.ruoyi.business.workorder.dao.IAlarmRuleDao;
import plus.ruoyi.business.workorder.domain.AlarmRule;
import plus.ruoyi.business.workorder.domain.bo.AlarmRuleBo;
import plus.ruoyi.business.workorder.domain.vo.AlarmRuleVo;
import plus.ruoyi.common.core.dict.DictEnableStatus;
import plus.ruoyi.business.workorder.service.IAlarmRuleService;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 告警规则服务实现
 * <p>
 * 规则是「识别结果 → 告警等级」的映射表，一条规则的唯一标识是「算法 + 识别结果」这一组合，
 * 同一组合不允许两条规则同时存在（无论停用与否），所以新增、修改、启用三个入口都要做占用校验。
 * <p>
 * 规则自身不判断告警是否该产生，只提供等级、匹配条件与去重窗口，
 * 实际匹配由 {@link AlarmRuleMatcherImpl} 按设备与分组的关联关系执行。
 */
@Service
@RequiredArgsConstructor
public class AlarmRuleServiceImpl implements IAlarmRuleService {

    private final IAlarmRuleDao alarmRuleDao;
    private final IAiConfigDao aiConfigDao;

    /**
     * 根据ID查询
     */
    @Override
    public AlarmRuleVo get(Long id) {
        AlarmRule entity = alarmRuleDao.getById(id);
        AlarmRuleVo vo = MapstructUtils.convert(entity, AlarmRuleVo.class);
        if (vo != null) {
            fillAlgoNames(List.of(vo));
        }
        return vo;
    }

    /**
     * 分页查询
     */
    @Override
    public PageResult<AlarmRuleVo> page(AlarmRuleBo bo, PageQuery pageQuery) {
        PlusLambdaQuery<AlarmRule> wrapper = alarmRuleDao.buildQueryWrapper(bo);
        wrapper.orderByDesc(AlarmRule::getId);
        PageResult<AlarmRule> entityPage = alarmRuleDao.page(wrapper, pageQuery);
        PageResult<AlarmRuleVo> voPage = entityPage.convert(AlarmRuleVo.class);
        fillAlgoNames(voPage.getRecords());
        return voPage;
    }

    /**
     * 新增
     * <p>
     * 先做一次应用层唯一校验，给用户一句能看懂的话；
     * 库层唯一索引仍是最终保障，并发插入时由它兜底。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(AlarmRuleBo bo) {
        checkAlgoResultUnique(bo.getAlgoId(), bo.getAlarmType(), null);

        AlarmRule entity = MapstructUtils.convert(bo, AlarmRule.class);
        if (StringUtils.isBlank(entity.getStatus())) {
            entity.setStatus(DictEnableStatus.ENABLE.getValue());
        }
        alarmRuleDao.insert(entity);
        return entity.getId();
    }

    /**
     * 修改
     * <p>
     * 先确认记录还在，再做占用校验：规则被并发删除时，
     * 直接 updateById 会返回 0 行让用户以为「改了但没生效」，这里提前给出明确提示。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int update(AlarmRuleBo bo) {
        if (bo.getId() == null) {
            throw ServiceException.of("ID不能为空");
        }
        if (!alarmRuleDao.exists(bo.getId())) {
            throw ServiceException.of("数据不存在");
        }
        checkAlgoResultUnique(bo.getAlgoId(), bo.getAlarmType(), bo.getId());

        AlarmRule entity = MapstructUtils.convert(bo, AlarmRule.class);
        return alarmRuleDao.updateById(entity);
    }

    /**
     * 批量删除
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchDelete(Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw ServiceException.of("ID集合不能为空");
        }
        return alarmRuleDao.deleteByIds(ids);
    }

    /**
     * 查询所有启用状态的规则实体
     * <p>
     * 供告警匹配使用：匹配只在启用规则里找，停用规则等于「这个识别结果不再报警」。
     *
     * @return 启用状态的规则，无数据时返回空列表
     */
    @Override
    public List<AlarmRule> listEnabled() {
        return alarmRuleDao.listEnabled();
    }

    /**
     * 查询某算法下已被其他规则占用的识别结果编码
     * <p>
     * 返回的是「已占用清单」而不是「可选清单」：识别结果目录来自算法资产，
     * 前端把目录里的项减去这里返回的项，剩下的就是新规则能选的识别结果。
     *
     * @param algoId        识别算法ID
     * @param excludeRuleId 排除的规则ID
     * @return 已被占用的识别结果编码列表
     */
    @Override
    public List<String> listOccupiedResults(Long algoId, Long excludeRuleId) {
        if (algoId == null) {
            return new ArrayList<>();
        }
        PlusLambdaQuery<AlarmRule> lqw = PlusLambdaQuery.of();
        lqw.eq(AlarmRule::getAlgoId, algoId);
        if (excludeRuleId != null) {
            lqw.ne(AlarmRule::getId, excludeRuleId);
        }
        List<AlarmRule> occupied = alarmRuleDao.list(lqw);
        Set<String> codes = new HashSet<>();
        for (AlarmRule rule : occupied) {
            if (StringUtils.isNotBlank(rule.getAlarmType())) {
                codes.add(rule.getAlarmType());
            }
        }
        return new ArrayList<>(codes);
    }

    /**
     * 查询占用指定「算法 + 识别结果」的规则
     *
     * @param algoId        识别算法ID
     * @param alarmType     识别结果编码
     * @param excludeRuleId 排除的规则ID（修改自身时排除自己）
     * @return 占用该组合的规则，未被占用时返回 null
     */
    @Override
    public AlarmRuleVo getResultOccupant(Long algoId, String alarmType, Long excludeRuleId) {
        if (algoId == null || StringUtils.isBlank(alarmType)) {
            return null;
        }
        AlarmRule occupant = alarmRuleDao.getOccupant(algoId, alarmType, excludeRuleId);
        AlarmRuleVo vo = MapstructUtils.convert(occupant, AlarmRuleVo.class);
        if (vo != null) {
            fillAlgoNames(List.of(vo));
        }
        return vo;
    }

    /**
     * 修改规则启用状态
     * <p>
     * 启用要再校验一次占用关系：规则停用期间，同一「算法 + 识别结果」可能已经被新规则占走，
     * 只有启用时回头查一次才能拦住这种「两条规则并存」的局面。
     *
     * @param id     规则主键
     * @param status 目标状态（1启用 0停用）
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateStatus(Long id, String status) {
        if (id == null) {
            throw ServiceException.of("ID不能为空");
        }
        if (!DictEnableStatus.getByValue(status).getValue().equals(status)) {
            throw ServiceException.of("状态取值非法");
        }
        AlarmRule entity = alarmRuleDao.getById(id);
        if (entity == null) {
            throw ServiceException.of("数据不存在");
        }
        // 启用前再校验一次：停用期间同一组合可能已被别的规则占走
        if (DictEnableStatus.isEnabled(status)) {
            checkAlgoResultUnique(entity.getAlgoId(), entity.getAlarmType(), id);
        }
        return alarmRuleDao.lambdaUpdate()
            .set(AlarmRule::getStatus, status)
            .eq(AlarmRule::getId, id)
            .update();
    }

    /**
     * 校验「算法 + 识别结果」未被其他规则占用
     * <p>
     * 停用的规则同样算占用：唯一索引是物理约束，停用不会让索引失效，
     * 如果这里放行，用户会在启用时撞上一句数据库异常。
     *
     * @param algoId    识别算法ID
     * @param alarmType 识别结果编码
     * @param excludeId 排除的规则ID
     */
    private void checkAlgoResultUnique(Long algoId, String alarmType, Long excludeId) {
        if (algoId == null || StringUtils.isBlank(alarmType)) {
            throw ServiceException.of("识别算法与识别结果不能为空");
        }
        AlarmRule occupant = alarmRuleDao.getOccupant(algoId, alarmType, excludeId);
        if (occupant != null) {
            throw ServiceException.of("算法[" + resolveAlgoName(algoId) + "]的识别结果[" + alarmType
                + "]已被规则[" + occupant.getRuleName() + "]占用，一个识别结果只能配一条规则");
        }
    }

    /**
     * 按算法ID取算法名称（提示文案用），查不到时回退显示 ID
     *
     * @param algoId 算法ID
     * @return 算法名称
     */
    private String resolveAlgoName(Long algoId) {
        AiConfig config = aiConfigDao.getById(algoId);
        return config == null ? "未知算法#" + algoId : config.getConfigName();
    }

    /**
     * 批量回填识别算法名称（后端按 algoId 现查，列表展示用）
     *
     * @param vos 规则视图列表
     */
    private void fillAlgoNames(List<AlarmRuleVo> vos) {
        if (CollUtil.isEmpty(vos)) {
            return;
        }
        Set<Long> algoIds = new HashSet<>();
        for (AlarmRuleVo vo : vos) {
            if (vo.getAlgoId() != null) {
                algoIds.add(vo.getAlgoId());
            }
        }
        if (algoIds.isEmpty()) {
            return;
        }
        Map<Long, String> nameMap = new HashMap<>();
        for (AiConfig config : aiConfigDao.listByIds(algoIds)) {
            nameMap.put(config.getId(), config.getConfigName());
        }
        for (AlarmRuleVo vo : vos) {
            vo.setAlgoName(nameMap.get(vo.getAlgoId()));
        }
    }
}
