package plus.ruoyi.business.device.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import cn.hutool.json.JSONUtil;


/**
 * Md5加密方法
 *
 */
public class Md5Utils {
    private static final Logger log = LoggerFactory.getLogger(Md5Utils.class);

    private static final String MD5_SIGN_KEY = "5n01793f&&";

    private static byte[] md5(String s) {
        MessageDigest algorithm;
        try {
            algorithm = MessageDigest.getInstance("MD5");
            algorithm.reset();
            algorithm.update(s.getBytes("UTF-8"));
            byte[] messageDigest = algorithm.digest();
            return messageDigest;
        } catch (Exception e) {
            // 包装后抛出：返回 null 会让上层拿着空摘要继续算签名，最终表现为「视频云返回签名错误」，
            // 真正的失败原因（算法或编码不可用）被丢掉，排查时看不到任何线索
            throw new IllegalStateException("MD5 摘要计算失败：待加密内容无法按 UTF-8 编码", e);
        }
    }

    private static final String toHex(byte hash[]) {
        if (hash == null) {
            return null;
        }
        StringBuffer buf = new StringBuffer(hash.length * 2);
        int i;

        for (i = 0; i < hash.length; i++) {
            if ((hash[i] & 0xff) < 0x10) {
                buf.append("0");
            }
            buf.append(Long.toString(hash[i] & 0xff, 16));
        }
        return buf.toString();
    }

    public static String hash(String s) {
        try {
            return new String(toHex(md5(s)).getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8);
        } catch (Exception e) {
            // 不能返回明文 s：调用方会把「明文」当成签名发出去，既签不过又泄露原文。
            // 抛出去让调用方拿到真实原因，由视频云调用侧按失败处理
            throw new IllegalStateException("MD5 计算失败：无法生成签名摘要", e);
        }
    }

    /**
     * 按视频云现有规则，对密钥前缀与请求参数 JSON 的拼接内容生成签名。
     *
     * @param parameterJson 实际发送的 parmdata JSON，字段顺序及值须保持一致
     * @return 32 位大写 MD5 签名
     * @throws IllegalArgumentException 请求参数 JSON 为 null 时抛出
     */
    public static String generatorSign(String parameterJson) {
        if (parameterJson == null) {
            throw new IllegalArgumentException("签名请求参数不能为空");
        }
        return MD5(MD5_SIGN_KEY + parameterJson);
    }

    /**
     * 32 位 MD5 加密的大写字符串
     *
     * @param s 需要加密的字符串
     * @return
     */
    public final static String MD5(String s) {
        char hexDigits[] = {'0', '1', '2', '3', '4', '5', '6', '7', '8', '9',
                'A', 'B', 'C', 'D', 'E', 'F'};
        try {
            // 固定 UTF-8，避免不同机器的默认编码导致中文参数签名不一致。
            byte[] btInput = s.getBytes(StandardCharsets.UTF_8);
            // 获得 MD5 摘要算法的 MessageDigest 对象
            MessageDigest mdInst = MessageDigest.getInstance("MD5");
            // 使用指定的字节更新摘要
            mdInst.update(btInput);
            // 获得密文
            byte[] md = mdInst.digest();
            // 把密文转换成十六进制的字符串形式
            int j = md.length;
            char str[] = new char[j * 2];
            int k = 0;
            for (int i = 0; i < j; i++) {
                byte byte0 = md[i];
                str[k++] = hexDigits[byte0 >>> 4 & 0xf];
                str[k++] = hexDigits[byte0 & 0xf];
            }
            return new String(str);
        } catch (Exception e) {
            // 不能返回 null 或吞掉异常：返回 null 会让视频云收到空签名，而 printStackTrace 只进控制台、不进日志文件，
            // 线上等于静默失败。包装后抛出，调用方按失败处理并写对接日志
            throw new IllegalStateException("MD5 摘要计算失败：运行时缺少 MD5 算法实现", e);
        }
    }

    public static void main(String[] args) {
        Map<String, Object> map = new HashMap<String, Object>();
        //map.put("enterpriseUser",messageSubscribe.getEnterpriseUser());
        map.put("memberkey", "ZCAgHRVq0H2iiigHBKo3lQ");
        map.put("deviceid", "65310002031320065988");
        //5n01793f&&
//        System.out.println("5n01793f&&" + JSONObject.toJSONString(map).trim());
        System.out.println(generatorSign(JSONUtil.toJsonStr(map)));
    }

}
