package plus.ruoyi.business.api.common;

import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import plus.ruoyi.business.common.domain.vo.WorkbenchVo;
import plus.ruoyi.business.common.service.IWorkbenchService;
import plus.ruoyi.common.core.domain.R;

/**
 * 工作台看板接口
 *
 * @author 抓蛙师
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/common/base/workbench")
public class WorkbenchController {

    /** 工作台看板服务 */
    private final IWorkbenchService workbenchService;

    /**
     * 获取工作台看板数据
     *
     * @return 看板数据
     */
    @GetMapping("/getData")
    public R<WorkbenchVo> getData() {
        return R.ok(workbenchService.getWorkbenchData());
    }
}
