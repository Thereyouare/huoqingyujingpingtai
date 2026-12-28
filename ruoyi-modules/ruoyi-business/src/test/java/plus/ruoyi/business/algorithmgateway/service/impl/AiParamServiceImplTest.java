package plus.ruoyi.business.algorithmgateway.service.impl;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import plus.ruoyi.business.algorithmgateway.domain.AiParam;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiParamBo;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiParamTreeBo;
import plus.ruoyi.business.algorithmgateway.domain.vo.SampleTreeNodeVo;
import plus.ruoyi.business.algorithmgateway.support.AiParamTreeSupport;
import plus.ruoyi.common.core.exception.ServiceException;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 算法输入参数树派生与校验规则单元测试
 * <p>
 * 只覆盖参数树的纯逻辑：临时 id 重映射、param_key/node_level 派生、同层重名、
 * 容器节点规则、图片唯一性、父子环、出参样例节点类型判定。
 * 全部走 AiParamTreeSupport 的静态方法，不需要 Spring 容器与数据库。
 */
@Tag("dev")
@DisplayName("算法输入参数树-派生与校验规则")
class AiParamServiceImplTest {

    private static final Long CONFIG_ID = 1L;

    /**
     * 构造提交树
     *
     * @param nodes 节点
     * @return 树 BO
     */
    private AiParamTreeBo tree(AiParamBo... nodes) {
        AiParamTreeBo bo = new AiParamTreeBo();
        bo.setConfigId(CONFIG_ID);
        bo.setParamType("1");
        bo.setNodes(new ArrayList<>(List.of(nodes)));
        return bo;
    }

    /**
     * 构造一个合法叶子节点
     *
     * @param tempId    临时 id
     * @param parentId  父节点临时 id
     * @param keySegment 段名
     * @return 节点
     */
    private AiParamBo leaf(Long tempId, Long parentId, String keySegment) {
        AiParamBo bo = new AiParamBo();
        bo.setId(tempId);
        bo.setParentId(parentId);
        bo.setKeySegment(keySegment);
        bo.setNodeType("1");
        bo.setParamCategory("3");
        bo.setValueSource("31");
        bo.setFixedValue("v");
        return bo;
    }

