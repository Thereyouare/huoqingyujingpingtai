/* 火情预警平台原型 · 抽帧策略 / 节点管理 / 消息中枢 / 算法网关 二级页面 */

/* ==================== 通道抽帧策略 ==================== */

ROUTES.strategyOverview = {
  title: '抽帧策略总览',
  render(el) {
    el.innerHTML = `
      <div class="alert alert-info">
        按设备为行展示最终生效策略与来源。策略<b>按设备分组配置</b>（一条策略可覆盖多个分组）；
        设备不属于任何被策略覆盖的分组时，显示为「未配置」。
      </div>
      <div class="card"><div class="card-body" style="padding:0 16px 16px">
        <div class="table-wrap"><table class="data">
          <thead><tr><th>设备</th><th>所属分组</th><th>生效策略</th>
            <th class="center">策略来源</th><th class="center">抽帧间隔</th>
            <th class="center">复用窗口</th><th class="center">运行状态</th><th>最近抽帧</th></tr></thead>
          <tbody>${DB.all('devices').map(d => {
            const e = DB.effectiveStrategy(d.id);
            const s = e.strategy;
            return `<tr>
              <td><b>${escapeHtml(d.name)}</b></td>
              <td class="text-small">${escapeHtml(DB.groupNames(d.groupIds))}</td>
              <td>${s ? s.id : '—'}</td>
              <td class="center">${statusTag(e.source)}</td>
              <td class="center">${s ? s.interval + ' 秒' : '—'}</td>
              <td class="center">${s && s.reuseEnabled === '启用' ? s.reuseWindow + ' 分' : '关闭'}</td>
              <td class="center">${statusTag('正常')}</td>
              <td class="text-small">${escapeHtml(d.lastGrab || '—')}</td>
            </tr>`;
          }).join('')}</tbody>
        </table></div>
      </div></div>`;
  }
};

