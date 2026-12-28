package plus.ruoyi.business.framestrategy.dao.impl;

import org.springframework.stereotype.Repository;
import plus.ruoyi.business.framestrategy.dao.IFrameTaskDao;
import plus.ruoyi.business.framestrategy.domain.FrameTask;
import plus.ruoyi.business.framestrategy.domain.bo.FrameTaskQuery;
import plus.ruoyi.business.framestrategy.enums.FrameTaskStatusEnum;
import plus.ruoyi.business.framestrategy.mapper.FrameTaskMapper;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.HashMap;
import java.util.Map;
import java.util.Date;
import java.util.List;

/**
 * 抽帧任务数据访问实现
 *
 */
@Repository
public class FrameTaskDaoImpl extends BaseDaoImpl<FrameTaskMapper, FrameTask> implements IFrameTaskDao {

    /** 任务号里序号部分的长度（FT + yyyyMMdd + 6 位） */
    private static final int TASK_NO_SEQ_LENGTH = 6;

    @Override
    public PlusLambdaQuery<FrameTask> buildQueryWrapper(FrameTaskQuery query) {
        PlusLambdaQuery<FrameTask> lqw = PlusLambdaQuery.of();
        // 归属按生成时刻快照：strategyId 是任务生成时固化的字段，不随策略后续修改漂移
        lqw.eq(FrameTask::getStrategyId, query.getStrategyId());
        lqw.eq(FrameTask::getRoundNo, query.getRoundNo());
        lqw.like(FrameTask::getTaskNo, query.getTaskNo());
        lqw.like(FrameTask::getDeviceCode, query.getDeviceCode());
        lqw.like(FrameTask::getDeviceName, query.getDeviceName());
        lqw.eq(FrameTask::getTaskType, query.getTaskType());
        lqw.eq(FrameTask::getStatus, query.getStatus());
        lqw.eq(FrameTask::getSkipReason, query.getSkipReason());
        // 时间范围直连字段：前端把 beginTime/endTime 拼成 'yyyy-MM-dd HH:mm:ss'，不走 params
        lqw.between(FrameTask::getCreateTime, query.getBeginTime(), query.getEndTime());

        String searchValue = query.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.and(w -> w
                .like(FrameTask::getTaskNo, searchValue)
                .or().like(FrameTask::getDeviceCode, searchValue)
                .or().like(FrameTask::getDeviceName, searchValue)
                .or().like(FrameTask::getStrategyName, searchValue)
            );
        }
        lqw.orderByDesc(FrameTask::getCreateTime);
        return lqw;
    }

    @Override
    public FrameTask getUnfinishedByDevice(Long deviceId, Date createdAfter) {
        PlusLambdaQuery<FrameTask> lqw = PlusLambdaQuery.of();
        lqw.eq(FrameTask::getDeviceId, deviceId);
        lqw.in(FrameTask::getStatus, List.of(
            FrameTaskStatusEnum.GENERATED.getCode(),
            FrameTaskStatusEnum.DELIVERED.getCode(),
            FrameTaskStatusEnum.RUNNING.getCode()));
        lqw.ge(FrameTask::getCreateTime, createdAfter);
        lqw.orderByDesc(FrameTask::getId);
        return getOne(lqw, false);
    }

    @Override
    public FrameTask getByTaskNo(String taskNo) {
        PlusLambdaQuery<FrameTask> lqw = PlusLambdaQuery.of();
        lqw.eq(FrameTask::getTaskNo, taskNo);
        return getOne(lqw, false);
    }

    @Override
    public List<FrameTask> listByRound(String roundNo) {
        PlusLambdaQuery<FrameTask> lqw = PlusLambdaQuery.of();
        lqw.eq(FrameTask::getRoundNo, roundNo);
        return list(lqw);
    }

    @Override
    public int maxSeqOfDay(String taskNoPrefix) {
        PlusLambdaQuery<FrameTask> lqw = PlusLambdaQuery.of();
        lqw.likeRight(FrameTask::getTaskNo, taskNoPrefix);
        // 任务号定长（FT + 8 位日期 + 6 位序号），字符串倒序即序号倒序；只取一行，别把当天任务全查出来
        lqw.orderByDesc(FrameTask::getTaskNo);
        lqw.last("limit 1");
        FrameTask last = getOne(lqw, false);
        if (last == null || StringUtils.isBlank(last.getTaskNo())) {
            return 0;
        }
        String taskNo = last.getTaskNo();
        String seqPart = taskNo.substring(Math.max(0, taskNo.length() - TASK_NO_SEQ_LENGTH));
        try {
            return Integer.parseInt(seqPart);
        } catch (NumberFormatException e) {
            // 之前这里静默返回 0：序号从 1 重新开始，撞上当天已存在的任务号，
            // 要么被唯一索引拒绝、要么整轮调度失败，现场只看到「重复」，看不到根因。
            // 任务号是程序自己拼的，出现非数字尾只可能是脏数据，必须带着任务号抛出去
            throw new IllegalStateException("当天最后一条抽帧任务号不符合『前缀+8位日期+6位序号』格式：" + taskNo, e);
        }
    }

    @Override
    public int deleteBefore(Date before) {
        // 物理删除：任务明细是运行数据，保留天数到期就该消失，占空间没有历史价值
        PlusLambdaQuery<FrameTask> lqw = PlusLambdaQuery.of();
        lqw.lt(FrameTask::getCreateTime, before);
        return baseMapper.delete(lqw);
    }

    @Override
    public long countUnfinishedByNode(Long nodeId) {
        if (nodeId == null) {
            // 没有节点主键的任务（尚未被节点认领）不属于任何节点，不能拦住任何节点的删除
            return 0L;
        }
        PlusLambdaQuery<FrameTask> lqw = PlusLambdaQuery.of();
        lqw.eq(FrameTask::getNodeId, nodeId);
        lqw.in(FrameTask::getStatus, List.of(
            FrameTaskStatusEnum.GENERATED.getCode(),
            FrameTaskStatusEnum.DELIVERED.getCode(),
            FrameTaskStatusEnum.RUNNING.getCode()));
        return count(lqw);
    }

    @Override
    public Map<Integer, Long> countByStatusOfStrategy(Long strategyId) {
        if (strategyId == null) {
            return Map.of();
        }
        QueryWrapper<FrameTask> qw = new QueryWrapper<>();
        qw.select("status", "count(*) as total")
            .eq("strategy_id", strategyId)
            .groupBy("status");
        List<Map<String, Object>> rows = baseMapper.selectMaps(qw);
        if (rows == null || rows.isEmpty()) {
            return Map.of();
        }
        Map<Integer, Long> counts = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Object statusObj = row.get("status");
            Object totalObj = row.get("total");
            if (statusObj != null && totalObj != null) {
                counts.put(Integer.valueOf(String.valueOf(statusObj)), Long.valueOf(String.valueOf(totalObj)));
            }
        }
        return Map.copyOf(counts);
    }
}