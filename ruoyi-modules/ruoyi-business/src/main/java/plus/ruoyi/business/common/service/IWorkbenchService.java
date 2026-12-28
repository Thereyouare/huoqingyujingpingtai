package plus.ruoyi.business.common.service;

import plus.ruoyi.business.common.domain.vo.WorkbenchVo;

/**
 * 工作台看板服务接口
 *
 * @author 抓蛙师
 * @date 2026-09-14
 */
public interface IWorkbenchService {

    /**
     * 获取工作台看板数据
     *
     * @return 看板数据（指标卡 + 3类图表 + 2类待办 + 超时提醒数）
     */
    WorkbenchVo getWorkbenchData();
}
