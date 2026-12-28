package plus.ruoyi.business.device.controller;


import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import plus.ruoyi.business.device.service.TyDeviceMediaPlayService;
import plus.ruoyi.common.core.domain.R;


/**
 * 摄像头信息(平台设备信息直播回放接口)表控制层
 *
 * @since 2026年9月8日11:21:14
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/tyDeviceMedia")
public class TyDeviceMediaController {

    private final TyDeviceMediaPlayService tyDeviceMediaPlayService;

    /**
     * 获取设备实时播放地址
     *
     * @param deviceId  设备编号
     * @param memberkey 租户唯一标识
     */
    @GetMapping("/mediaPlay")
    public R<Object> queryMediaPlay(@RequestParam("memberkey") String memberkey, @RequestParam("deviceId") String deviceId) {
        return tyDeviceMediaPlayService.queryMediaPlay(deviceId, memberkey);
    }

    /**
     * 开启直播能力，并开启获取HTTP-M3U8地址
     *
     * @param deviceId  设备编号
     * @param memberkey 租户唯一标识
     */
    @GetMapping("/mediaLive")
    public R<Object> mediaLive(@RequestParam("memberkey") String memberkey, @RequestParam("deviceId") String deviceId) {
        return R.ok(null, tyDeviceMediaPlayService.mediaLive(deviceId, memberkey));
    }

}
