package plus.ruoyi.business.base.domain;

import io.github.linpeilie.annotations.AutoMapper;
import plus.ruoyi.common.core.domain.dto.PaymentDTO;
import plus.ruoyi.common.tenant.core.TenantEntity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 支付配置对象 b_payment
 *
 * @author 抓蛙师
 * @date 2025-05-14
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("b_payment")
@AutoMapper(target = PaymentDTO.class)
public class Payment extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 支付配置id
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 商户类型
     */
    private String type;

    /**
     * 商户名称
     */
    private String mchName;

    /**
     * 商户号
     */
    private String mchId;

    /**
     * 商户密钥
     */
    private String mchKey;

    /**
     * APIv3密钥
     */
    private String apiV3Key;

    /**
     * 证书路径
     */
    private String certPath;

    /**
     * 密钥路径
     */
    private String keyPath;

    /**
     * 平台证书路径
     */
    private String platformCertPath;

    /**
     * 证书序列号
     */
    private String certSerialNo;

    /**
     * p12证书路径(V2退款专用)
     */
    private String p12CertPath;

    /**
     * 状态
     */
    private String status;

    /**
     * 备注
     */
    private String remark;

    /**
     * 是否删除
     */
    @TableLogic
    private String isDeleted;


}
