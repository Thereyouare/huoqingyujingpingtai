/* 火情预警平台原型 · 剩余二级页面（按功能清单一一对应） */

/* 通用：简单信息页 */
function infoPage(title, bodyFn) {
  return {
    title,
    render(el) { el.innerHTML = bodyFn(); }
  };
}

/* ==================== 规则总览 ==================== */

const RULES_DATA = [
  { name: '告警规则', content: '哪个算法的哪个识别结果算火情、置信度阈值、连续命中、判定窗口、去重窗口、触达方式；不绑定设备分组，分组与规则的组合在抽帧策略里做', loc: '火情告警 > 告警规则配置', route: 'alarmRule' },
  { name: '工单规则', content: '什么等级生成工单、按设备分组负责人派发、响应与闭环时限', loc: '火情工单 > 工单列表', route: 'allWo' },
  { name: '通知渠道配置', content: '通知渠道参数与渠道调度（不管接收人，接收人由设备分组负责人决定）', loc: '通知与触达 > 通知渠道配置', route: 'notifyChannel' },
  { name: '抽帧策略参数', content: '间隔、张数、图片规格、复用窗口、拉流重试', loc: '通道抽帧策略 > 抽帧策略配置', route: 'strategy' },
  { name: '算法目录规则', content: '算法名称+版本唯一；同一算法名称同一时刻只允许一个版本启用；被抽帧策略引用的算法不可停用与删除', loc: '算法网关 > 算法目录管理', route: 'aiCatalog' },
  { name: '消费管道规则', content: '管道绑定 Topic、消费组、重试次数、失败处理', loc: '消息中枢 > 消费管道与重投配置', route: 'mqPipe' },
  { name: '节点过载保护规则', content: 'CPU/内存告警与熔断阈值、恢复阈值', loc: '节点管理 > 过载保护阈值配置', route: 'nodeGuard' },
  { name: '设备巡检规则', content: '判定方式、连续失败次数、离线时长、巡检时间三要素、抑制窗口', loc: '设备管理 > 设备自动巡检', route: 'monitorPolicy' },
  { name: '存储策略', content: '图片留存周期、到期清理', loc: '帧存储 > 存储策略配置', route: 'framePolicy' },
];

ROUTES.rulesQuery = infoPage('规则集中查询', () => `
  <div class="alert alert-info">规则跟随功能走：维护都在各自功能内部，本页只做统一查询与定位。</div>
  <div class="card"><div class="card-body" style="padding:0 16px 16px">
    <div class="table-wrap"><table class="data">
      <thead><tr><th style="width:160px">规则名称</th><th>规则内容</th><th>维护位置</th>
        <th class="center" style="width:80px">操作</th></tr></thead>
      <tbody>${RULES_DATA.map(r => `<tr>
        <td><b>${escapeHtml(r.name)}</b></td>
        <td class="text-small">${escapeHtml(r.content)}</td>
        <td class="text-small">${escapeHtml(r.loc)}</td>
        <td class="center"><button class="btn-link" onclick="navigate('${r.route}')">跳转</button></td>
      </tr>`).join('')}</tbody>
    </table></div>
  </div></div>`);

ROUTES.rulesChange = infoPage('规则变更记录', () => `
  <div class="card"><div class="card-body" style="padding:0 16px 16px">
    <div class="table-wrap"><table class="data">
      <thead><tr><th>规则名称</th><th>变更项</th><th>变更前</th><th>变更后</th>
        <th>变更人</th><th>时间</th></tr></thead>
      <tbody>
        <tr><td>告警规则 R001</td><td>置信度阈值</td><td class="text-muted">0.75</td>
          <td class="text-success">0.65</td><td>admin</td><td class="text-small">2026-11-18 09:12</td></tr>
        <tr><td>抽帧策略 S002</td><td>抽帧间隔</td><td class="text-muted">60 秒</td>
          <td class="text-success">30 秒</td><td>admin</td><td class="text-small">2026-11-18 08:40</td></tr>
        <tr><td>工单规则</td><td>闭环时限</td><td class="text-muted">240 分钟</td>
          <td class="text-success">120 分钟</td><td>admin</td><td class="text-small">2026-11-17 16:20</td></tr>
        <tr><td>节点过载保护</td><td>CPU 熔断阈值</td><td class="text-muted">95%</td>
          <td class="text-success">90%</td><td>admin</td><td class="text-small">2026-11-17 10:05</td></tr>
      </tbody>
    </table></div>
    <div class="alert alert-info" style="margin-top:12px">关键规则变更需二次确认；规则变更必须留痕。</div>
  </div></div>`);

