package plus.ruoyi.business.algorithmgateway.domain.vo;

import plus.ruoyi.business.algorithmgateway.domain.AiConfig;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiConfigBo;
import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import plus.ruoyi.common.excel.annotation.ExcelDictFormat;
import plus.ruoyi.common.excel.convert.ExcelDictConvert;
import io.github.linpeilie.annotations.AutoMappers;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * AI接口配置视图对象 b_ai_config
 *
 */
@Data
@ExcelIgnoreUnannotated
@AutoMappers({
    @AutoMapper(target = AiConfig.class),
    @AutoMapper(target = AiConfigBo.class)
})
public class AiConfigVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ExcelProperty(value = "主键id")
    private Long id;

    /**
     * 配置名称（即算法名称）
     */
    @ExcelProperty(value = "算法名称")
    private String configName;

    /**
     * 算法版本
     */
    @ExcelProperty(value = "版本")
    private String version;

    /**
     * 适用场景（字典 algo_scene，逗号拼接编码）
     */
    private String sceneTags;

    /**
     * 适用场景中文名（「白天/林区」形式，列表直接展示）
     */
    private String sceneTagsName;

    /**
     * 调用方式（字典 algo_call_mode：0同步 1异步）
     */
    @ExcelProperty(value = "调用方式", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "algo_call_mode")
    private String callMode;

    /**
     * AI平台编码（字典 fire_ai_platform）
     */
    @ExcelProperty(value = "AI平台", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "fire_ai_platform")
    private String platform;

    /**
     * 接口地址
     */
    @ExcelProperty(value = "接口地址")
    private String apiUrl;

    /**
     * 电信星河 X-APP-ID（账号ID）
     */
    @ExcelProperty(value = "X-APP-ID")
    private String appId;

    /**
     * 电信星河 X-APP-KEY（脱敏展示，不回传明文）
     */
    private String appKey;

    /**
     * 区域（省份拼音缩写）
     */
    @ExcelProperty(value = "区域")
    private String region;

    /**
     * 设备uuid
     */
    @ExcelProperty(value = "设备uuid")
    private String deviceUuid;

    /**
     * 超时时间（秒）
     */
    @ExcelProperty(value = "超时时间(秒)")
    private Integer timeout;

    /**
     * 重试次数
     */
    @ExcelProperty(value = "重试次数")
    private Integer retryTimes;

    /**
     * 状态（字典 algo_status：0草稿 1启用 2停用）
     */
    @ExcelProperty(value = "状态", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "algo_status")
    private String status;

    /**
     * 被抽帧策略引用次数（只读，实时统计，不落库）
     */
    private Long referenceCount;

    /**
     * 该算法下算法结果条数（只读，实时统计，不落库）
     */
    private Long resultCount;

    /**
     * 创建时间
     */
    @ExcelProperty(value = "创建时间")
    private Date createTime;

    /**
     * 更新时间
     */
    @ExcelProperty(value = "更新时间")
    private Date updateTime;

    /**
     * 备注
     */
    @ExcelProperty(value = "备注")
    private String remark;
}
