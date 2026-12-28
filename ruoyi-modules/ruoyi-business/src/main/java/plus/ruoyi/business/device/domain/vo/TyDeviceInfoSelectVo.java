package plus.ruoyi.business.device.domain.vo;

import lombok.Data;

/**
 * @version v1.0.0
 * 创建时间：2023/7/7 14:27
 */
@Data
public class TyDeviceInfoSelectVo {

    /*设备ID*/
    private String deviceid;

    /*设备名称*/
    private String devicename;

    /*在线状态 在线状态(0:离线;1:在线)*/
    private String online;

    /*接入协议*/
    private Integer protocol;
    /*设备状态(0:禁用;1:启用)*/
    private Integer status;

    /*经度*/
    private String longitude;
    /*纬度*/
    private String latitude;
}
