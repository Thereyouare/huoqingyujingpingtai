/* 火情预警平台原型 · 抽帧策略 / 定时任务调度页面 */

/* ==================== 抽帧策略配置 ==================== */

/* ==================== 定时任务调度 ==================== */
ROUTES.task = {
  title: '定时任务调度',
  render(el) {
    // 生成一轮调度明细（演示用）
    function buildDetail(round) {
      const devs = DB.all('devices').filter(d => d.enabled === '启用');
      return devs.map((d, i) => {
        let status = '已完成', skip = '', type = '取流抽帧';
        const eff = DB.effectiveStrategy(d.id);
        if (eff.strategy && eff.strategy.reuseEnabled === '启用' && i % 3 === 0) type = '复用取图';
        if (d.online === '异常') { status = '已跳过'; skip = '通道异常暂停'; }
        else if (d.online === '离线') { status = '已跳过'; skip = '非生效时段'; }
        else if (i % 7 === 3) { status = '已失败'; skip = ''; }
        return {
          id: 'TK' + round + String(i + 1).padStart(2, '0'),
          deviceId: d.id, deviceCode: d.code, deviceName: d.name,
          groupName: DB.groupNames(d.groupIds), strategyId: eff.strategy ? eff.strategy.id : '—',
          type, status, skip, node: 'node-' + ((i % 2) + 1),
          genAt: minutesAgo(1), startAt: status === '已跳过' ? '' : minutesAgo(1),
          endAt: ['已完成', '已失败'].includes(status) ? minutesAgo(0) : '',
          failReason: status === '已失败' ? '拉流超时（10000ms）' : '',
        };
      });
    }

    const cur = DB.all('schedules')[0] || {
      time: now(), shouldCount: 6, generated: 5, skipped: 1, skipReason: '通道异常暂停',
      delivered: 5, failed: 0, reuseHit: 2, cost: 128
    };
    const detail = buildDetail('R1');

    el.innerHTML = `
      <div class="stat-row" style="grid-template-columns:repeat(4,1fr)">
        <div class="stat-card"><div class="label">应调度设备数</div><div class="value">${cur.shouldCount}<small>台</small></div></div>
        <div class="stat-card success"><div class="label">实际生成任务</div><div class="value">${cur.generated}<small>个</small></div></div>
        <div class="stat-card warning"><div class="label">跳过</div><div class="value">${cur.skipped}<small>个</small></div></div>
        <div class="stat-card"><div class="label">复用命中</div><div class="value">${cur.reuseHit}<small>个</small></div></div>
      </div>

      <div class="card">
        <div class="card-head"><h3>调度参数</h3></div>
        <div class="card-body">
          <div class="form-grid" style="grid-template-columns:repeat(3,1fr)">
            ${formItem({ label: '调度周期（秒）', field: 'period', type: 'number', value: 30,
              hint: '建议 30~60 秒，过小会增加调度压力' })}
            ${formItem({ label: '启用状态', field: 'enabled', type: 'select', value: '启用', options: ['启用', '停用'],
              hint: '停用后不再生成新任务' })}
            ${formItem({ label: '本轮调度时间', field: 'time', value: cur.time, disabled: true })}
          </div>
        </div>
      </div>

      <div class="card">
        <div class="card-head">
          <h3>调度明细</h3>
          <span class="spacer"></span>
          <select class="select" style="width:130px" id="stFilter">
            <option value="">全部状态</option>
            <option>已完成</option><option>已失败</option><option>已跳过</option>
          </select>
          <button class="btn btn-sm" data-act="expand">展开/收起明细</button>
        </div>
        <div class="card-body" style="padding:0 16px 16px" id="detailBox">
          <div class="table-wrap"><table class="data" id="taskTable"></table></div>
        </div>
      </div>`;

    let expanded = true;
    function renderTasks() {
      const sel = document.getElementById('stFilter').value;
      const list = detail.filter(d => !sel || d.status === sel);
      const box = document.getElementById('detailBox');
      if (!expanded) { box.style.display = 'none'; return; }
      box.style.display = '';
      const t = document.getElementById('taskTable');
      t.innerHTML = `
        <thead><tr>
          <th>任务号</th><th>设备</th><th>所属分组</th><th>来源策略</th>
          <th class="center">类型</th><th class="center">状态</th><th>跳过原因</th>
          <th>生成时间</th><th>执行节点</th><th>失败原因</th>
        </tr></thead>
        <tbody>
          ${list.length ? list.map(d => `<tr>
            <td style="font-family:monospace;font-size:12px">${d.id}</td>
            <td>${escapeHtml(d.deviceName)}</td>
            <td class="text-small">${escapeHtml(d.groupName)}</td>
            <td class="text-small">${d.strategyId}</td>
            <td class="center">${d.type === '复用取图'
              ? '<span class="tag tag-success">复用取图</span>'
              : '<span class="tag tag-primary">取流抽帧</span>'}</td>
            <td class="center">${statusTag(d.status)}</td>
            <td class="text-small">${d.skip || '—'}</td>
            <td class="text-small">${d.genAt}</td>
            <td class="text-small">${d.node}</td>
            <td class="text-small text-danger">${d.failReason || '—'}</td>
          </tr>`).join('') : '<tr class="empty-row"><td colspan="10">无匹配数据</td></tr>'}
        </tbody>`;
    }

    document.getElementById('stFilter').addEventListener('change', renderTasks);
    el.querySelector('[data-act="expand"]').addEventListener('click', () => {
      expanded = !expanded; renderTasks();
    });
    renderTasks();
  }
};
