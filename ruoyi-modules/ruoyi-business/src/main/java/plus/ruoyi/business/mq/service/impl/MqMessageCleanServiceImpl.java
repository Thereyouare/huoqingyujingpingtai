package plus.ruoyi.business.mq.service.impl;

import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import plus.ruoyi.business.mq.dao.IMqMessageDao;
import plus.ruoyi.business.mq.dao.IMqPipelineDao;
import plus.ruoyi.business.mq.domain.MqPipeline;
import plus.ruoyi.business.mq.service.IMqMessageCleanService;
import plus.ruoyi.common.core.utils.DateUtils;

import java.util.Date;
import java.util.List;

/**
 * 消息清理服务实现。
 * <p>
 * 清理范围只含终态消息：待消费/消费中/待重试的消息一旦删掉，消费方按队列里的 id 回查就查不到报文了。
 * 保留天数读管道配置，每个管道可以有不同的留存口径。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MqMessageCleanServiceImpl implements IMqMessageCleanService {

    /** 一天的毫秒数 */
    private static final long MILLIS_PER_DAY = 24L * 60L * 60L * 1000L;

    private final IMqPipelineDao mqPipelineDao;
    private final IMqMessageDao mqMessageDao;

    /**
     * 清理全部管道下超过各自保留天数的终态消息
     * <p>
     * 逐管道执行，未配置保留天数（为空或 ≤0）的管道直接跳过并记 warn——
     * 宁可留着消息，也不在代码里兜一个默认天数把现场数据删掉。
     *
     * @return 本轮清理的条数
     */
    @Override
    public int cleanExpired() {
        List<MqPipeline> pipelines = mqPipelineDao.listAll();
        if (CollUtil.isEmpty(pipelines)) {
            return 0;
        }
        Date now = DateUtils.getNowDate();
        int cleaned = 0;
        for (MqPipeline pipeline : pipelines) {
            Integer keepDays = pipeline.getMessageKeepDays();
            if (keepDays == null || keepDays <= 0) {
                // 保留天数是管道配置项，缺配置就不清，绝不在代码里兜一个默认天数
                log.warn("管道「{}」未配置消息保留天数，跳过清理", pipeline.getPipelineName());
                continue;
            }
            Date before = new Date(now.getTime() - keepDays * MILLIS_PER_DAY);
            int rows = mqMessageDao.deleteExpiredFinal(pipeline.getId(), before);
            if (rows > 0) {
                log.info("管道「{}」清理超期终态消息 {} 条（保留 {} 天）", pipeline.getPipelineName(), rows, keepDays);
            }
            cleaned += rows;
        }
        return cleaned;
    }
}
