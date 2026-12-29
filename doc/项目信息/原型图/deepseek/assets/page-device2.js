/* 火情预警平台原型 · 设备掉线策略 / 设备台账巡检 / 任务再平衡补抽 */

/* ==================== 设备掉线判定与自动派单策略 ==================== */
ROUTES.offline = {
  title: '设备掉线判定与自动派单策略',
  render(el) {
    el.innerHTML = `
      <div class="alert alert-info">
        <b>为什么策略化：</b>设备长期掉线靠人工巡检发现太慢。本策略按取流结果自动判定掉线，按分档自动生成设备类工单。
        巡检作为兜底，专项查画面遮挡、镜头偏移这类「取流正常但画面无效」的问题。
      </div>
      <div class="card"><div class="card-head"><h3>判定与派单策略</h3></div>
        <div class="card-body"><div class="form-grid">
          ${formItem({ label: '判定方式', field: 'mode', type: 'select',
            options: ['连续失败次数', '离线持续时长', '两者同时满足'],
            hint: '选「同时满足」需两个条件都达标才建单' })}
          ${formItem({ label: '连续失败次数阈值', field: 'fail', type: 'number', value: 5,
            hint: '设得过小会被网络抖动误触发' })}
          ${formItem({ label: '离线持续时间阈值（分钟）', field: 'mins', type: 'number', value: 30 })}
          ${formItem({ label: '分档-轻度', field: 'l1', type: 'select',
            options: ['仅站内提醒', '发设备异常工单'], hint: '轻度只提醒不建单' })}
          ${formItem({ label: '分档-中度', field: 'l2', type: 'select',
            options: ['发设备异常工单', '发设备故障工单'] })}
          ${formItem({ label: '分档-重度', field: 'l3', type: 'select',
            options: ['发设备故障工单并升级', '发设备故障工单'] })}
          ${formItem({ label: '责任单位', field: 'unit', type: 'select',
            options: ['取设备所属区域', '固定运维部门'] })}
          ${formItem({ label: '默认责任人', field: 'owner', type: 'select',
            options: ['按区域负责人兜底', '张伟', '李强'] })}
          ${formItem({ label: '响应时限（分钟）', field: 'resp', type: 'number', value: 60 })}
          ${formItem({ label: '闭环时限（分钟）', field: 'close', type: 'number', value: 480 })}
          ${formItem({ label: '重复告警抑制窗口（分钟）', field: 'suppress', type: 'number', value: 120,
            hint: '同一设备在该窗口内只生成一张工单' })}
          ${formItem({ label: '恢复后是否自动关闭工单', field: 'auto', type: 'select', options: ['否', '是'],
            hint: '默认否，避免设备抖动导致误关' })}
        </div>
        <div class="mt-12"><button class="btn btn-primary" onclick="toast('策略已保存')">保存策略</button></div>
        </div></div>

      <div class="card"><div class="card-head"><h3>当前命中情况</h3>
        <span class="spacer"></span>
        <span class="text-small text-muted">判定由调度侧定时执行，不依赖人工巡检</span></div>
        <div class="card-body" style="padding:0 16px 16px">
          <div class="table-wrap"><table class="data">
            <thead><tr><th>设备</th><th class="center">在线状态</th><th class="center">连续失败</th>
              <th>最近取流</th><th class="center">是否命中</th><th class="center">已生成工单</th></tr></thead>
            <tbody>${DB.all('devices').map(d => {
              const hit = d.failCount >= 5 || d.online === '离线';
              const wo = DB.all('workOrders').find(w => w.sourceId === d.id);
              return `<tr>
                <td><b>${escapeHtml(d.name)}</b></td>
                <td class="center">${statusTag(d.online)}</td>
                <td class="center ${d.failCount >= 5 ? 'text-danger' : ''}">${d.failCount}</td>
                <td class="text-small">${escapeHtml(d.lastGrab || '—')}</td>
                <td class="center">${hit ? '<span class="tag tag-danger">已命中</span>'
                  : '<span class="tag tag-success">正常</span>'}</td>
                <td class="center text-small">${wo ? wo.id : '—'}</td>
              </tr>`;
            }).join('')}</tbody>
          </table></div>
        </div></div>`;
  }
};

/* ==================== 设备台账与巡检 ==================== */

/* ==================== 定时任务调度 ==================== */
