/* 火情预警平台原型 · 菜单（对齐最新功能清单）
 *
 * 工作台（1）→ 设备管理（4）→ 火情告警（4）→ 火情工单（3）→ 算法网关（4）
 * → 通道抽帧策略（5）→ 节点管理（5）→ 消息中枢（4）
 * → 通知与触达（2）→ 规则总览（3）→ 字典与参数（2）
 */

const MENU = [
  { group: '工作台', items: [
    { id: 'overview', name: '态势总览' },
  ]},

  { group: '设备管理', items: [
    { id: 'device', name: '设备列表' },
    { id: 'group', name: '设备分组' },
    { id: 'live', name: '视频直播' },
    { id: 'monitorPolicy', name: '设备自动巡检' },
  ]},

  { group: '火情告警', items: [
    { id: 'alarmRecord', name: '告警记录' },
    { id: 'alarmRule', name: '告警规则配置' },
    { id: 'alarmStat', name: '告警统计' },
    { id: 'alarmArchive', name: '告警归档' },
  ]},

  { group: '火情工单', items: [
    { id: 'myWo', name: '我的工单' },
    { id: 'pendingReview', name: '待审核工单' },
    { id: 'woList', name: '工单列表' },
  ]},

  { group: '算法网关', items: [
    { id: 'aiCatalog', name: '算法目录管理' },
    { id: 'aiResult', name: '算法结果' },
    { id: 'aiLog', name: '算法调用记录' },
  ]},

  { group: '通道抽帧策略', items: [
    { id: 'strategy', name: '抽帧策略配置' },
    { id: 'strategyOverview', name: '抽帧策略总览' },
    { id: 'frameObserve', name: '抽帧运行观测' },
    { id: 'task', name: '定时任务调度' },
  ]},

  { group: '节点管理', items: [
    { id: 'nodeRegister', name: '节点登记与启停' },
    { id: 'nodePerf', name: '节点性能采集' },
    { id: 'nodeSub', name: '节点订阅关系查看' },
    { id: 'nodeGuard', name: '过载保护' },
  ]},

  { group: '消息中枢', items: [
    { id: 'mqQueue', name: '队列运行监控' },
    { id: 'mqOffset', name: '消费位点管理' },
    { id: 'mqPipe', name: '消费管道与重投配置' },
    { id: 'mqMessage', name: '消息明细查询' },
  ]},

  { group: '通知与触达', items: [
    { id: 'notifyChannel', name: '通知渠道配置' },
    { id: 'notifyRecord', name: '通知记录' },
  ]},

  { group: '规则总览', items: [
    { id: 'rulesQuery', name: '规则集中查询' },
    { id: 'rulesChange', name: '规则变更记录' },
    { id: 'rulesConflict', name: '规则冲突提示' },
  ]},

  { group: '字典与参数', items: [
    { id: 'dictBiz', name: '业务字典维护' },
    { id: 'dictParam', name: '系统参数配置' },
  ]},
];

/* 页面标题（二级模块名，用于面包屑与页头） */
const TITLES = {};
MENU.forEach(g => g.items.forEach(it => { TITLES[it.id] = { name: it.name, group: g.group }; }));
