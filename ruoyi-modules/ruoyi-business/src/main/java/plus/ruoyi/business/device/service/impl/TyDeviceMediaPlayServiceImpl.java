package plus.ruoyi.business.device.service.impl;


import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import cn.hutool.core.util.StrUtil;
import plus.ruoyi.business.device.constant.UrlConstants;
import plus.ruoyi.business.device.service.TyDeviceMediaPlayService;
import plus.ruoyi.business.integrationlog.util.IntegrationLogHelper;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.DateUtils;
import plus.ruoyi.business.device.util.Md5Utils;


import java.util.LinkedHashMap;
import java.util.Map;


/**
 * 视频云取流服务实现。
 * <p>
 * 两个接口都走「组装 parmdata → 按 map 顺序序列化做 MD5 签名 → POST → 解析视频云业务码」这一套；
 * 每次调用都会写一条对接日志，成功与否都留痕，排查取流失败时先看对接日志再看业务表。
 * <p>
 * 注意视频云的业务码是 1 成功 / 0 失败 / -1 设备离线，与本项目 R 的 code 语义不同，不能混用。
 */
@Service
@RequiredArgsConstructor
public class TyDeviceMediaPlayServiceImpl implements TyDeviceMediaPlayService {

    private static final Logger log = LoggerFactory.getLogger(TyDeviceMediaPlayServiceImpl.class);
    private final static String MEMBER_KEY = "memberkey";
    private final static String DEVICE_ID = "deviceid";
    private final static String PARM_DATA = "parmdata";
    private final static String MD5_SIGN = "sign";

    // 视频云协议的成功码为 1、失败码为 0，不能复用本项目 R 的状态码。
    private static final String MEDIA_SUCCESS = "1";
    private static final String MEDIA_FAIL = "0";


    @Value("${device.url}")
    private String deviceUrl;
    @Value("${device.ip}")
    private String deviceIp;
    @Value("${device.app_key}")
    private String appkey;
    @Value("${device.member_key}")
    private String memberKey;

    /**
     * 获取设备实时播放地址
     * <p>
     * 调一次视频云接口拿 flv/rtmp/rtsp 三种地址；失败不重试，原因由 {@code setParmData}
     * 写进对接日志（b_integration_log），排查时看对接日志即可。
     *
     * @param memberkey 租户唯一id
     * @param deviceId  设备编号
     * @return json 例子{返回信息{\"flvuri\":\"http://120.70.98.176:5007/pss/65282300031320000024_63e9d66260b25b4531e0e63a.flv\",\"rtmpuri\":\"rtmp://120.70.98.176:5006/pss/65282300031320000024_63e9d66260b25b4531e0e63a\",\"rtspuri\":\"rtsp://120.70.98.176:5005/pss/65282300031320000024_63e9d66260b25b4531e0e63a\",\"serialNum\":\"65282300031320000024_63e9d66060b25b4531e0e637\",\"videoCodeFormat\":\"1\"}}
     */
    @Override
    public R<Object> queryMediaPlay(String deviceId, String memberkey) {
        // 只调一次：重试不会让取流地址变好，反而让同一台设备在一轮调度里打多次视频云接口，
        // 失败原因已由 setParmData 落进对接日志
        JSONObject jsonObject = setParmData(deviceId, memberkey);
        JSONObject jsonObjects = new JSONObject();
        jsonObjects.put("deviceId", deviceId);
        jsonObjects.put("remark", "设备异常");
        jsonObjects.put("flvuri", "");
        jsonObjects.put("rtmpuri", "");
        jsonObjects.put("rtspuri", "");
        jsonObjects.put("serialNum", "");
        if (jsonObject == null) {
            // 无响应或异常：setParmData 已落对接日志（fail_reason 记具体原因），这里只回失败码
            jsonObjects.put("code", MEDIA_FAIL);
            return R.ok(jsonObjects);
        }
        String code = jsonObject.containsKey("code") ? String.valueOf(jsonObject.get("code")) : MEDIA_FAIL;
        // 返回的code为1是正常情况
        if (MEDIA_SUCCESS.equals(code)) {
            jsonObjects = jsonObject.getJSONObject("result");
            jsonObjects.remove("audioCodeFormat");
            jsonObjects.remove("videoCodeFormat");
            jsonObjects.put("remark", "设备正常");
            jsonObjects.put("deviceId", deviceId);
        }
        // 返回的code为-1（设备离线）
        if ("-1".equals(code)) {
            jsonObjects.put("remark", "设备异常-离线");
        }
        jsonObjects.put("code", code);
        return R.ok(jsonObjects);
    }

