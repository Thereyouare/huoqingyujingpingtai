package plus.ruoyi.business.device.service;

import plus.ruoyi.business.device.domain.bo.DeviceInfoBo;
import plus.ruoyi.business.device.domain.vo.DeviceInfoVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 设备信息服务接口
 *
 */
public interface IDeviceInfoService {

    /**
     * 根据主键查询设备详情。
     *
     * @param id 设备主键
     * @return 设备详情，不存在时返回null
     */
    DeviceInfoVo get(Long id);

    /**
     * 分页查询设备信息。
     *
     * @param bo        查询条件
     * @param pageQuery 分页和排序参数
     * @return 设备分页结果
     */
    PageResult<DeviceInfoVo> page(DeviceInfoBo bo, PageQuery pageQuery);

    /**
     * 从视频云同步并新增设备信息。
     *
     * @param bo 同步条件，仅使用视频云租户标识和设备编码
     * @return 新增设备主键
     * @throws plus.ruoyi.common.core.exception.ServiceException 查询失败、设备不存在或设备编码重复时抛出
     */
    Long add(DeviceInfoBo bo);

    /**
     * 修改设备信息。
     *
     * @param bo 设备业务对象，主键不能为空
     * @return 影响行数
     * @throws plus.ruoyi.common.core.exception.ServiceException 设备不存在或编码重复时抛出
     */
    int update(DeviceInfoBo bo);

    /**
     * 批量逻辑删除设备信息。
     *
     * @param ids 设备主键集合
     * @return 影响行数
     * @throws plus.ruoyi.common.core.exception.ServiceException 主键集合为空时抛出
     */
    int batchDelete(Collection<Long> ids);

    /**
     * 获取设备实时播放地址（4.2 视频监控基础版）
     * 调用视频云 queryMediaPlay 接口解析 flv/rtmp/rtsp 三种地址
     *
     * @param id 设备主键
     * @return key: flvUrl / rtmpUrl / rtspUrl
     */
    Map<String, String> getPlayUrl(Long id);

    /**
     * 批量启用/禁用设备（4.1 批量操作）
     *
     * @param ids          设备主键集合
     * @param deviceStatus 设备状态：0禁用 1启用
     * @return 影响行数
     */
    int batchChangeStatus(List<Long> ids, Integer deviceStatus);
}
