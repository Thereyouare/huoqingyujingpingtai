package plus.ruoyi.business.device.service;

import plus.ruoyi.common.core.domain.R;

/**
 * 视频云取流服务。
 * <p>
 * 控制面本身不碰视频流，只负责两件事：用设备编号向视频云换出可播放地址（flv/rtmp/rtsp），
 * 以及为该设备开启媒体直播拿到 m3u8 地址。两件事都按视频云协议做 MD5 签名，
 * 返回结果里的业务码是视频云自己的口径（1 成功、0 失败、-1 设备离线），与项目内 R 的 code 不是一套。
 */
public interface TyDeviceMediaPlayService {

    /**
     * 查询设备实时播放地址。
     * <p>
     * 不重试：取流地址不是靠重试变好的，重试只会让同一台设备在一轮调度里多打几次视频云接口；
     * 失败原因由对接日志（b_integration_log）记录。
     *
     * @param deviceid  设备编号（视频云侧的设备标识）
     * @param memberkey 租户唯一标识，为空时回落到配置的默认密钥
     * @return 含 code、flvuri、rtmpuri、rtspuri、serialNum 与中文备注的结果；取不到地址时三个地址字段为空串
     */
    R<Object> queryMediaPlay(String deviceid, String memberkey);

    /**
     * 开启媒体直播，换取 HTTP-M3U8 地址。
     *
     * @param deviceid  设备编号
     * @param memberkey 租户唯一标识，为空时回落到配置的默认密钥
     * @return 视频云返回的 result 对象字符串（含 m3u8uri/rtmpuri/rtspuri/serialNum）
     * @throws ServiceException 视频云业务码不是成功码时抛出，消息为视频云返回的 msg
     */
    String mediaLive(String deviceid, String memberkey);

}