ROUTES.frameObserve = {
  title: '抽帧运行观测',
  render(el) {
    el.innerHTML = `
      <div class="stat-row">
        <div class="stat-card"><div class="label">今日任务量</div><div class="value">8,640<small>个</small></div></div>
        <div class="stat-card success"><div class="label">成功率</div><div class="value">94.2<small>%</small></div></div>
        <div class="stat-card warning"><div class="label">失败率</div><div class="value">5.8<small>%</small></div></div>
        <div class="stat-card"><div class="label">复用命中率</div><div class="value">32<small>%</small></div></div>
      </div>
      <div class="tabs">
        <div class="tab active" data-tab="over">运行总览</div>
        <div class="tab" data-tab="health">通道健康度</div>
        <div class="tab" data-tab="cost">耗时分析</div>
      </div>
      <div id="foBody"></div>`;
    let tab = 'over';
    function renderBody() {
      const box = el.querySelector('#foBody');
      if (tab === 'over') {
        box.innerHTML = `
          <div class="card"><div class="card-head"><h3>近 24 小时趋势（演示）</h3></div>
            <div class="card-body">
              <div style="display:flex;align-items:flex-end;gap:3px;height:140px;padding:8px;background:#fafafa;border-radius:4px">
                ${Array.from({ length: 48 }, (_, i) => {
                  const h = 30 + Math.round(Math.abs(Math.sin(i / 4)) * 55);
                  const fail = i % 9 === 0;
                  return `<div style="flex:1;height:${h}%;background:${fail ? '#f56c6c' : '#409eff'};border-radius:2px 2px 0 0"></div>`;
                }).join('')}
              </div>
              <div class="form-grid" style="grid-template-columns:repeat(3,1fr);margin-top:16px">
                ${formItem({ label: '时间范围', field: 'r', type: 'select', options: ['最近 1 小时', '今日', '本周', '自定义'] })}
                ${formItem({ label: '统计维度', field: 'd', type: 'select', options: ['按设备', '按分组', '按节点'] })}
                ${formItem({ label: '失败率告警阈值', field: 't', type: 'number', value: 10 })}
              </div>
            </div></div>`;
      }
      if (tab === 'health') {
        box.innerHTML = `
          <div class="card"><div class="card-body" style="padding:0 16px 16px">
            <div class="table-wrap"><table class="data">
              <thead><tr><th>设备</th><th class="center">成功率</th><th class="center">平均取流</th>
                <th>主要失败原因</th><th>最近失败</th><th class="center">复用命中</th>
                <th class="center">健康状态</th><th class="center" style="width:100px">操作</th></tr></thead>
              <tbody>${DB.all('devices').map(d => {
                const rate = d.online === '在线' ? 96 + (d.id.charCodeAt(3) % 4) : d.online === '异常' ? 42 : 0;
                const st = rate >= 90 ? '正常' : rate > 0 ? '亚健康' : '异常';
                return `<tr>
                  <td><b>${escapeHtml(d.name)}</b></td>
                  <td class="center">${rate}%</td>
                  <td class="center">${d.online === '在线' ? '1.8 秒' : '超时'}</td>
                  <td class="text-small">${d.failCount > 5 ? '网络不通' : d.failCount > 0 ? '超时' : '—'}</td>
                  <td class="text-small">${d.online !== '在线' ? escapeHtml(d.lastGrab || '—') : '—'}</td>
                  <td class="center">${d.online === '在线' ? '32%' : '0%'}</td>
                  <td class="center">${statusTag(st)}</td>
                  <td class="center">${st !== '正常'
                    ? '<button class="btn-link" onclick="toast(\'已发起设备类工单\',\'info\')">发起工单</button>' : '—'}</td>
                </tr>`;
              }).join('')}</tbody>
            </table></div>
            <div class="alert alert-info" style="margin-top:12px">连续失败的通道自动进入异常清单，可直接发起设备类工单。</div>
          </div></div>`;
      }
      if (tab === 'cost') {
        box.innerHTML = `
          <div class="card"><div class="card-head"><h3>各阶段耗时</h3></div>
            <div class="card-body" style="padding:0 16px 16px">
              <div class="table-wrap"><table class="data">
                <thead><tr><th>阶段</th><th class="center">平均耗时</th><th class="center">P95</th>
                  <th class="center">样本数</th><th>说明</th></tr></thead>
                <tbody>
                  <tr><td>取流</td><td class="center">1,684ms</td><td class="center">4,200ms</td>
                    <td class="center">8,144</td><td class="text-small">视频云侧，通常是瓶颈</td></tr>
                  <tr><td>解码</td><td class="center">60ms</td><td class="center">150ms</td>
                    <td class="center">8,144</td><td class="text-small">本地 CPU</td></tr>
                  <tr><td>编码</td><td class="center">58ms</td><td class="center">120ms</td>
                    <td class="center">8,144</td><td class="text-small">本地 CPU，与图片尺寸挂钩</td></tr>
                  <tr><td>推送</td><td class="center">92ms</td><td class="center">210ms</td>
                    <td class="center">8,144</td><td class="text-small">Kafka 侧</td></tr>
                </tbody>
              </table></div>
              <div class="alert alert-info" style="margin-top:12px">
                多数情况下慢在取流段（视频云侧），而非本平台处理环节。
              </div>
            </div></div>`;
      }
    }
    el.querySelectorAll('[data-tab]').forEach(t => t.addEventListener('click', () => {
      el.querySelectorAll('[data-tab]').forEach(x => x.classList.remove('active'));
      t.classList.add('active'); tab = t.dataset.tab; renderBody();
    }));
    renderBody();
  }
};

/* ==================== 节点管理 ==================== */

function nodeSimple(title, renderFn) {
  return {
    title,
    render(el) { el.innerHTML = ''; renderFn(el); }
  };
}

