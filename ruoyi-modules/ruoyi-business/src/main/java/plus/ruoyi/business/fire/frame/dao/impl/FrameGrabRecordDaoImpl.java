package plus.ruoyi.business.fire.frame.dao.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.stereotype.Repository;
import plus.ruoyi.business.fire.frame.dao.IFrameGrabRecordDao;
import plus.ruoyi.business.fire.frame.domain.FrameGrabRecord;
import plus.ruoyi.business.fire.frame.domain.FrameGrabRecordBo;
import plus.ruoyi.business.fire.frame.mapper.FrameGrabRecordMapper;
import plus.ruoyi.common.core.utils.StringUtils;
import plus.ruoyi.common.mybatis.core.dao.impl.BaseDaoImpl;
import plus.ruoyi.common.mybatis.core.query.PlusLambdaQuery;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 视频抽帧记录数据访问实现
 *
 * @author fire
 */
@Repository
public class FrameGrabRecordDaoImpl extends BaseDaoImpl<FrameGrabRecordMapper, FrameGrabRecord> implements IFrameGrabRecordDao {

    /**
     * 构建查询条件
     *
     * @param bo 查询参数
     * @return 查询条件
     */
    @Override
    public PlusLambdaQuery<FrameGrabRecord> buildQueryWrapper(FrameGrabRecordBo bo) {
        Map<String, Object> params = bo.getParams();
        PlusLambdaQuery<FrameGrabRecord> lqw = PlusLambdaQuery.of();

        lqw.eq(FrameGrabRecord::getId, bo.getId());
        lqw.eq(FrameGrabRecord::getDeviceCode, bo.getDeviceCode());
        lqw.eq(FrameGrabRecord::getSuccess, bo.getSuccess());
        lqw.eq(FrameGrabRecord::getAiHasAlarm, bo.getAiHasAlarm());
        lqw.eq(FrameGrabRecord::getAiAlarmType, bo.getAiAlarmType());
        lqw.eq(FrameGrabRecord::getAiSuccess, bo.getAiSuccess());
        lqw.between(FrameGrabRecord::getGrabTime, params.get("beginGrabTime"), params.get("endGrabTime"));

        // 模糊搜索
        String searchValue = bo.getSearchValue();
        if (StringUtils.isNotBlank(searchValue)) {
            lqw.and(w -> w
                .likeCast(FrameGrabRecord::getId, searchValue)
                .or().like(FrameGrabRecord::getDeviceCode, searchValue)
                .or().like(FrameGrabRecord::getStreamUrl, searchValue)
                .or().like(FrameGrabRecord::getErrorMessage, searchValue)
            );
        }
        return lqw;
    }

    @Override
    public List<FrameGrabRecord> listByTaskNo(String taskNo) {
        if (StringUtils.isBlank(taskNo)) {
            return List.of();
        }
        PlusLambdaQuery<FrameGrabRecord> lqw = PlusLambdaQuery.of();
        lqw.eq(FrameGrabRecord::getTaskNo, taskNo);
        lqw.orderByAsc(FrameGrabRecord::getFrameNo);
        return list(lqw);
    }

    /**
     * 按任务号聚合帧图片来源数量（策略抽帧详情的「图片来源」列）
     * <p>
     * 复用事实由采集端写帧记录，这里只做库端聚合：task_no × reuse_hit 计数。
     *
     */
    @Override
    public Map<String, Map<Integer, Long>> reuseSourceCountsByTaskNos(Collection<String> taskNos) {
        if (taskNos == null || taskNos.isEmpty()) {
            return Map.of();
        }
        QueryWrapper<FrameGrabRecord> qw = new QueryWrapper<>();
        qw.select("task_no", "reuse_hit", "count(*) as total")
            .in("task_no", taskNos)
            .groupBy("task_no", "reuse_hit");
        List<Map<String, Object>> rows = baseMapper.selectMaps(qw);
        if (rows == null || rows.isEmpty()) {
            return Map.of();
        }
        Map<String, Map<Integer, Long>> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Object taskNoObj = row.get("task_no");
            Object hitObj = row.get("reuse_hit");
            Object totalObj = row.get("total");
            if (taskNoObj == null || hitObj == null || totalObj == null) {
                continue;
            }
            result.computeIfAbsent(String.valueOf(taskNoObj), key -> new HashMap<>())
                .put(Integer.valueOf(String.valueOf(hitObj)), Long.valueOf(String.valueOf(totalObj)));
        }
        return result;
    }
}