package plus.ruoyi.business.nodemanage.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaIgnore;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import plus.ruoyi.business.nodemanage.domain.bo.FrameNodeBo;
import plus.ruoyi.business.nodemanage.domain.bo.NodeGroupBo;
import plus.ruoyi.business.nodemanage.domain.bo.NodeHeartbeatBo;
import plus.ruoyi.business.nodemanage.domain.vo.FrameNodeVo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeDetailVo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeGroupVo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeHeartbeatResultVo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeMetricVo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeStatVo;
import plus.ruoyi.business.nodemanage.domain.vo.NodeTopicOptionVo;
import plus.ruoyi.business.nodemanage.service.IFrameNodeService;
import plus.ruoyi.business.nodemanage.service.INodeMetricService;
import plus.ruoyi.business.nodemanage.service.INodeTopicSubService;
import plus.ruoyi.common.core.domain.R;
import plus.ruoyi.common.core.dict.DictOperType;
import plus.ruoyi.common.core.validate.AddGroup;
import plus.ruoyi.common.core.validate.EditGroup;
import plus.ruoyi.common.excel.utils.ExcelUtil;
import plus.ruoyi.common.idempotent.annotation.RepeatSubmit;
import plus.ruoyi.common.log.annotation.Log;
import plus.ruoyi.common.mybatis.core.page.PageQuery;
import plus.ruoyi.common.mybatis.core.page.PageResult;
import plus.ruoyi.common.ratelimiter.annotation.RateLimiter;
import plus.ruoyi.common.ratelimiter.enums.LimitType;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 节点登记与启停
 * <p>
 * 心跳接口不走登录态（节点进程没有用户身份），因此单独用 @SaIgnore + IP 限流；
 * 其余接口都要 node:node:* 权限。停用与删除前必须迁移在途任务，这个判断在服务层做，
 * 前端不预校验，避免出现「按钮灰着但其实是能点的」。
 *
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/node/node")
public class FrameNodeController {

    private final IFrameNodeService frameNodeService;
    private final INodeMetricService nodeMetricService;
    private final INodeTopicSubService nodeTopicSubService;

    /**
     * 节点可订阅的 Topic 选项
     * <p>
     * 只列已启用的抽帧任务管道，值取实际 Kafka Topic（含前缀）：
     * 执行端拿到清单后原样订阅，手填短名会订到不存在的主题。
     *
     * @return Topic 选项列表
     */
    @SaCheckPermission("node:node:query")
    @GetMapping("/listTopicOptions")
    public R<List<NodeTopicOptionVo>> listTopicOptions() {
        return R.ok(nodeTopicSubService.listTopicOptions());
    }

    /**
     * 分页查询节点
     *
     * @param bo        查询参数
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    @SaCheckPermission("node:node:query")
    @GetMapping("/pageNodes")
    public R<PageResult<FrameNodeVo>> pageNodes(FrameNodeBo bo, PageQuery pageQuery) {
        return R.ok(frameNodeService.page(bo, pageQuery));
    }

    /**
     * 查询节点详情
     *
     * @param id 节点ID
     * @return 节点信息
     */
    @SaCheckPermission("node:node:query")
    @GetMapping("/getNode/{id}")
    public R<FrameNodeVo> getNode(@PathVariable Long id) {
        return R.ok(frameNodeService.get(id));
    }

    /**
     * 节点详情页数据（基本信息 + 订阅 + 事件 + 生效策略）
     * <p>
     * 性能采样点不在这里返回，改由 {@link #pageNodeMetrics(Long, int, PageQuery)} 分页取。
     *
     * @param id 节点ID
     * @return 详情
     */
    @SaCheckPermission("node:node:query")
    @GetMapping("/getNodeDetail/{id}")
    public R<NodeDetailVo> getNodeDetail(@PathVariable Long id) {
        return R.ok(frameNodeService.getDetail(id));
    }

    /**
     * 分页查询节点性能采样点
     * <p>
     * 30 秒一个采样点，24 小时近三千行，全量查询既慢又占内存，详情页必须分页。
     *
     * @param id        节点ID
     * @param hours     取最近多少小时，默认 24
     * @param pageQuery 分页参数（pageSize 上限 200）
     * @return 分页结果
     */
    @SaCheckPermission("node:node:query")
    @GetMapping("/pageNodeMetrics/{id}")
    public R<PageResult<NodeMetricVo>> pageNodeMetrics(@PathVariable Long id,
                                                       @RequestParam(defaultValue = "24") int hours,
                                                       PageQuery pageQuery) {
        return R.ok(nodeMetricService.pageMetrics(id, hours, pageQuery));
    }

    /**
     * 新增节点（手工登记）
     *
     * @param bo 节点信息
     * @return 新增的节点ID
     */
    @SaCheckPermission("node:node:add")
    @Log(title = "节点登记", operType = DictOperType.INSERT)
    @RepeatSubmit()
    @PostMapping("/addNode")
    public R<Long> addNode(@Validated(AddGroup.class) @RequestBody FrameNodeBo bo) {
        return R.ok(frameNodeService.add(bo));
    }

