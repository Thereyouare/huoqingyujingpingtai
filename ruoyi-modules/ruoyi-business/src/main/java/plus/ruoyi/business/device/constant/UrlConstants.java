package plus.ruoyi.business.device.constant;

public class UrlConstants {
    /**
     * 查询全量设备信息
     */
    public static final String DEVICE_INFO_URL = "/device/query?appkey=";


    /**
     * 获取设备实时播放地址
     */
    public static final  String MEDIA_PLAY_URL = "/media/play?appkey=";
    /**
     * 开启直播能力，并开启获取HTTP-M3U8地址
     */
    public  static final  String MEDIA_LIVE_URL = "/media/live?appkey=";
    /**
     * 停止视频流直播能力
     */
    public static final  String MEDIA_LIVE_STOP_URL = "/media/livestop?appkey=";
    /**
     * 获取前端录像播放地址
     */
    public static final  String MEDIA_RECORD_PLAY_URL = "/storage/find/videorecord?appkey=";

    /**
     * 获取网络摄像机设备相关信息
     */
    public static final  String DEVICE_SELECT = "/device/select?appkey=";


}
