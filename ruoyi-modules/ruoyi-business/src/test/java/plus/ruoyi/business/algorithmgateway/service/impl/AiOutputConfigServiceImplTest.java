package plus.ruoyi.business.algorithmgateway.service.impl;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import plus.ruoyi.business.algorithmgateway.domain.bo.AiOutputBo;
import plus.ruoyi.common.core.exception.ServiceException;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 算法输出规则槽位与单条规则校验单元测试
 * <p>
 * 只覆盖纯逻辑规则：槽位 1~4 同配置至多一条、9 不限条数、正则提取必须给表达式。
 * 落库路径依赖 DAO 与 MapStruct，留给集成测试。
 */
@Tag("dev")
@DisplayName("算法输出规则-槽位与规则校验")
class AiOutputConfigServiceImplTest {

    /**
     * 构造一条规则
     *
     * @param slot 槽位
     * @return 规则
     */
    private AiOutputBo rule(String slot) {
        AiOutputBo bo = new AiOutputBo();
        bo.setSlot(slot);
        bo.setFieldPath("data.value");
        bo.setValueType("1");
        bo.setCompareOp("1");
        bo.setTextExtract("1");
        bo.setAggregate("1");
        bo.setRequired("0");
        return bo;
    }

    /**
     * 取异常文案
     *
     * @param ex 异常
     * @return 文案
     */
    private String messageOf(ServiceException ex) {
        return ex.getMessage() == null ? "" : ex.getMessage();
    }

    @Test
    @DisplayName("同一槽位配置两条规则时拒绝保存")
    void rejectDuplicateSlot() {
        List<AiOutputBo> rules = new ArrayList<>();
        rules.add(rule("2"));
        rules.add(rule("2"));
        ServiceException ex = assertThrows(ServiceException.class,
            () -> AiOutputConfigServiceImpl.validateSlots(rules));
        assertTrue(messageOf(ex).contains("一个槽位只能有一条规则"));
    }

    @Test
    @DisplayName("附加字段槽位 9 允许配置多条")
    void allowMultipleExtraSlots() {
        List<AiOutputBo> rules = new ArrayList<>();
        rules.add(rule("9"));
        rules.add(rule("9"));
        rules.add(rule("9"));
        assertDoesNotThrow(() -> AiOutputConfigServiceImpl.validateSlots(rules));
    }

    @Test
    @DisplayName("槽位为空或非法时拒绝保存")
    void rejectIllegalSlot() {
        AiOutputBo bo = rule("");
        ServiceException ex = assertThrows(ServiceException.class,
            () -> AiOutputConfigServiceImpl.validateSlots(List.of(bo)));
        assertTrue(messageOf(ex).contains("请选择槽位"));

        AiOutputBo illegal = rule("99");
        ServiceException illegalEx = assertThrows(ServiceException.class,
            () -> AiOutputConfigServiceImpl.validateSlots(List.of(illegal)));
        assertTrue(messageOf(illegalEx).contains("请选择槽位"));
    }

    @Test
    @DisplayName("提取方式为正则但未填表达式时拒绝保存")
    void rejectRegexExtractWithoutExpression() {
        AiOutputBo bo = rule("1");
        bo.setTextExtract("3");
        bo.setRegexExpr("  ");
        ServiceException ex = assertThrows(ServiceException.class,
            () -> AiOutputConfigServiceImpl.validateRule(bo));
        assertTrue(messageOf(ex).contains("必须填写正则表达式"));
    }

    @Test
    @DisplayName("正则比较运算但未填表达式时拒绝保存")
    void rejectRegexCompareWithoutExpression() {
        AiOutputBo bo = rule("1");
        bo.setCompareOp("7");
        bo.setRegexExpr(null);
        ServiceException ex = assertThrows(ServiceException.class,
            () -> AiOutputConfigServiceImpl.validateRule(bo));
        assertTrue(messageOf(ex).contains("必须填写正则表达式"));
    }
}
