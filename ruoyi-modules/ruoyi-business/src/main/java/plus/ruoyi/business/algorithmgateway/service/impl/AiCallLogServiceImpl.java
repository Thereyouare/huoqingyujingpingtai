package plus.ruoyi.business.algorithmgateway.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import plus.ruoyi.business.algorithmgateway.dao.IAiCallLogDao;
import plus.ruoyi.business.algorithmgateway.domain.AiCallLog;
import plus.ruoyi.business.algorithmgateway.domain.bo.AiCallLogBo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiCallLogVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiCallStatisticsVo;
import plus.ruoyi.business.algorithmgateway.domain.vo.AiFailReasonStatVo;
import plus.ruoyi.business.algorithmgateway.enums.AiFailReasonEnum;
import plus.ruoyi.business.algorithmgateway.mapper.AiCallLogMapper;
import plus.ruoyi.business.algorithmgateway.service.IAiCallLogService;
import plus.ruoyi.common.core.enums.DateTimeFormat;
import plus.ruoyi.common.core.exception.ServiceException;
import plus.ruoyi.common.core.utils.DateUtils;
import plus.ruoyi.common.core.utils.MapstructUtils;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;
import plus.ruoyi.common.redis.utils.RedisUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI调用日志服务实现
 * <p>
 * 每次识别请求执行端都会写一条调用记录，这个类负责把它存下来并对外提供「调了多少次、
 * 成了多少次、认出多少告警、慢在哪、失败原因是什么」。明细走分页，统计走 SQL 聚合。
 * <p>
 * 写日志是旁路：记录写入失败只打日志，不影响识别主流程。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiCallLogServiceImpl implements IAiCallLogService {

    /** 调用编号前缀：AI + yyyyMMdd + 4位序号 */
    private static final String CALL_NO_PREFIX = "AI";

    /** 调用编号自增序列 Redis key 前缀 */
    private static final String CALL_NO_KEY_PREFIX = "algorithmgateway:ai:call:no:";

    /** 调用编号序号补零位数 */
    private static final int CALL_NO_SEQ_WIDTH = 4;

    /** 一天的毫秒数 */
    private static final long DAY_MILLIS = 24L * 60L * 60L * 1000L;

    /** 一小时的毫秒数 */
    private static final long HOUR_MILLIS = 60L * 60L * 1000L;

    private final IAiCallLogDao aiCallLogDao;

    /**
     * 统计用的 Mapper：聚合放在 SQL 里做，不经过 DAO 的 buildQueryWrapper（统计没有页面查询条件）
     */
    private final AiCallLogMapper aiCallLogMapper;


    /**
     * 根据ID查询
     *
     * @param id 调用记录主键
     * @return 调用记录视图，附带设备名称与失败原因中文名
     * @throws ServiceException 记录不存在时抛出
     */
    @Override
    public AiCallLogVo get(Long id) {
        AiCallLog entity = aiCallLogDao.getById(id);
        if (entity == null) {
            throw ServiceException.of("调用记录不存在");
        }
        AiCallLogVo vo = MapstructUtils.convert(entity, AiCallLogVo.class);
        fillDerived(vo);
        return vo;
    }

    /**
     * 分页查询
     * <p>
     * 按主键倒序，最新的调用排在最前，排障时最先看到的就是刚刚发生的那次。
     *
     * @param bo        查询参数
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    @Override
    public PageResult<AiCallLogVo> page(AiCallLogBo bo, PageQuery pageQuery) {
        PlusLambdaQuery<AiCallLog> wrapper = aiCallLogDao.buildQueryWrapper(bo);
        wrapper.orderByDesc(AiCallLog::getId);
        PageResult<AiCallLog> entityPage = aiCallLogDao.page(wrapper, pageQuery);
        PageResult<AiCallLogVo> voPage = entityPage.convert(AiCallLogVo.class);
        voPage.getRecords().forEach(this::fillDerived);
        return voPage;
    }

    /**
     * 写入调用记录
     * <p>
     * 日志写入本身绝不能成为识别链路的失败点：任何异常都吞掉并记 error。
     * 调用编号与创建时间缺省时由这里补齐，调用方不必关心。
     *
     * @param logEntity 调用记录，可为空
     * @return 新记录主键；入参为空或写入失败时返回 null
     */
    @Override
    public Long record(AiCallLog logEntity) {
        if (logEntity == null) {
            return null;
        }
        try {
            if (StringUtils.isBlank(logEntity.getCallNo())) {
                logEntity.setCallNo(generateCallNo());
            }
            if (logEntity.getCreateTime() == null) {
                logEntity.setCreateTime(DateUtils.getNowDate());
            }
            aiCallLogDao.insert(logEntity);
            return logEntity.getId();
        } catch (Exception e) {
            log.error("AI调用日志写入失败", e);
            return null;
        }
    }

    /**
     * 批量删除
     * <p>
     * 手工清理用，删的是日志本身，不影响算法结果与告警。
     *
     * @param ids 调用记录主键集合
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchDelete(Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw ServiceException.of("ID集合不能为空");
        }
        return aiCallLogDao.deleteByIds(ids);
    }

    /**
     * 调用统计（指定时间窗口）
     * <p>
     * 窗口是「最近 N 小时」的滑动区间，不是自然日；成功率与平均耗时都在这里算好并保留两位/一位小数，
     * 页面直接展示。一次调用都没有时成功率按 100% 计，避免首页出现刺眼的 0%。
     *
     * @param hours 统计窗口小时数
     * @return 统计结果
     */
    @Override
    public AiCallStatisticsVo getStatistics(int hours) {
        Date now = DateUtils.getNowDate();
        Date beginTime = new Date(now.getTime() - hours * HOUR_MILLIS);

        // 在库里聚合：调用记录不设留存期，全量 select 再遍历会让统计接口随数据量线性变慢
        Map<String, Object> row = aiCallLogMapper.selectStatistics(beginTime, now);
        long total = toLong(row == null ? null : row.get("total_count"));
        long success = toLong(row == null ? null : row.get("success_count"));
        long alarm = toLong(row == null ? null : row.get("alarm_count"));
        double avgCost = toDouble(row == null ? null : row.get("avg_cost_time"));

        AiCallStatisticsVo vo = new AiCallStatisticsVo();
        vo.setHours(hours);
        vo.setTotalCount(total);
        vo.setSuccessCount(success);
        vo.setFailCount(total - success);
        vo.setAlarmCount(alarm);
        vo.setSuccessRate(total == 0 ? 100.0 : Math.round(success * 10000.0 / total) / 100.0);
        vo.setAvgCostTime(Math.round(avgCost * 10.0) / 10.0);
        return vo;
    }

    /**
     * 按天统计（最近几天）
     * <p>
     * 趋势图数据：只回传有调用的那些天，没有调用的日期由前端补零。
     *
     * @param days 统计天数
     * @return 每天一行，键为 date / totalCount / successCount
     */
    @Override
    public List<Map<String, Object>> getDailyStatistics(int days) {
        Date now = DateUtils.getNowDate();
        Date beginTime = new Date(now.getTime() - days * DAY_MILLIS);

        List<Map<String, Object>> rows = aiCallLogMapper.selectDailyStatistics(beginTime, now);
        List<Map<String, Object>> result = new ArrayList<>();
        if (rows == null) {
            return result;
        }
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new HashMap<>(4);
            // 趋势图前端按 date/totalCount/successCount 三个键取值，这里只在服务端换键名
            item.put("date", row.get("day") == null ? "" : String.valueOf(row.get("day")));
            item.put("totalCount", toLong(row.get("total_count")));
            item.put("successCount", toLong(row.get("success_count")));
            result.add(item);
        }
        return result;
    }

    /**
     * 失败原因分布统计
     * <p>
     * 分母是窗口内的失败次数，各条占比相加为 100%；未落原因的失败归入「其他异常」。
     *
     * @param hours 统计窗口小时数
     * @return 按原因聚合的失败分布，按首次出现顺序排列
     */
    @Override
    public List<AiFailReasonStatVo> getFailReasonStatistics(int hours) {
        Date now = DateUtils.getNowDate();
        Date beginTime = new Date(now.getTime() - hours * HOUR_MILLIS);

        // 失败原因在库里 group by：只回传「原因 + 条数」，不把失败明细拉进内存
        List<Map<String, Object>> rows = aiCallLogMapper.selectFailReasonStatistics(beginTime, now);
        List<AiFailReasonStatVo> result = new ArrayList<>();
        if (rows == null || rows.isEmpty()) {
            return result;
        }
        long failTotal = 0L;
        Map<String, Long> counter = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            String reason = row.get("fail_reason") == null ? "" : String.valueOf(row.get("fail_reason"));
            long count = toLong(row.get("total_count"));
            // 失败但没落原因的归入「其他异常」，避免统计里出现空白分类
            String key = StringUtils.isBlank(reason) ? AiFailReasonEnum.OTHER_ERROR.getCode() : reason;
            counter.merge(key, count, Long::sum);
            failTotal += count;
        }
        for (Map.Entry<String, Long> entry : counter.entrySet()) {
            AiFailReasonStatVo vo = new AiFailReasonStatVo();
            vo.setFailReason(entry.getKey());
            vo.setFailReasonName(AiFailReasonEnum.labelOf(entry.getKey()));
            vo.setCount(entry.getValue());
            vo.setRatio(failTotal == 0 ? 0.0 : Math.round(entry.getValue() * 10000.0 / failTotal) / 100.0);
            result.add(vo);
        }
        return result;
    }

    /**
     * 统计结果里的 BigInt 在不同驱动下可能是 Long/BigInteger/字符串，统一转 long
     *
     * @param value 数据库返回值
     * @return 数值，空值按 0
     */
    private long toLong(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(String.valueOf(value).trim());
    }

    /**
     * 统计结果里的平均值在不同驱动下可能是 BigDecimal/Double/字符串，统一转 double
     *
     * @param value 数据库返回值
     * @return 数值，空值按 0
     */
    private double toDouble(Object value) {
        if (value == null) {
            return 0.0;
        }
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        return Double.parseDouble(String.valueOf(value).trim());
    }

    /**
     * 生成调用编号：AI + yyyyMMdd + 4位自增序号
     * <p>
     * 序号按天递增，同一天内不会重复；4 位对单日调用量足够，超出后编号自然变长不截断。
     *
     * @return 调用编号
     */
    private String generateCallNo() {
        String datePart = DateUtils.parseDateToStr(DateTimeFormat.DATE_COMPACT, DateUtils.getNowDate());
        long seq = RedisUtils.incrAtomicValue(CALL_NO_KEY_PREFIX + datePart);
        return CALL_NO_PREFIX + datePart + StrUtil.padPre(String.valueOf(seq), CALL_NO_SEQ_WIDTH, '0');
    }

    /**
     * 填充派生字段：设备名称取通道名称冗余、失败原因中文名
     * <p>
     * 两个字段都是从库里取的编码翻译成中文，只用于展示，不落库。
     *
     * @param vo 待填充的视图，方法内直接改写
     */
    private void fillDerived(AiCallLogVo vo) {
        if (vo == null) {
            return;
        }
        vo.setDeviceName(vo.getChannelName());
        vo.setFailReasonName(AiFailReasonEnum.labelOf(vo.getFailReason()));
    }
}