ROUTES.nodeRegister = nodeSimple('节点登记与启停', el => {
  const nodes = DB.all('nodes');
  el.innerHTML = `
    <div class="alert alert-info">节点停用前必须先迁移任务，不能直接中断运行中的任务。</div>
    <div class="toolbar"><button class="btn btn-primary" data-act="add">＋ 登记节点</button>
      <span class="spacer"></span><span class="text-small text-muted">共 ${nodes.length} 个节点</span></div>
    <div class="card"><div class="card-body" style="padding:0 16px 16px">
      <div class="table-wrap"><table class="data">
        <thead><tr><th>节点名称</th><th>地址</th><th>所属分组</th><th>订阅 Topic</th>
          <th class="center">并发上限</th>
          <th class="center">运行任务</th><th class="center">状态</th><th class="center" style="width:170px">操作</th></tr></thead>
        <tbody>${nodes.map(n => `<tr>
          <td><b>${escapeHtml(n.name)}</b></td>
          <td style="font-family:monospace;font-size:12px">${escapeHtml(n.host)}</td>
          <td>${escapeHtml(n.group)}</td>
          <td class="text-small" style="font-family:monospace;font-size:11px">
            ${escapeHtml(n.topics || 'fire-video-stream')}</td>
          <td class="center">${n.maxConcurrency}</td>
          <td class="center">${n.running}</td>
          <td class="center">${statusTag(n.status)}</td>
          <td class="center ops">
            <button class="btn-link" data-toggle="${n.id}">${n.status === '运行中' ? '停用' : '启用'}</button>
            <button class="btn-link danger" data-del="${n.id}">删除</button></td>
        </tr>`).join('')}</tbody>
      </table></div>
    </div></div>`;
  el.querySelectorAll('[data-toggle]').forEach(b => b.addEventListener('click', () => {
    const n = DB.find('nodes', b.dataset.toggle);
    if (n.status === '运行中' && n.running > 0) { toast('节点上还有运行中的任务，请先迁移', 'error'); return; }
    DB.update('nodes', n.id, { status: n.status === '运行中' ? '已停用' : '运行中' });
    toast('状态已更新'); ROUTES.nodeRegister.render(el);
  }));
  el.querySelectorAll('[data-del]').forEach(b => b.addEventListener('click', () => {
    confirmBox('确定删除该节点吗？', () => {
      DB.remove('nodes', b.dataset.del); toast('删除成功'); ROUTES.nodeRegister.render(el);
    });
  }));
  el.querySelector('[data-act="add"]').addEventListener('click', () => {
    openModal({
      title: '登记节点',
      body: `<div class="form-grid">
        ${formItem({ label: '节点名称', field: 'name', required: true })}
        ${formItem({ label: 'IP / 地址', field: 'host', required: true })}
        ${formItem({ label: '所属分组', field: 'group', type: 'select', options: ['默认分组', '采集组A', '采集组B'] })}
        ${formItem({ label: '订阅 Topic', field: 'topics', type: 'select', required: true,
          options: ['fire-video-stream', 'fire-frame-image', 'fire-alarm-event', 'fire-workorder-event'],
          hint: '必填。节点只能消费已订阅 Topic 的消息；一个 Topic 可被多个节点订阅以实现并行消费' })}
        ${formItem({ label: '并发上限', field: 'maxConcurrency', type: 'number', value: 48 })}
      </div>`,
      onOk: (box) => {
        const f = readForm(box);
        if (!f.name.trim() || !f.host.trim()) { toast('名称与地址不能为空', 'error'); return false; }
        if (!f.topics) { toast('订阅 Topic 为必填项', 'error'); return false; }
        DB.add('nodes', Object.assign({ id: 'N' + Date.now().toString().slice(-4), running: 0,
          cpu: 5, mem: 20, status: '运行中' }, f, { maxConcurrency: Number(f.maxConcurrency) }));
        toast('登记成功'); ROUTES.nodeRegister.render(el);
      }
    });
  });
});

ROUTES.nodePerf = nodeSimple('节点性能采集', el => {
  const nodes = DB.all('nodes');
  el.innerHTML = `
    <div class="stat-row">${nodes.slice(0, 4).map(n => `
      <div class="stat-card ${n.cpu > 85 ? 'danger' : ''}">
        <div class="label">${escapeHtml(n.name)}</div>
        <div class="value">${n.cpu}<small>% CPU</small></div>
        <div class="text-small text-muted" style="margin-top:6px">内存 ${n.mem}% · 任务 ${n.running}</div>
      </div>`).join('')}</div>
    <div class="card"><div class="card-head"><h3>CPU 曲线（近 24 小时 · 演示）</h3></div>
      <div class="card-body">
        <div style="display:flex;align-items:flex-end;gap:3px;height:160px;padding:10px;background:#fafafa;border-radius:4px">
          ${Array.from({ length: 48 }, (_, i) => {
            const h = 20 + Math.round(Math.abs(Math.sin(i / 5)) * 60) + (i > 30 ? 20 : 0);
            return `<div style="flex:1;height:${Math.min(h, 95)}%;background:${h > 80 ? '#f56c6c' : '#409eff'};border-radius:2px 2px 0 0"></div>`;
          }).join('')}
        </div>
        <div class="text-small text-muted" style="margin-top:8px;text-align:center">每格 30 分钟 · 红色超过 80% 告警线</div>
      </div></div>
    <div class="card"><div class="card-head"><h3>采集配置</h3></div>
      <div class="card-body"><div class="form-grid" style="grid-template-columns:repeat(3,1fr)">
        ${formItem({ label: '采集项', field: 'i', value: 'CPU / 内存 / 磁盘 / 网络 / 运行任务数' })}
        ${formItem({ label: '采集频率（秒）', field: 'f', type: 'number', value: 30 })}
        ${formItem({ label: '保留时长（天）', field: 'k', type: 'number', value: 30 })}
      </div></div></div>`;
});