    /**
     * 修改节点
     *
     * @param bo 节点信息
     * @return 操作结果
     */
    @SaCheckPermission("node:node:update")
    @Log(title = "节点登记", operType = DictOperType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/updateNode")
    public R<Void> updateNode(@Validated(EditGroup.class) @RequestBody FrameNodeBo bo) {
        return frameNodeService.update(bo) > 0 ? R.ok() : R.fail();
    }

    /**
     * 批量删除节点
     *
     * @param ids 节点ID集合
     * @return 操作结果
     */
    @SaCheckPermission("node:node:delete")
    @Log(title = "节点登记", operType = DictOperType.DELETE)
    @DeleteMapping("/deleteNodes/{ids}")
    public R<Void> deleteNodes(@NotEmpty(message = "主键不能为空") @PathVariable Long[] ids) {
        return frameNodeService.batchDelete(List.of(ids)) > 0 ? R.ok() : R.fail();
    }

    /**
     * 启用/停用节点
     *
     * @param id           节点ID
     * @param enableStatus 1启用 0停用
     * @return 操作结果
     */
    @SaCheckPermission("node:node:update")
    @Log(title = "节点启停", operType = DictOperType.UPDATE)
    @PutMapping("/changeNodeStatus/{id}/{enableStatus}")
    public R<Void> changeNodeStatus(@PathVariable Long id, @PathVariable String enableStatus) {
        return frameNodeService.changeStatus(id, enableStatus) > 0 ? R.ok() : R.fail();
    }

    /**
     * 手动下发订阅清单
     * <p>
     * 与 {@code nodeOfflineJob} 的自动对账走同一条指令通道（H3 {@code /control/switchTopic}）：
     * 自动对账解决「配置变了没人告诉执行端」，这里解决「运维现场想立刻让它改」。
     * 传的是完整清单而不是增量——只发新增会让执行端不知道该退掉哪些。
     *
     * @param id     节点主键
     * @param topics 完整订阅清单，逗号分隔；留空表示停止订阅
     * @param reason 下发原因，记入节点事件便于回溯
     * @return 执行端是否确认收到
     */
    @SaCheckPermission("node:node:update")
    @Log(title = "节点订阅下发", operType = DictOperType.UPDATE)
    @PutMapping("/pushSubscribe/{id}")
    public R<Boolean> pushSubscribe(@PathVariable Long id,
                                    @RequestParam(value = "topics", required = false) String topics,
                                    @RequestParam(value = "reason", required = false) String reason) {
        return frameNodeService.pushSubscribe(id, topics, reason) ? R.ok(true) : R.fail("指令下发失败，请检查节点地址与 node.control.secret 配置");
    }

    /**
     * 顶部指标卡
     *
     * @return 统计结果
     */
    @SaCheckPermission("node:node:query")
    @GetMapping("/getNodeStatistics")
    public R<NodeStatVo> getNodeStatistics() {
        return R.ok(frameNodeService.getStatistics());
    }

    /**
     * 导出节点列表
     *
     * @param bo        查询参数
     * @param pageQuery 分页参数（导出时前端会传 pageSize=MAX）
     * @param response  响应
     */
    @SaCheckPermission("node:node:export")
    @Log(title = "节点登记", operType = DictOperType.EXPORT)
    @PostMapping("/exportNodes")
    public void exportNodes(FrameNodeBo bo, PageQuery pageQuery, HttpServletResponse response) {
        List<FrameNodeVo> list = frameNodeService.page(bo, pageQuery).getRecords();
        ExcelUtil.exportExcel(list, "节点列表", FrameNodeVo.class, response);
    }

    /**
     * 节点心跳上报（节点进程调用，不走登录态）
     *
     * @param bo 上报内容
     * @return 本次生效的采集配置与熔断态
     */
    @SaIgnore
    @RateLimiter(time = 1, count = 5, limitType = LimitType.IP)
    @PostMapping("/heartbeat")
    public R<NodeHeartbeatResultVo> heartbeat(@Validated @RequestBody NodeHeartbeatBo bo) {
        return R.ok(frameNodeService.heartbeat(bo));
    }

    /**
     * 节点分组树
     *
     * @return 分组列表
     */
    @SaCheckPermission("node:node:query")
    @GetMapping("/listNodeGroups")
    public R<List<NodeGroupVo>> listNodeGroups() {
        return R.ok(frameNodeService.listGroups());
    }

    /**
     * 新增节点分组
     *
     * @param bo 分组信息
     * @return 新增的分组ID
     */
    @SaCheckPermission("node:node:add")
    @Log(title = "节点分组", operType = DictOperType.INSERT)
    @RepeatSubmit()
    @PostMapping("/addNodeGroup")
    public R<Long> addNodeGroup(@Validated(AddGroup.class) @RequestBody NodeGroupBo bo) {
        return R.ok(frameNodeService.addGroup(bo));
    }

    /**
     * 修改节点分组
     *
     * @param bo 分组信息
     * @return 操作结果
     */
    @SaCheckPermission("node:node:update")
    @Log(title = "节点分组", operType = DictOperType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/updateNodeGroup")
    public R<Void> updateNodeGroup(@Validated(EditGroup.class) @RequestBody NodeGroupBo bo) {
        return frameNodeService.updateGroup(bo) > 0 ? R.ok() : R.fail();
    }

    /**
     * 批量删除节点分组
     *
     * @param ids 分组ID集合
     * @return 操作结果
     */
    @SaCheckPermission("node:node:delete")
    @Log(title = "节点分组", operType = DictOperType.DELETE)
    @DeleteMapping("/deleteNodeGroups/{ids}")
    public R<Void> deleteNodeGroups(@NotEmpty(message = "主键不能为空") @PathVariable Long[] ids) {
        return frameNodeService.batchDeleteGroup(List.of(ids)) > 0 ? R.ok() : R.fail();
    }
}