ROUTES.rulesConflict = infoPage('规则冲突提示', () => `
  <div class="card"><div class="card-body" style="padding:0 16px 16px">
    <div class="table-wrap"><table class="data">
      <thead><tr><th class="center" style="width:110px">冲突类型</th><th>涉及规则</th>
        <th>冲突说明</th><th>建议处理</th><th class="center">状态</th></tr></thead>
      <tbody>
        <tr><td class="center"><span class="tag tag-warning">依赖倒置</span></td>
          <td class="text-small">抽帧策略 S003 / 告警规则 R002</td>
          <td class="text-small">复用窗口 10 分钟 大于 判定窗口 15 分钟中的连续命中要求</td>
          <td class="text-small">建议把复用窗口调到 5 分钟以内</td>
          <td class="center">${statusTag('待确认')}</td></tr>
        <tr><td class="center"><span class="tag tag-warning">范围重叠</span></td>
          <td class="text-small">告警规则 R001 / R002</td>
          <td class="text-small">青松林场东区同时命中两条规则，优先级不明确</td>
          <td class="text-small">确认哪条优先，或合并规则</td>
          <td class="center">${statusTag('待确认')}</td></tr>
      </tbody>
    </table></div>
    <div class="alert alert-warning" style="margin-top:12px">
      冲突提示<b>不自动修改</b>规则，需管理员确认后分别到对应功能中调整。
    </div>
  </div></div>`);

/* ==================== 字典与参数 ==================== */

ROUTES.dictBiz = infoPage('业务字典维护', () => `
  <div class="alert alert-warning">已在用的字典值不允许删除，停用后不再出现在下拉中但存量数据保留。</div>
  <div class="card"><div class="card-body" style="padding:0 16px 16px">
    <div class="table-wrap"><table class="data">
      <thead><tr><th>字典类型</th><th>字典标签</th><th>字典值</th>
        <th class="center">排序</th><th class="center">状态</th></tr></thead>
      <tbody>${DB.all('dicts').map(d => `<tr>
        <td style="font-family:monospace;font-size:12px">${escapeHtml(d.type)}</td>
        <td><b>${escapeHtml(d.label)}</b></td>
        <td>${escapeHtml(d.value)}</td>
        <td class="center">${d.sort}</td>
        <td class="center">${statusTag(d.status)}</td>
      </tr>`).join('')}</tbody>
    </table></div>
  </div></div>`);

ROUTES.dictParam = infoPage('系统参数配置', () => `
  <div class="alert alert-info">模块内规则优先于全局默认值。</div>
  <div class="card"><div class="card-body" style="padding:0 16px 16px">
    <div class="table-wrap"><table class="data">
      <thead><tr><th>参数名</th><th>参数键</th><th>参数值</th><th>备注</th></tr></thead>
      <tbody>
        <tr><td>默认抽帧间隔</td><td style="font-family:monospace;font-size:12px">frame.interval</td>
          <td>60</td><td class="text-small">模块内规则优先于该全局值</td></tr>
        <tr><td>默认通知渠道</td><td style="font-family:monospace;font-size:12px">notify.channel</td>
          <td>站内消息</td><td class="text-small">新建规范时的默认值</td></tr>
        <tr><td>默认复用窗口</td><td style="font-family:monospace;font-size:12px">frame.reuse.minutes</td>
          <td>5</td><td class="text-small">通道级策略未填时使用</td></tr>
        <tr><td>单条消息体积上限</td><td style="font-family:monospace;font-size:12px">frame.publish.max</td>
          <td>800000</td><td class="text-small">超出直接判失败并告警</td></tr>
      </tbody>
    </table></div>
  </div></div>`);
