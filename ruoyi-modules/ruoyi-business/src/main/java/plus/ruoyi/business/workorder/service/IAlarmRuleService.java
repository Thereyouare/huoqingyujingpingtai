package plus.ruoyi.business.workorder.service;

import plus.ruoyi.business.workorder.domain.AlarmRule;
import plus.ruoyi.business.workorder.domain.bo.AlarmRuleBo;
import plus.ruoyi.business.workorder.domain.vo.AlarmRuleVo;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;

import java.util.Collection;
import java.util.List;

/**
 * 告警规则服务接口
 * <p>
 * 规则的核心约束：一条规则独占一个「算法 + 识别结果编码」组合。
 * 这样抽帧服务把识别结果推过来时，直接用这两个字段就能查出唯一规则，
 * 不需要遍历规则、也不需要再判断设备分组。
 *
 */
public interface IAlarmRuleService {

    /**
     * 根据ID查询
     *
     * @param id 主键ID
     * @return 视图对象
     */
    AlarmRuleVo get(Long id);

    /**
     * 分页查询
     *
     * @param bo        查询参数
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    PageResult<AlarmRuleVo> page(AlarmRuleBo bo, PageQuery pageQuery);

    /**
     * 新增
     *
     * @param bo 业务对象
     * @return 主键ID
     */
    Long add(AlarmRuleBo bo);

    /**
     * 修改
     *
     * @param bo 业务对象
     * @return 影响行数
     */
    int update(AlarmRuleBo bo);

    /**
     * 批量删除
     *
     * @param ids ID集合
     * @return 影响行数
     */
    int batchDelete(Collection<Long> ids);

    /**
     * 查询所有启用状态的规则实体
     *
     * @return 启用的规则列表
     */
    List<AlarmRule> listEnabled();

    /**
     * 查询某算法下已被其他规则占用的识别结果编码
     * <p>
     * 识别结果目录表尚未落地，暂时返回「已占用清单」，
     * 前端拿到算法结果目录后自行排除，剩下的即可选项。
     *
     * @param algoId        识别算法ID
     * @param excludeRuleId 排除的规则ID（修改时传自身ID）
     * @return 已被占用的识别结果编码列表
     */
    List<String> listOccupiedResults(Long algoId, Long excludeRuleId);

    /**
     * 查询占用指定「算法 + 识别结果」的规则
     * <p>
     * 给保存前做友好提示用，避免直接撞库层唯一索引抛出一句看不懂的 SQL 异常。
     *
     * @param algoId        识别算法ID
     * @param alarmType     识别结果编码
     * @param excludeRuleId 排除的规则ID（修改时传自身ID）
     * @return 占用该组合的规则，没有占用返回 null
     */
    AlarmRuleVo getResultOccupant(Long algoId, String alarmType, Long excludeRuleId);

    /**
     * 修改规则启用状态
     *
     * @param id     规则ID
     * @param status 目标状态，见 EnableStatusEnum
     * @return 影响行数
     */
    int updateStatus(Long id, String status);
}