    /**
     * 组装预览请求参数、签名并发起调用
     * <p>
     * 签名按 LinkedHashMap 的插入顺序序列化，与视频云约定一致，调整字段顺序会让验签失败；
     * 无论成功失败都会写一条对接日志，返回值只用于上层拼装结果。
     *
     * @param deviceId  设备编号
     * @param memberkey 租户唯一标识，为空时用配置的默认值
     * @return 视频云响应，无响应返回 null
     */
    // @Log(title = "视频云直播预览接口地址调用", businessType = BusinessType.INTERFACE)
    private JSONObject setParmData(String deviceId, String memberkey) {
        JSONObject json = new JSONObject();
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(MEMBER_KEY, ObjectUtils.isNotEmpty(memberkey) ? memberkey : memberKey);
        map.put(DEVICE_ID, deviceId);
        map.put("protocolType", "rtmp");
        //map.put("accessaddr", deviceIp);
        //map.put("accesstype", 0);
        json.put(PARM_DATA, map);
        json.put(MD5_SIGN, generatorSign(map));
        log.info("视频云直播预览接口返回：{},开始时间:{}，毫秒数：{}", json, DateUtils.getTime(), System.currentTimeMillis());
        // 对接日志埋点：视频云拉流调用（记录完整请求URL与请求体参数）
        long startMs = System.currentTimeMillis();
        String apiUrl = deviceUrl + UrlConstants.MEDIA_PLAY_URL + appkey;
        String reqSummary = json.toString();
        String result = HttpUtil.post(apiUrl, json.toString());
        log.info("视频云直播预览接口返回：{}", result);
        JSONObject jsonObject = StringUtils.isBlank(result) ? null : JSONUtil.parseObj(result);
        log.info("视频云直播预览接口返回：{},结束时间:{}，毫秒数：{}", json, DateUtils.getTime(), System.currentTimeMillis());
        recordIntegrationLog(deviceId, apiUrl, reqSummary, jsonObject, result, System.currentTimeMillis() - startMs);
        return jsonObject;
    }



    /**
     * 记录一次预览调用的对接日志
     * <p>
     * 成功以视频云业务码 1 为准，不看 HTTP 状态；失败原因优先取视频云 msg，无响应时记超时。
     *
     * @param deviceId   设备编号
     * @param apiUrl     实际请求地址
     * @param reqSummary 请求体
     * @param jsonObject 解析后的响应，可能为 null
     * @param rawResp    原始响应文本
     * @param costMs     耗时（毫秒）
     */
    private void recordIntegrationLog(String deviceId, String apiUrl, String reqSummary, JSONObject jsonObject, String rawResp, long costMs) {
        String bizCode = jsonObject != null && jsonObject.containsKey("code") ? String.valueOf(jsonObject.get("code")) : "";
        boolean success = MEDIA_SUCCESS.equals(bizCode);
        String failReason = success ? null : (jsonObject != null
            ? StrUtil.subPre(StrUtil.nullToDefault(jsonObject.getStr("msg"), ""), 500)
            : "视频云无响应或超时");
        IntegrationLogHelper.record(IntegrationLogHelper.LOG_TYPE_VIDEO_STREAM, "视频云获取实时播放地址", apiUrl,
            IntegrationLogHelper.DIRECTION_OUTBOUND, reqSummary,
            bizCode, rawResp, costMs, success, failReason, deviceId);
    }