ROUTES.nodeSub = nodeSimple('节点订阅关系查看', el => {
  el.innerHTML = `
    <div class="alert alert-info">节点通过订阅 Topic 获得消息；一个 Topic 可被多个节点订阅以并行消费。</div>
    <div class="card"><div class="card-body" style="padding:0 16px 16px">
      <div class="table-wrap"><table class="data">
        <thead><tr><th>节点</th><th>Topic</th><th>消费组</th><th class="center">分区数</th>
          <th class="center">消费位点</th><th class="center">积压量</th><th>最近消费</th></tr></thead>
        <tbody>${DB.all('topics').map(t => `<tr>
          <td>${escapeHtml(t.node)}</td>
          <td style="font-family:monospace;font-size:12px">${escapeHtml(t.topic)}</td>
          <td class="text-small">${escapeHtml(t.group)}</td>
          <td class="center">${t.partitions}</td>
          <td class="center">${t.offset}</td>
          <td class="center ${t.lag > 1000 ? 'text-danger' : ''}">${t.lag}</td>
          <td class="text-small">${escapeHtml(t.lastTime)}</td>
        </tr>`).join('')}</tbody>
      </table></div>
    </div></div>`;
});

ROUTES.nodeGuard = nodeSimple('过载保护', el => {
  const nodes = DB.all('nodes');
  el.innerHTML = `
    <div class="alert alert-info">
      <b>过载保护负责「自保」：</b>达到熔断阈值时主动暂停消费，防止雪崩；持续高负载不自动派单，由运维看节点指标判断。
    </div>
    <div class="card"><div class="card-head"><h3>阈值配置</h3></div>
      <div class="card-body"><div class="form-grid">
        ${formItem({ label: 'CPU 告警阈值（%）', field: 'cpuWarn', type: 'number', value: 80, hint: '达到即站内提醒，不影响消费' })}
        ${formItem({ label: 'CPU 熔断阈值（%）', field: 'cpuBreak', type: 'number', value: 90 })}
        ${formItem({ label: '内存告警阈值（%）', field: 'memWarn', type: 'number', value: 80 })}
        ${formItem({ label: '内存熔断阈值（%）', field: 'memBreak', type: 'number', value: 90 })}
        ${formItem({ label: 'CPU 恢复阈值（%）', field: 'cpuRecover', type: 'number', value: 60, hint: 'CPU 低于它才考虑解除熔断' })}
        ${formItem({ label: '内存恢复阈值（%）', field: 'memRecover', type: 'number', value: 60, hint: '内存低于它才考虑解除熔断' })}
        ${formItem({ label: '持续判定次数', field: 'times', type: 'number', value: 3, hint: '避免瞬时抖动误熔断' })}
        ${formItem({ label: '熔断动作', field: 'action', type: 'select',
          options: ['暂停领取新任务', '暂停消费并挂起', '全部停止'], full: true })}
      </div></div></div>
    <div class="card"><div class="card-head"><h3>当前节点状态</h3></div>
      <div class="card-body" style="padding:0 16px 16px">
        <div class="table-wrap"><table class="data">
          <thead><tr><th>节点</th><th class="center">CPU</th><th class="center">内存</th>
            <th class="center">状态</th><th>说明</th></tr></thead>
          <tbody>${nodes.map(n => {
            const st = (n.cpu >= 90 || n.mem >= 90) ? '熔断' : (n.cpu >= 80 || n.mem >= 80) ? '告警' : '正常';
            return `<tr><td>${escapeHtml(n.name)}</td>
              <td class="center">${n.cpu}%</td><td class="center">${n.mem}%</td>
              <td class="center">${statusTag(st)}</td>
              <td class="text-small">${st === '正常' ? '—' : st === '告警' ? '已发站内提醒' : '已暂停领取新任务'}</td></tr>`;
          }).join('')}</tbody>
        </table></div>
        <div class="mt-12"><button class="btn btn-primary" onclick="toast('阈值已保存')">保存阈值</button></div>
      </div></div>`;
});

