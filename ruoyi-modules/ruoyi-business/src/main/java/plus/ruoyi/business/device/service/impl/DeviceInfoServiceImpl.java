package plus.ruoyi.business.device.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import plus.ruoyi.business.device.constant.UrlConstants;
import plus.ruoyi.business.device.dao.IDeviceGroupDao;
import plus.ruoyi.business.device.dao.IDeviceGroupItemDao;
import plus.ruoyi.business.device.dao.IDeviceInfoDao;
import plus.ruoyi.business.device.domain.DeviceGroup;
import plus.ruoyi.business.device.domain.DeviceGroupItem;
import plus.ruoyi.business.device.domain.DeviceInfo;
import plus.ruoyi.business.device.domain.bo.DeviceInfoBo;
import plus.ruoyi.business.device.domain.vo.DeviceInfoVo;
import plus.ruoyi.business.device.service.IDeviceInfoService;
import plus.ruoyi.business.device.service.TyDeviceMediaPlayService;
import plus.ruoyi.business.device.util.Md5Utils;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 设备信息服务实现
 *
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DeviceInfoServiceImpl implements IDeviceInfoService {

    private static final String VIDEO_CLOUD_SUCCESS = "1";
    private static final int DEVICE_QUERY_TIMEOUT_MILLIS = 15_000;

    private final IDeviceInfoDao deviceInfoDao;
    private final IDeviceGroupItemDao deviceGroupItemDao;
    private final IDeviceGroupDao deviceGroupDao;
    private final TyDeviceMediaPlayService tyDeviceMediaPlayService;

    @Value("${device.url}")
    private String deviceUrl;

    @Value("${device.app_key}")
    private String appKey;

    /**
     * 根据主键查询设备详情。
     *
     * @param id 设备主键
     * @return 设备详情，不存在时返回null
     */
    @Override
    public DeviceInfoVo get(Long id) {
        DeviceInfo entity = deviceInfoDao.getById(id);
        DeviceInfoVo vo = MapstructUtils.convert(entity, DeviceInfoVo.class);
        if (vo != null) {
            fillGroupNames(List.of(vo));
        }
        return vo;
    }

    /**
     * 分页查询设备信息。
     *
     * @param bo        查询条件
     * @param pageQuery 分页和排序参数
     * @return 设备分页结果
     */
    @Override
    public PageResult<DeviceInfoVo> page(DeviceInfoBo bo, PageQuery pageQuery) {
        PlusLambdaQuery<DeviceInfo> wrapper = deviceInfoDao.buildQueryWrapper(bo);
        PageResult<DeviceInfoVo> result = deviceInfoDao.page(wrapper, pageQuery).convert(DeviceInfoVo.class);
        fillGroupNames(result.getRecords());
        return result;
    }

    /**
     * 填充设备所属分组名称与生效抽帧策略（设备列表展示用）。
     * <p>
     * 分组关系已从中间表迁移到设备表 group_id（多对一），直接按 group_id 取名称；
     * 中间表 b_device_group_item 仅保留用于历史追溯，不再作为归属依据。
     *
     * @param records 设备记录列表
     */
    private void fillGroupNames(List<DeviceInfoVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> groupIds = records.stream()
            .map(DeviceInfoVo::getGroupId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (CollUtil.isEmpty(groupIds)) {
            return;
        }
        Map<Long, String> groupNameMap = deviceGroupDao.listByIds(groupIds).stream()
            .collect(Collectors.toMap(DeviceGroup::getId, DeviceGroup::getGroupName, (a, b) -> a));
        for (DeviceInfoVo vo : records) {
            if (vo.getGroupId() != null) {
                vo.setGroupName(groupNameMap.get(vo.getGroupId()));
            }
        }
    }

    /**
     * 从视频云同步并新增设备信息。
     *
     * @param bo 同步条件，仅使用视频云租户标识和设备编码
     * @return 新增设备主键
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(DeviceInfoBo bo) {
        if (deviceInfoDao.existsByMemberKeyAndDeviceId(bo.getMemberKey(), bo.getDeviceId(), null)) {
            throw ServiceException.of("设备编码已存在: " + bo.getDeviceId());
        }
        DeviceInfo entity = queryDeviceInfo(bo.getMemberKey(), bo.getDeviceId());
        checkDeviceCode(entity);
        deviceInfoDao.insert(entity);
        return entity.getId();
    }

    /**
     * 修改设备信息。
     *
     * @param bo 设备业务对象，主键不能为空
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int update(DeviceInfoBo bo) {
        if (bo.getId() == null) {
            throw ServiceException.of("设备信息ID不能为空");
        }
        if (!deviceInfoDao.exists(bo.getId())) {
            throw ServiceException.of("设备信息不存在");
        }
        DeviceInfo entity = MapstructUtils.convert(bo, DeviceInfo.class);
        checkDeviceCode(entity);
        return deviceInfoDao.updateById(entity);
    }

    /**
     * 批量逻辑删除设备信息。
     *
     * @param ids 设备主键集合
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchDelete(Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw ServiceException.of("设备信息ID集合不能为空");
        }
        return deviceInfoDao.deleteByIds(ids);
    }

    /**
     * 获取设备实时播放地址（4.2 视频监控基础版）
     * 设备记录自带视频云租户标识 memberKey，为空时由视频云服务回退默认配置
     */
    @Override
    public Map<String, String> getPlayUrl(Long id) {
        DeviceInfo device = deviceInfoDao.getById(id);
        if (device == null) {
            throw ServiceException.of("设备不存在");
        }
        if (StrUtil.isBlank(device.getDeviceId())) {
            throw ServiceException.of("设备未配置接入编码，无法播放");
        }
        if (!Integer.valueOf(1).equals(device.getOnlineStatus())) {
            throw ServiceException.of("设备离线，无法播放");
        }
        R<Object> playResponse = tyDeviceMediaPlayService.queryMediaPlay(device.getDeviceId(), device.getMemberKey());
        if (playResponse == null || playResponse.getData() == null) {
            throw ServiceException.of("获取播放地址失败：视频云接口返回空");
        }
        JSONObject playData = JSONUtil.parseObj(JSONUtil.toJsonStr(playResponse.getData()));
        String code = playData.getStr("code");
        String flvUrl = playData.getStr("flvuri");
        String remark = playData.getStr("remark");
        if (!VIDEO_CLOUD_SUCCESS.equals(code) || StrUtil.isBlank(flvUrl)) {
            throw ServiceException.of("获取播放地址失败：" + (StrUtil.isBlank(remark) ? "视频云返回异常" : remark));
        }
        Map<String, String> urls = new LinkedHashMap<>();
        urls.put("flvUrl", flvUrl);
        urls.put("rtmpUrl", playData.getStr("rtmpuri"));
        urls.put("rtspUrl", playData.getStr("rtspuri"));
        return urls;
    }

    /**
     * 批量启用/禁用设备（4.1 批量操作）
     */
    @Override
    public int batchChangeStatus(List<Long> ids, Integer deviceStatus) {
        if (CollUtil.isEmpty(ids)) {
            throw ServiceException.of("设备ID集合不能为空");
        }
        if (deviceStatus == null || (deviceStatus != 0 && deviceStatus != 1)) {
            throw ServiceException.of("设备状态取值不合法");
        }
        PlusLambdaQuery<DeviceInfo> wrapper = PlusLambdaQuery.of();
        wrapper.in(DeviceInfo::getId, ids);
        DeviceInfo update = new DeviceInfo();
        update.setDeviceStatus(deviceStatus);
        return deviceInfoDao.update(update, wrapper);
    }

    /**
     * 校验当前系统租户和视频云租户下的设备编码唯一性。
     *
     * @param entity 待保存设备
     */
    private void checkDeviceCode(DeviceInfo entity) {
        if (deviceInfoDao.existsByMemberKeyAndDeviceId(entity.getMemberKey(), entity.getDeviceId(), entity.getId())) {
            throw ServiceException.of("设备编码已存在: " + entity.getDeviceId());
        }
    }

    /**
     * 调用视频云设备信息查询接口并转换为本地设备实体。
     *
     * @param memberKey 视频云租户唯一识别码
     * @param deviceId  设备编码
     * @return 视频云返回的完整设备信息
     * @throws ServiceException 接口失败、返回格式异常或未查询到设备时抛出
     */
    private DeviceInfo queryDeviceInfo(String memberKey, String deviceId) {
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("memberkey", memberKey);
        parameters.put("deviceids", deviceId);
        parameters.put("resulttype", 0);
        parameters.put("pagesize", 1);
        parameters.put("pagenum", 1);

        JSONObject requestBody = new JSONObject();
        requestBody.set("parmdata", parameters);
        requestBody.set("sign", Md5Utils.generatorSign(JSONUtil.toJsonStr(parameters)));

        String url = deviceUrl + UrlConstants.DEVICE_INFO_URL + appKey;
        try (HttpResponse response = HttpRequest.post(url)
            .contentType("application/json;charset=UTF-8")
            .timeout(DEVICE_QUERY_TIMEOUT_MILLIS)
            .body(requestBody.toString())
            .execute()) {
            if (!response.isOk()) {
                throw ServiceException.of("设备信息查询接口请求失败，HTTP状态码: " + response.getStatus());
            }
            JSONObject responseBody = JSONUtil.parseObj(response.body());
            if (!VIDEO_CLOUD_SUCCESS.equals(responseBody.getStr("code"))) {
                throw ServiceException.of("设备信息查询失败: " + responseBody.getStr("msg", "未知错误"));
            }
            JSONObject deviceData = findDeviceData(responseBody.get("result"), deviceId);
            if (deviceData == null) {
                throw ServiceException.of("视频云未查询到设备: " + deviceId);
            }
            return convertDevice(memberKey, deviceId, deviceData);
        } catch (ServiceException e) {
            // 业务异常原样上抛，但必须留痕：否则接口 500 时只能看到前端一句话，定位不到是哪一步判定失败
            log.warn("查询视频云设备信息返回业务失败，deviceId: {}", deviceId, e);
            throw e;
        } catch (Exception e) {
            // ServiceException.of 生成的异常不带 cause，这里补一次带原始堆栈的日志，避免异常链断在这里
            log.error("查询视频云设备信息失败，deviceId: {}", deviceId, e);
            throw ServiceException.of("设备信息查询接口调用异常: " + e.getMessage());
        }
    }

    /**
     * 从分页或列表响应中查找指定设备。
     *
     * @param result   视频云返回的result节点
     * @param deviceId 设备编码
     * @return 匹配设备的外层对象，未找到时返回null
     */
    private JSONObject findDeviceData(Object result, String deviceId) {
        JSONArray devices;
        if (result instanceof JSONArray resultArray) {
            devices = resultArray;
        } else if (result instanceof JSONObject resultObject) {
            devices = resultObject.getJSONArray("list");
        } else {
            return null;
        }
        if (devices == null) {
            return null;
        }
        for (Object item : devices) {
            JSONObject device = JSONUtil.parseObj(item);
            JSONObject detail = getDeviceDetail(device);
            if (detail != null && deviceId.equals(detail.getStr("deviceid"))) {
                return device;
            }
        }
        return null;
    }

    /**
     * 将视频云不同设备类型的嵌套结构统一映射为本地实体。
     *
     * @param memberKey 视频云租户唯一识别码
     * @param deviceId  用户提交的设备编码
     * @param device    视频云设备外层对象
     * @return 本地设备实体
     */
    private DeviceInfo convertDevice(String memberKey, String deviceId, JSONObject device) {
        JSONObject detail = getDeviceDetail(device);
        if (detail == null) {
            throw ServiceException.of("视频云返回的设备信息格式不正确");
        }

        DeviceInfo entity = new DeviceInfo();
        entity.setMemberKey(memberKey);
        entity.setDeviceId(detail.getStr("deviceid", deviceId));
        entity.setDeviceName(detail.getStr("devicename", entity.getDeviceId()));
        entity.setDeviceType(device.getInt("devicetype"));
        entity.setOnlineStatus(detail.getInt("online", 0));
        entity.setDeviceStatus(detail.getInt("status", 0));
        entity.setAreaCode(firstNotBlank(detail, "areacode", "districtcode"));
        entity.setAddress(detail.getStr("address"));
        entity.setLongitude(getBigDecimal(detail, "longitude"));
        entity.setLatitude(getBigDecimal(detail, "latitude"));
        entity.setDeviceModel(firstNotBlank(detail, "devicemodel", "modelSequence"));
        entity.setFactoryCode(firstNotBlank(detail, "factorycode", "deviceManufacturer"));
        entity.setFactoryName(firstNotBlank(detail, "factoryname", "Factoryname", "factoryName"));
        entity.setRemark(detail.getStr("memo"));
        return entity;
    }

    /**
     * 根据设备类型取得实际设备详情节点。
     *
     * @param device 视频云设备外层对象
     * @return IPC、NVR或Smart详情
     */
    private JSONObject getDeviceDetail(JSONObject device) {
        Integer deviceType = device.getInt("devicetype");
        if (deviceType == null) {
            return null;
        }
        return switch (deviceType) {
            case 0, 5 -> device.getJSONObject("ipc");
            case 1 -> device.getJSONObject("smart");
            case 4 -> device.getJSONObject("nvr");
            default -> null;
        };
    }

    /**
     * 按优先顺序取得第一个非空字符串字段。
     *
     * @param object JSON对象
     * @param keys   候选字段名
     * @return 第一个非空字段值，全部为空时返回null
     */
    private String firstNotBlank(JSONObject object, String... keys) {
        for (String key : keys) {
            String value = object.getStr(key);
            if (StrUtil.isNotBlank(value)) {
                return value;
            }
        }
        return null;
    }

    /**
     * 安全读取小数值，兼容数字和字符串两种返回格式。
     *
     * @param object JSON对象
     * @param key    字段名
     * @return 小数值，字段为空时返回null
     */
    private BigDecimal getBigDecimal(JSONObject object, String key) {
        Object value = object.get(key);
        if (value == null || StrUtil.isBlank(String.valueOf(value))) {
            return null;
        }
        try {
            return new BigDecimal(String.valueOf(value));
        } catch (NumberFormatException e) {
            log.warn("视频云设备字段不是有效数字，字段: {}，值: {}", key, value, e);
            return null;
        }
    }
}