    /**
     * 构造一个容器节点
     *
     * @param tempId    临时 id
     * @param parentId  父节点临时 id
     * @param keySegment 段名
     * @param nodeType  节点类型 4 对象 / 5 数组
     * @return 节点
     */
    private AiParamBo container(Long tempId, Long parentId, String keySegment, String nodeType) {
        AiParamBo bo = new AiParamBo();
        bo.setId(tempId);
        bo.setParentId(parentId);
        bo.setKeySegment(keySegment);
        bo.setNodeType(nodeType);
        bo.setParamCategory("1");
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
    @DisplayName("数组容器：param_key 用方括号拼下标，node_level 逐层加一")
    void deriveParamKeyForArrayChildren() {
        AiParamBo array = container(101L, null, "messages", "5");
        array.setElementType("4");
        AiParamTreeBo bo = tree(
            array,
            container(102L, 101L, "0", "4"),
            leaf(103L, 102L, "content"));
        AiParamTreeSupport.Prepared prepared = AiParamTreeSupport.prepare(bo);

        List<AiParam> nodes = prepared.nodes();
        assertEquals(3, nodes.size());
        AiParam root = nodes.get(0);
        AiParam element = nodes.get(1);
        AiParam content = nodes.get(2);

        assertEquals("messages", root.getParamKey());
        assertEquals("messages[0]", element.getParamKey());
        assertEquals("messages[0].content", content.getParamKey());
        assertEquals(1, root.getNodeLevel());
        assertEquals(2, element.getNodeLevel());
        assertEquals(3, content.getNodeLevel());
    }

    @Test
    @DisplayName("临时 id 一律重分配雪花 id，parent_id 按映射改写")
    void remapTemporaryParentIds() {
        AiParamBo array = container(-1L, null, "messages", "5");
        array.setElementType("1");
        AiParamTreeBo bo = tree(
            array,
            leaf(-2L, -1L, "0"));
        AiParamTreeSupport.Prepared prepared = AiParamTreeSupport.prepare(bo);

        AiParam root = prepared.nodes().get(0);
        AiParam child = prepared.nodes().get(1);
        assertNotNull(root.getId());
        assertNull(root.getParentId());
        assertEquals(root.getId(), child.getParentId());
        assertTrue(prepared.byId().containsKey(root.getId()));
    }

    @Test
    @DisplayName("先提交子节点再提交父节点，param_key 仍按树派生")
    void deriveParamKeyWhenChildSubmittedBeforeParent() {
        AiParamBo array = container(101L, null, "messages", "5");
        array.setElementType("4");
        AiParamTreeBo bo = tree(
            leaf(103L, 102L, "content"),
            container(102L, 101L, "0", "4"),
            array);
        AiParamTreeSupport.Prepared prepared = AiParamTreeSupport.prepare(bo);

        assertEquals("messages[0].content", prepared.nodes().get(0).getParamKey());
        assertEquals("messages[0]", prepared.nodes().get(1).getParamKey());
        assertEquals("messages", prepared.nodes().get(2).getParamKey());
    }

    @Test
    @DisplayName("数组嵌套数组：param_key 连续方括号，如 a[0][1]")
    void deriveParamKeyForNestedArray() {
        AiParamBo outer = container(201L, null, "a", "5");
        outer.setElementType("5");
        AiParamBo inner = container(202L, 201L, "0", "5");
        inner.setElementType("1");
        AiParamTreeBo bo = tree(
            outer,
            inner,
            leaf(203L, 202L, "1"));
        AiParamTreeSupport.Prepared prepared = AiParamTreeSupport.prepare(bo);

        assertEquals("a", prepared.nodes().get(0).getParamKey());
        assertEquals("a[0]", prepared.nodes().get(1).getParamKey());
        assertEquals("a[0][1]", prepared.nodes().get(2).getParamKey());
    }

    @Test
    @DisplayName("同一父节点下重名时拒绝保存")
    void rejectDuplicateSiblingKeySegment() {
        AiParamTreeBo bo = tree(
            leaf(1L, null, "content"),
            leaf(2L, null, "content"));
        ServiceException ex = assertThrows(ServiceException.class, () -> AiParamTreeSupport.prepare(bo));
        assertTrue(messageOf(ex).contains("同一层级下已存在同名节点『content』"));
    }

    @Test
    @DisplayName("不同父节点下允许同名")
    void allowSameKeySegmentUnderDifferentParents() {
        AiParamTreeBo bo = tree(
            container(10L, null, "a", "4"),
            leaf(11L, 10L, "x"),
            container(12L, null, "b", "4"),
            leaf(13L, 12L, "x"));
        AiParamTreeSupport.Prepared prepared = AiParamTreeSupport.prepare(bo);
        assertEquals(4, prepared.nodes().size());
    }

    @Test
    @DisplayName("对象/数组节点不能直接配固定值")
    void rejectFixedValueOnContainer() {
        AiParamBo container = container(1L, null, "payload", "4");
        container.setFixedValue("x");
        ServiceException ex = assertThrows(ServiceException.class,
            () -> AiParamTreeSupport.prepare(tree(container)));
        assertTrue(messageOf(ex).contains("对象/数组节点不能直接配固定值"));
    }

    @Test
    @DisplayName("只能有一个参数承载图片")
    void rejectSecondImageNode() {
        AiParamBo first = leaf(1L, null, "file1");
        first.setParamCategory("2");
        first.setValueSource("21");
        first.setImageMode("1");
        first.setFixedValue(null);
        AiParamBo second = leaf(2L, null, "file2");
        second.setParamCategory("2");
        second.setValueSource("21");
        second.setImageMode("1");
        second.setFixedValue(null);
        ServiceException ex = assertThrows(ServiceException.class,
            () -> AiParamTreeSupport.prepare(tree(first, second)));
        assertTrue(messageOf(ex).contains("只能有一个参数承载图片"));
    }

    @Test
    @DisplayName("图片参数必须选择图片形态")
    void rejectImageWithoutMode() {
        AiParamBo image = leaf(1L, null, "file");
        image.setParamCategory("2");
        image.setValueSource("21");
        image.setFixedValue(null);
        ServiceException ex = assertThrows(ServiceException.class,
            () -> AiParamTreeSupport.prepare(tree(image)));
        assertTrue(messageOf(ex).contains("必须选择图片形态"));
    }

    @Test
    @DisplayName("父子互相引用时识别为循环依赖")
    void rejectCircularParentReference() {
        AiParamBo a = leaf(1L, 2L, "a");
        AiParamBo b = leaf(2L, 1L, "b");
        ServiceException ex = assertThrows(ServiceException.class,
            () -> AiParamTreeSupport.prepare(tree(a, b)));
        assertTrue(messageOf(ex).contains("循环依赖"));
    }

    @Test
    @DisplayName("固定参数必须填写固定值")
    void rejectFixedParamWithoutValue() {
        AiParamBo bo = leaf(1L, null, "model_name");
        bo.setFixedValue("  ");
        ServiceException ex = assertThrows(ServiceException.class,
            () -> AiParamTreeSupport.prepare(tree(bo)));
        assertTrue(messageOf(ex).contains("必须填写固定值"));
    }

    @Test
    @DisplayName("出参样例：对象/数组/布尔/数字/字符串与 null 的节点类型判定")
    void parseSampleNodeTypes() {
        List<SampleTreeNodeVo> nodes = AiParamTreeSupport.parseSample(
            "{\"num\":1,\"text\":\"s\",\"flag\":true,\"none\":null,"
                + "\"obj\":{\"x\":1},\"arr\":[{\"score\":0.5}]}");

        assertEquals("2", typeOf(nodes, "num"));
        assertEquals("1", typeOf(nodes, "text"));
        assertEquals("3", typeOf(nodes, "flag"));
        assertEquals("1", typeOf(nodes, "none"));
        assertEquals("4", typeOf(nodes, "obj"));
        assertEquals("5", typeOf(nodes, "arr"));
        assertEquals("2", typeOf(nodes, "arr[0].score"));
        SampleTreeNodeVo arrayElement = nodes.stream()
            .filter(n -> "arr[0]".equals(n.getPath())).findFirst().orElseThrow();
        assertEquals("arr", arrayElement.getParentPath());
    }

    @Test
    @DisplayName("出参样例不是合法 JSON 时明确报错")
    void rejectIllegalSampleJson() {
        ServiceException ex = assertThrows(ServiceException.class,
            () -> AiParamTreeSupport.parseSample("{not-json"));
        assertTrue(messageOf(ex).contains("不是合法的 JSON"));
    }

    /**
     * 按路径取节点类型
     *
     * @param nodes 节点
     * @param path  路径
     * @return 类型
     */
    private String typeOf(List<SampleTreeNodeVo> nodes, String path) {
        return nodes.stream().filter(n -> path.equals(n.getPath()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("未找到路径 " + path + "，实际节点：" + nodes))
            .getNodeType();
    }
}
