package plus.ruoyi.business.algorithmgateway.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import plus.ruoyi.business.algorithmgateway.dao.IAiConfigDao;
import plus.ruoyi.business.algorithmgateway.dao.IAiOutputDao;
import plus.ruoyi.business.algorithmgateway.dao.IAiOutputSampleDao;
import plus.ruoyi.business.algorithmgateway.domain.AiOutput;
import plus.ruoyi.business.algorithmgateway.domain.AiOutputSample;
import plus.ruoyi.business.algorithmgateway.domain.AiConfig;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiOutputBo;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiOutputConfigBo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiOutputConfigVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiOutputVo;
import plus.ruoyi.business.algorithmgateway.enums.AiCompareOpEnum;
import plus.ruoyi.business.algorithmgateway.enums.AiOutputSlotEnum;
import plus.ruoyi.business.algorithmgateway.enums.AiOutputValueTypeEnum;
import plus.ruoyi.business.algorithmgateway.enums.AlgoStatusEnum;
import plus.ruoyi.business.algorithmgateway.service.IAiOutputConfigService;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.core.utils.StringUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 算法输出参数与样例服务实现
 * <p>
 * 规则整批替换；样例一条配置只留一份，保存前先校验 JSON 合法，
 * 避免把半截 JSON 存进去导致解析页打不开。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiOutputConfigServiceImpl implements IAiOutputConfigService {

    /** 附加字段槽位：不限条数，其余槽位同配置至多一条 */
    private static final String SLOT_EXTRA = "9";

    /** 提取方式：正则 */
    private static final String TEXT_EXTRACT_REGEX = "3";

    /** 样例来源：手工粘贴 */
    private static final String SAMPLE_SOURCE_MANUAL = "1";

    private final IAiOutputDao aiOutputDao;
    private final IAiOutputSampleDao aiOutputSampleDao;
    private final IAiConfigDao aiConfigDao;

    /**
     * 读取出参配置
     *
     * @param configId 算法主键
     * @return 出参配置
     */
    @Override
    public AiOutputConfigVo getOutputConfig(Long configId) {
        requireConfig(configId);
        AiOutputConfigVo vo = new AiOutputConfigVo();
        List<AiOutput> rules = aiOutputDao.listByConfigId(configId);
        List<AiOutputVo> ruleVos = MapstructUtils.convert(rules, AiOutputVo.class);
        for (AiOutputVo rule : ruleVos) {
            rule.setSlotName(AiOutputSlotEnum.labelOf(rule.getSlot()));
            rule.setValueTypeName(AiOutputValueTypeEnum.labelOf(rule.getValueType()));
        }
        vo.setRules(ruleVos);
        AiOutputSample sample = aiOutputSampleDao.getByConfigId(configId);
        if (sample != null) {
            vo.setSampleJson(sample.getSampleJson());
            vo.setSampleSource(sample.getSampleSource());
            vo.setSampleTime(sample.getSampleTime());
        }
        return vo;
    }

    /**
     * 整批保存出参配置
     *
     * @param bo 出参配置
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveOutputConfig(AiOutputConfigBo bo) {
        if (bo == null || bo.getConfigId() == null) {
            throw ServiceException.of("算法ID不能为空");
        }
        requireConfig(bo.getConfigId());
        List<AiOutputBo> rules = bo.getRules() == null ? new ArrayList<>() : bo.getRules();
        // 第 50 条：启用态下清空出参意味着解析端再也读不到值，先要求停用再清
        if (rules.isEmpty() && isEnabled(bo.getConfigId())) {
            throw ServiceException.of("当前算法处于启用状态，请先停用再删除");
        }
        validateSlots(rules);
        List<AiOutput> olds = aiOutputDao.listByConfigId(bo.getConfigId());
        if (CollUtil.isNotEmpty(olds)) {
            aiOutputDao.deleteByIds(olds.stream().map(AiOutput::getId).toList());
        }
        int index = 1;
        for (AiOutputBo rule : rules) {
            validateRule(rule);
            AiOutput entity = MapstructUtils.convert(rule, AiOutput.class);
            entity.setId(null);
            entity.setConfigId(bo.getConfigId());
            entity.setSortNo(index++);
            applyDefaults(entity);
            aiOutputDao.insert(entity);
        }
        saveSample(bo);
    }

    /**
     * 取出参规则实体
     *
     * @param configId 算法主键
     * @return 规则实体
     */
    @Override
    public List<AiOutput> listEntities(Long configId) {
        return aiOutputDao.listByConfigId(configId);
    }

    /**
     * 保存出参样例
     * <p>
     * 空样例视为显式清空；非空时必须是合法 JSON，否则不落库并提示。
     *
     * @param bo 出参配置
     */
    private void saveSample(AiOutputConfigBo bo) {
        Long configId = bo.getConfigId();
        String sampleJson = bo.getSampleJson();
        if (StringUtils.isBlank(sampleJson)) {
            aiOutputSampleDao.deleteByConfigId(configId);
            return;
        }
        if (!isValidJson(sampleJson)) {
            throw ServiceException.of("出参样例不是合法的 JSON，请检查后再保存");
        }
        AiOutputSample exist = aiOutputSampleDao.getByConfigId(configId);
        AiOutputSample entity = exist == null ? new AiOutputSample() : exist;
        entity.setConfigId(configId);
        entity.setSampleJson(sampleJson);
        entity.setSampleSource(StringUtils.isBlank(bo.getSampleSource())
            ? SAMPLE_SOURCE_MANUAL : bo.getSampleSource());
        entity.setSampleTime(new Date());
        if (exist == null) {
            aiOutputSampleDao.insert(entity);
        } else {
            aiOutputSampleDao.updateById(entity);
        }
    }

    /**
     * 校验样例文本是否为合法 JSON
     *
     * @param text 文本
     * @return true 合法
     */
    private boolean isValidJson(String text) {
        try {
            JSONUtil.parse(text);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 槽位唯一性校验：1~6 同配置至多一条，9 不限
     *
     * @param rules 规则列表
     */
    static void validateSlots(List<AiOutputBo> rules) {
        Set<String> used = new HashSet<>();
        for (AiOutputBo rule : rules) {
            if (StringUtils.isBlank(rule.getSlot()) || !AiOutputSlotEnum.isValid(rule.getSlot())) {
                throw ServiceException.of("请选择槽位");
            }
            if (SLOT_EXTRA.equals(rule.getSlot())) {
                continue;
            }
            if (!used.add(rule.getSlot())) {
                throw ServiceException.of("槽位「" + AiOutputSlotEnum.labelOf(rule.getSlot())
                    + "」已经配置过了，一个槽位只能有一条规则");
            }
        }
    }

    /**
     * 单条规则校验
     *
     * @param rule 规则
     */
    static void validateRule(AiOutputBo rule) {
        if (StringUtils.isBlank(rule.getFieldPath()) && StringUtils.isBlank(rule.getDefaultValue())
            && StringUtils.isBlank(rule.getRegexExpr())) {
            throw ServiceException.of("请填写字段路径，或给出正则 / 默认值");
        }
        if (StringUtils.isNotBlank(rule.getValueType()) && !AiOutputValueTypeEnum.isValid(rule.getValueType())) {
            throw ServiceException.of("值类型不合法");
        }
        if (StringUtils.isNotBlank(rule.getCompareOp()) && !AiCompareOpEnum.isValid(rule.getCompareOp())) {
            throw ServiceException.of("比较运算不合法");
        }
        if (TEXT_EXTRACT_REGEX.equals(rule.getTextExtract()) && StringUtils.isBlank(rule.getRegexExpr())) {
            throw ServiceException.of("提取方式为「正则」时必须填写正则表达式");
        }
        if ("7".equals(rule.getCompareOp()) && StringUtils.isBlank(rule.getRegexExpr())) {
            throw ServiceException.of("比较运算为「匹配正则」时必须填写正则表达式");
        }
    }

    /**
     * 规则默认值
     *
     * @param entity 实体
     */
    private void applyDefaults(AiOutput entity) {
        if (StringUtils.isBlank(entity.getValueType())) {
            entity.setValueType(AiOutputValueTypeEnum.TEXT.getCode());
        }
        if (StringUtils.isBlank(entity.getTextExtract())) {
            entity.setTextExtract("1");
        }
        if (StringUtils.isBlank(entity.getAggregate())) {
            entity.setAggregate("1");
        }
        if (StringUtils.isBlank(entity.getValueFrom())) {
            entity.setValueFrom("1");
        }
        if (StringUtils.isBlank(entity.getRequired())) {
            entity.setRequired("0");
        }
    }

    /**
     * 算法当前是否处于启用状态
     *
     * @param configId 算法主键
     * @return true 启用中
     */
    private boolean isEnabled(Long configId) {
        AiConfig config = aiConfigDao.getById(configId);
        return config != null && AlgoStatusEnum.ENABLED.getCode().equals(config.getStatus());
    }

    /**
     * 校验算法存在
     *
     * @param configId 算法主键
     */
    private void requireConfig(Long configId) {
        if (configId == null) {
            throw ServiceException.of("算法ID不能为空");
        }
        if (aiConfigDao.getById(configId) == null) {
            throw ServiceException.of("算法不存在或已被删除");
        }
    }
}
