package plus.ruoyi.business.algorithmgateway.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 段里的一个引用项（段类型 2「引用其他字段」用，多个引用项按 refSep 拼接）
 * <p>
 * 与前端 AiSegmentRef 逐字段对齐。
 */
@Data
public class AiSegmentRef implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 来源：text固定值 param输入参数 row变量或前面的行 ts时间戳 nonce随机串 key密钥字段
     * sign签名结果 method请求方法 path请求路径 query规范化查询串 digest请求体摘要 runtimeHeader运行时请求头
     */
    private String kind;

    /**
     * 引用内容：text=原文；param=输入参数全路径；row=行名称（变量或排在它前面的行）；
     * runtimeHeader=运行时头名；key=密钥字段名；ts/nonce/method/path/query/sign 不需要值
     */
    private String value;

    /**
     * 时间戳单位（kind=ts）：1 秒 2 毫秒
     */
    private String unit;

    /**
     * 请求体摘要算法（kind=digest）：1 SHA256 2 MD5 3 SHA1
     */
    private String digestAlg;
}