    /**
     * 生成视频云请求参数签名，沿用当前请求使用的 JSON 序列化方式。
     *
     * @param map 请求的 parmdata 参数，按传入 Map 的顺序序列化且不修改原参数
     * @return 32 位大写 MD5 签名
     * @throws IllegalArgumentException 参数为 null 时抛出
     */
    public static String generatorSign(Map<String, Object> map) {
        if (map == null) {
            throw new IllegalArgumentException("签名请求参数不能为空");
        }
        return Md5Utils.generatorSign(JSONUtil.toJsonStr(map));
    }

    /**
     * 媒体直播开启
     * <p>
     * 与预览的区别：预览拿 flv/rtmp/rtsp，这里额外申请 HTTP-M3U8 地址（accesstype=1、m3u8Type=1）；
     * 视频云返回非成功码时直接抛出，把「为什么开不起来」原样交给调用方。
     *
     * @param deviceid  设备编号
     * @param memberkey 租户唯一标识，为空时用配置的默认值
     * @return 视频云 result 对象的字符串形式（m3u8uri/rtmpuri/rtspuri/serialNum）
     * @throws ServiceException 视频云业务码不是 1 时抛出
     */
    @Override
    public String mediaLive(String deviceid, String memberkey) {
        JSONObject json = new JSONObject();
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(MEMBER_KEY, ObjectUtils.isNotEmpty(memberkey) ? memberkey : memberKey);
        map.put(DEVICE_ID, deviceid);
        map.put("accesstype", "1");
        map.put("m3u8Type", "1");
        json.put(PARM_DATA, map);
        json.put(MD5_SIGN, generatorSign(map));
        // 对接日志埋点：视频云媒体直播开启调用（记录完整请求URL与请求体参数）
        long startMs = System.currentTimeMillis();
        String apiUrl = deviceUrl + UrlConstants.MEDIA_LIVE_URL + appkey;
        String reqSummary = json.toString();
        String result = HttpUtil.post(apiUrl, json.toString());
        JSONObject jsonObject = StringUtils.isBlank(result) ? null : JSONUtil.parseObj(result);
        log.info("媒体直播开启接口返回：{}", jsonObject);
        recordLiveIntegrationLog(deviceid, apiUrl, reqSummary, jsonObject, result, System.currentTimeMillis() - startMs);
        //默认为0，调用失败
        String code = "0";
        assert jsonObject != null;
        if (jsonObject.containsKey("code")) {
            code = String.valueOf(jsonObject.get("code"));
        }
        if (!MEDIA_SUCCESS.equals(code)) {
            throw ServiceException.of(jsonObject.getStr("msg"));
        }
        JSONObject jsonObjects = jsonObject.getJSONObject("result");
        return jsonObjects.toString();
    }

    /**
     * 记录一次开启直播调用的对接日志，口径与预览调用一致
     *
     * @param deviceid   设备编号
     * @param apiUrl     实际请求地址
     * @param reqSummary 请求体
     * @param jsonObject 解析后的响应，可能为 null
     * @param rawResp    原始响应文本
     * @param costMs     耗时（毫秒）
     */
    private void recordLiveIntegrationLog(String deviceid, String apiUrl, String reqSummary, JSONObject jsonObject, String rawResp, long costMs) {
        String bizCode = jsonObject != null && jsonObject.containsKey("code") ? String.valueOf(jsonObject.get("code")) : "";
        boolean success = MEDIA_SUCCESS.equals(bizCode);
        String failReason = success ? null : (jsonObject != null
            ? StrUtil.subPre(StrUtil.nullToDefault(jsonObject.getStr("msg"), ""), 500)
            : "视频云无响应或超时");
        IntegrationLogHelper.record(IntegrationLogHelper.LOG_TYPE_VIDEO_STREAM, "视频云开启媒体直播", apiUrl,
            IntegrationLogHelper.DIRECTION_OUTBOUND, reqSummary,
            bizCode, rawResp, costMs, success, failReason, deviceid);
    }
}