/* ==================== 消息中枢 ==================== */

ROUTES.mqQueue = nodeSimple('队列运行监控', el => {
  const qs = DB.all('queues');
  el.innerHTML = `
    <div class="stat-row">
      <div class="stat-card"><div class="label">队列总数</div><div class="value">${qs.length}<small>个</small></div></div>
      <div class="stat-card ${qs.some(q => q.lag > 1000) ? 'danger' : ''}"><div class="label">积压队列</div>
        <div class="value">${qs.filter(q => q.lag > 1000).length}<small>个</small></div></div>
      <div class="stat-card"><div class="label">总积压</div>
        <div class="value">${qs.reduce((s, q) => s + q.lag, 0).toLocaleString()}<small>条</small></div></div>
      <div class="stat-card success"><div class="label">正常队列</div>
        <div class="value">${qs.filter(q => q.lag <= 1000).length}<small>个</small></div></div>
    </div>
    <div class="card"><div class="card-body" style="padding:0 16px 16px">
      <div class="table-wrap"><table class="data">
        <thead><tr><th>Topic</th><th>消费组</th><th class="center">积压量</th>
          <th class="center">消费速率</th><th class="center">积压时长</th><th class="center">状态</th></tr></thead>
        <tbody>${qs.map(q => `<tr>
          <td style="font-family:monospace;font-size:12px">${escapeHtml(q.topic)}</td>
          <td>${escapeHtml(q.group)}</td>
          <td class="center ${q.lag > 1000 ? 'text-danger' : ''}">${q.lag.toLocaleString()}</td>
          <td class="center">${q.rate} 条/秒</td>
          <td class="center">${q.lagTime}</td>
          <td class="center">${statusTag(q.lag > 1000 ? '积压' : '正常')}</td>
        </tr>`).join('')}</tbody>
      </table></div>
    </div></div>`;
});

ROUTES.mqOffset = nodeSimple('消费位点管理', el => {
  el.innerHTML = `
    <div class="alert alert-warning"><b>高风险操作：</b>调整消费位点可能导致消息重复消费或遗漏，需审批并记录操作人。</div>
    <div class="card"><div class="card-body" style="padding:0 16px 16px">
      <div class="table-wrap"><table class="data">
        <thead><tr><th>消费组</th><th class="center">当前位点</th><th class="center">积压量</th>
          <th>最近调整</th><th class="center" style="width:120px">操作</th></tr></thead>
        <tbody>${DB.all('queues').map((q, i) => `<tr>
          <td>${escapeHtml(q.group)}</td>
          <td class="center">${q.offset || 1280}</td>
          <td class="center">${q.lag.toLocaleString()}</td>
          <td class="text-small">${i === 0 ? '—' : '2026-11-18 10:20'}</td>
          <td class="center"><button class="btn-link" data-offset="${i}">调整位点</button></td>
        </tr>`).join('')}</tbody>
      </table></div>
    </div></div>`;
  el.querySelectorAll('[data-offset]').forEach(b => b.addEventListener('click', () => {
    openModal({
      title: '调整消费位点',
      body: `<div class="form-grid" style="grid-template-columns:1fr">
        ${formItem({ label: '调整方式', field: 'mode', type: 'select', options: ['重置到最新位点', '重置到最早位点', '指定位置'] })}
        ${formItem({ label: '调整原因', field: 'reason', type: 'textarea', required: true })}
      </div>`,
      onOk: (box) => {
        if (!readForm(box).reason.trim()) { toast('调整原因不能为空', 'error'); return false; }
        toast('位点已调整，操作已记录');
      }
    });
  }));
});

