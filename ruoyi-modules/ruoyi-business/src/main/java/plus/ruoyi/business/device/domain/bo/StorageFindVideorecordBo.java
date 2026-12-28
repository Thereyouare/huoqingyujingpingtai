package plus.ruoyi.business.device.domain.bo;


import lombok.Data;

/**
 * 云端录像信息查询 请求参数
 */
@Data
public class StorageFindVideorecordBo {
    /**
     * 租户唯一识别码
     */
    String memberkey;
    /**
     * 设备编号
     */
    String deviceId;
    /**
     * 开始时间(yyyy-MM-dd HH:mm:ss)
     */
    String starttime;
    /**
     * 结束时间(yyyy-MM-dd HH:mm:ss)
     */
    String endtime;
    /**
     * 请求播放协议 http：0 https：1;默认0
     */
    Integer requestplayprotocol = 0;
    /**
     * 显示条数
     */
    Integer pageSize = 20;
    /**
     * 当前页码
     */
    Integer pageNum = 1;
    /**
     * 接入网络类型(0:内网;1:公网;2:其他)
     */
    Integer accesstype = 1;
    /**
     * 请求API的IP地址，当accesstype为2时为必填项
     */
    String accessaddr;
    /**
     * 时间排序(0:降序查询;1:升序查询) 默认0
     */
    Integer sort = 0;

}
