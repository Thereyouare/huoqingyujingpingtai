package plus.ruoyi.business.algorithmgateway.teleai;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import cn.hutool.crypto.symmetric.AES;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * AI配置密钥加解密工具
 * <p>
 * 算法的 appKey 不允许明文落库：写入前用 AES 加密并加 {@code ENC:} 前缀标识，
 * 读取后只在内存中解密，对外接口一律回显掩码。
 * 前缀让「已加密」和「本来就是明文」能区分开，既避免重复加密，也让未加密的数据仍能正常读取。
 * <p>
 * 加密密钥来自配置 fire.ai.encrypt-key（16/24/32 位），生产环境必须通过环境变量覆盖，
 * 密钥变更后已有密文将无法解开。
 */
@Component
public class AiKeyCipher {

    /**
     * AES 加密密钥（默认内置16位，生产环境建议通过环境变量覆盖）
     */
    @Value("${fire.ai.encrypt-key:FireAi@2026#Key!}")
    private String encryptKey;

    /**
     * 加密明文密钥
     *
     * @param plainKey 明文密钥
     * @return AES 加密后 Base64 字符串；入参为空时原样返回（不加密空值）
     */
    public String encrypt(String plainKey) {
        if (StrUtil.isBlank(plainKey)) {
            return plainKey;
        }
        // 已是密文（带前缀标识）则不重复加密
        if (plainKey.startsWith("ENC:")) {
            return plainKey;
        }
        return "ENC:" + aes().encryptBase64(plainKey);
    }

    /**
     * 解密密钥
     *
     * @param cipherKey 密文（ENC:前缀）
     * @return 明文密钥；没有 ENC: 前缀的数据视为本来就是明文，原样返回
     */
    public String decrypt(String cipherKey) {
        if (StrUtil.isBlank(cipherKey)) {
            return cipherKey;
        }
        if (!cipherKey.startsWith("ENC:")) {
            return cipherKey;
        }
        return aes().decryptStr(cipherKey.substring(4));
    }

    /**
     * 构建 AES 实例（每次调用新建，避免线程安全问题）
     *
     * @return 使用配置密钥初始化的 AES 实例
     */
    private AES aes() {
        return SecureUtil.aes(encryptKey.getBytes());
    }
}