ROUTES.mqPipe = nodeSimple('消费管道与重投配置', el => {
  el.innerHTML = `
    <div class="alert alert-info">一条消息只被其所属管道的消费组处理，避免互相抢占；失败消息必须可见可查，不能静默丢弃。</div>
    <div class="alert alert-warning">
      <b>本平台使用的 Kafka 不提供死信队列能力</b>，因此不做死信转存。失败消息依靠<b>位点机制</b>（不提交位点则下次重新消费）与<b>失败记录</b>（记入消息明细）兜底，重试超限后可人工重放。
    </div>
    <div class="card"><div class="card-head"><h3>消费管道</h3></div>
      <div class="card-body" style="padding:0 16px 16px">
        <div class="table-wrap"><table class="data">
          <thead><tr><th>管道名称</th><th>业务类型</th><th>Topic</th><th>消费组</th>
            <th class="center">重试次数</th><th>超限后处理</th><th class="center">状态</th></tr></thead>
          <tbody>${DB.all('pipes').map(p => `<tr>
            <td><b>${escapeHtml(p.name)}</b></td>
            <td>${escapeHtml(p.biz)}</td>
            <td style="font-family:monospace;font-size:12px">${escapeHtml(p.topic)}</td>
            <td class="text-small">${escapeHtml(p.group)}</td>
            <td class="center">${p.retry} 次</td>
            <td>${escapeHtml(p.dead)}</td>
            <td class="center">${statusTag(p.status)}</td>
          </tr>`).join('')}</tbody>
        </table></div>
      </div></div>
    <div class="card"><div class="card-head"><h3>管道配置</h3></div>
      <div class="card-body"><div class="form-grid">
        ${formItem({ label: '管道名称', field: 'n', required: true })}
        ${formItem({ label: '业务类型', field: 'b', type: 'select', options: ['抽帧任务', '图片识别', '告警通知', '外部推送'] })}
        ${formItem({ label: '绑定 Topic', field: 't' })}
        ${formItem({ label: '绑定消费组', field: 'g', hint: '一条消息只被其所属管道的消费组处理' })}
        ${formItem({ label: '重试次数上限', field: 'r', type: 'number', value: 3, hint: '同一条消息最多重新消费几次，超过后不再重试' })}
        ${formItem({ label: '重试间隔（秒）', field: 'i', type: 'number', value: 30 })}
        ${formItem({ label: '消费位点提交时机', field: 'c', type: 'select',
          options: ['处理成功后再提交', '领取即提交'],
          hint: '处理成功再提交则失败不提交、下次重新消费；领取即提交则失败也不重投' })}
        ${formItem({ label: '超限后处理', field: 'd', type: 'select', options: ['标记失败并告警', '仅标记失败'],
            hint: '重试次数用尽后的动作；失败消息统一记入消息明细供排查' })}
        ${formItem({ label: '积压预警阈值（条）', field: 'w', type: 'number', value: 10000 })}
      </div></div></div>`;
});

/* ==================== 算法网关 ==================== */



