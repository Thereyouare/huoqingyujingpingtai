package plus.ruoyi.business.algorithmgateway.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 一个段：段类型决定值从哪来（扁平段模型，无嵌套容器）
 * <p>
 * 与前端 AiHeaderSegment 逐字段对齐。除固定值与引用段外，其他类型都只有一个值来源；
 * 任意段可勾选加密（encrypt 非空时该段内容先求摘要、按输出编码输出再参与拼接）。
 * 段类型：1固定值 2引用其他字段(段内多来源) 3时间戳 4随机串 5密钥字段 6签名结果
 * 7请求方法 8请求路径 10规范化查询串 11请求体摘要 12运行时请求头
 */
@Data
public class AiHeaderSegment implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 段类型（1固定值 2引用其他字段 3时间戳 4随机串 5密钥字段 6签名结果 7请求方法 8请求路径 10规范化查询串 11请求体摘要 12运行时请求头）
     */
    private String type;

    /**
     * 固定值原文（type=1）
     */
    private String text;

    /**
     * 引用项列表（type=2），按 refSep 拼接
     */
    private List<AiSegmentRef> refs;

    /**
     * 段内连接符（type=2）：引用项之间用什么拼起来，空 = 直接相连（长度 ≤ 16）
     */
    private String refSep;

    /**
     * 时间戳单位：1秒 2毫秒（type=3 或引用项 kind=ts）
     */
    private String unit;

    /**
     * 时间戳偏移秒数（type=3）：前端传字符串，使用时统一转数字
     */
    private Object offset;

    /**
     * 时间戳格式：1数字 2 ISO8601（type=3）
     */
    private String format;

    /**
     * 随机串形态：1UUID 2三十二位十六进制（type=4 或引用项 kind=nonce）
     */
    private String mode;

    /**
     * 随机串长度（自定义十六进制位数，留空按形态默认）（type=4）
     */
    private String length;

    /**
     * 密钥字段名：appId / appKey / appSecret（type=5）
     */
    private String keyRef;

    /**
     * 请求体摘要算法：1 SHA256 / 2 MD5 / 3 SHA1（type=11 或引用项 kind=digest）
     */
    private String digestAlg;

    /**
     * 运行时请求头名称，如 Content-Type / Host（type=12 或引用项 kind=runtimeHeader）
     */
    private String runtimeHeader;

    /**
     * 加密配置：null 表示不加密；勾选后该段输出摘要
     */
    private AiSegmentEncrypt encrypt;
}