ROUTES.aiLog = nodeSimple('算法调用记录', el => {
  const state = { algo: '', ok: '', keyword: '' };
  const LOGS = DB.all('aiLogs');
  const ALGOS = [...new Set(LOGS.map(l => l.algo))];

  el.innerHTML = `
    <div class="alert alert-info">
      <b>调用记录：</b>每次调用算法都留一条记录，用于定位问题与分析效果。
      记录只读、<b>不可修改也不可删除</b>；失败记录必须带失败原因，用于统计各类失败占比。
    </div>

    <div class="search-bar"><div class="search-row">
      <div class="item"><label>调用编号/设备</label>
        <input class="input" style="width:190px" data-s="keyword" placeholder="模糊搜索"></div>
      <div class="item"><label>算法</label>
        <select class="select" style="width:170px" data-s="algo">
          <option value="">全部</option>
          ${ALGOS.map(a => `<option value="${escapeHtml(a)}">${escapeHtml(a)}</option>`).join('')}
        </select></div>
      <div class="item"><label>结果</label>
        <select class="select" style="width:120px" data-s="ok">
          <option value="">全部</option>
          <option value="true">成功</option>
          <option value="false">失败</option>
        </select></div>
      <button class="btn btn-primary" data-act="search">搜索</button>
      <button class="btn" data-act="reset">重置</button>
    </div></div>

    <div class="stat-row" style="grid-template-columns:repeat(3,1fr)">
      <div class="stat-card"><div class="label">今日调用</div><div class="value">12,480<small>次</small></div></div>
      <div class="stat-card success"><div class="label">成功率</div><div class="value">99.2<small>%</small></div></div>
      <div class="stat-card"><div class="label">平均耗时</div><div class="value">820<small>ms</small></div></div>
    </div>

    <div class="card">
      <div class="card-head"><h3>调用明细</h3><span class="spacer"></span>
        <span class="text-small text-muted" id="ailCount"></span></div>
      <div class="card-body" style="padding:0 16px 16px">
        <div class="table-wrap"><table class="data" id="ailTable"></table></div>
      </div>
    </div>`;

  function filtered() {
    return LOGS.filter(l => {
      if (state.algo && l.algo !== state.algo) return false;
      if (state.ok && String(l.ok) !== state.ok) return false;
      if (state.keyword) {
        const kw = state.keyword;
        if (!(String(l.id).includes(kw) || String(l.device).includes(kw))) return false;
      }
      return true;
    });
  }

  function showDetail(id) {
    const l = DB.all('aiLogs').find(x => x.id === id);
    if (!l) return;
    openModal({
      title: '调用详情 · ' + l.id,
      size: 'wide', hideFooter: true,
      body: `<div class="desc-list">
        ${descItem('调用编号', `<span style="font-family:monospace">${escapeHtml(l.id)}</span>`)}
        ${descItem('设备', escapeHtml(l.device))}
        ${descItem('算法', escapeHtml(l.algo))}
        ${descItem('耗时', escapeHtml(l.cost) + ' ms')}
        ${descItem('识别结论', escapeHtml(l.result))}
        ${descItem('执行结果', statusTag(l.ok ? '正常' : '已失败'))}
        ${descItem('调用时间', escapeHtml(l.time))}
        ${l.ok ? '' : descItem('失败原因', escapeHtml(l.result))}
      </div>
      <div class="alert alert-info" style="margin-top:12px;margin-bottom:0">
        调用记录由系统写入，<b>页面不提供修改与删除</b>；图片与原始报文按留存周期到期清理。
      </div>`
    });
  }

  function renderTable() {
    const list = filtered();
    el.querySelector('#ailCount').textContent = '共 ' + list.length + ' 条';
    el.querySelector('#ailTable').innerHTML = `
      <thead><tr><th>调用编号</th><th>设备</th><th>算法</th><th class="center">耗时</th>
        <th class="center">结论</th><th class="center">状态</th><th>时间</th>
        <th class="center" style="width:90px">操作</th></tr></thead>
      <tbody>${list.length ? list.map(l => `<tr>
        <td style="font-family:monospace;font-size:12px">${escapeHtml(l.id)}</td>
        <td>${escapeHtml(l.device)}</td>
        <td>${escapeHtml(l.algo)}</td>
        <td class="center">${escapeHtml(l.cost)}ms</td>
        <td class="center">${escapeHtml(l.result)}</td>
        <td class="center">${statusTag(l.ok ? '正常' : '已失败')}</td>
        <td class="text-small">${escapeHtml(l.time)}</td>
        <td class="center ops"><button class="btn-link" data-view="${escapeHtml(l.id)}">详情</button></td>
      </tr>`).join('') : '<tr class="empty-row"><td colspan="8">没有符合条件的调用记录</td></tr>'}</tbody>`;
    el.querySelectorAll('[data-view]').forEach(b =>
      b.addEventListener('click', () => showDetail(b.dataset.view)));
  }

  el.querySelectorAll('[data-s]').forEach(inp => {
    inp.addEventListener('input', () => { state[inp.dataset.s] = inp.value; });
    inp.addEventListener('change', () => { state[inp.dataset.s] = inp.value; });
  });
  el.querySelector('[data-act="search"]').addEventListener('click', renderTable);
  el.querySelector('[data-act="reset"]').addEventListener('click', () => {
    el.querySelectorAll('[data-s]').forEach(i => { i.value = ''; });
    state.algo = ''; state.ok = ''; state.keyword = '';
    renderTable();
  });

  renderTable();
});
