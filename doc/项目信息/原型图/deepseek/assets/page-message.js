/* 火情预警平台原型 · 消息明细查询 */

ROUTES.mqMessage = {
  title: '消息明细查询',
  render(el) {
    const state = { topic: '', status: '', keyword: '' };

    // 演示消息数据（含成功与失败）
    const MSGS = [
      { id: 'MSG-0001', topic: 'fire-video-stream', group: 'fire-frame-extract-group',
        device: '青松东-01 瞭望塔', partition: 12, offset: 1284, status: '已消费',
        reason: '', retry: 0, size: 812, gen: minutesAgo(2), deal: minutesAgo(2) },
      { id: 'MSG-0002', topic: 'fire-video-stream', group: 'fire-frame-extract-group',
        device: '青松西-01 枪机', partition: 31, offset: 856, status: '消费失败',
        reason: '拉流超时', retry: 0, size: 796, gen: minutesAgo(8), deal: minutesAgo(8) },
      { id: 'MSG-0003', topic: 'fire-video-stream', group: 'fire-frame-extract-group',
        device: '白桦全域-02 球机', partition: 7, offset: 1533, status: '消费失败',
        reason: '设备离线', retry: 1, size: 803, gen: minutesAgo(65), deal: minutesAgo(64) },
      { id: 'MSG-0004', topic: 'fire-frame-image', group: 'fire-frame-ai-group',
        device: '青松东-01 瞭望塔', partition: 12, offset: 8920, status: '已消费',
        reason: '', retry: 0, size: 552400, gen: minutesAgo(2), deal: minutesAgo(2) },
      { id: 'MSG-0005', topic: 'fire-frame-image', group: 'fire-frame-ai-group',
        device: '白桦全域-01 枪机', partition: 22, offset: 9112, status: '已消费',
        reason: '', retry: 0, size: 131200, gen: minutesAgo(3), deal: minutesAgo(3) },
      { id: 'MSG-0006', topic: 'fire-frame-image', group: 'fire-frame-ai-group',
        device: '红石重点-01 枪机', partition: 40, offset: 7455, status: '重试中',
        reason: '处理异常', retry: 2, size: 128800, gen: minutesAgo(22), deal: minutesAgo(20) },
      { id: 'MSG-0007', topic: 'fire-frame-image', group: 'fire-frame-ai-group',
        device: '青松西-01 枪机', partition: 31, offset: 8620, status: '最终失败',
        reason: '消息体积超限', retry: 3, size: 862100, gen: minutesAgo(110), deal: minutesAgo(100) },
      { id: 'MSG-0008', topic: 'fire-alarm-event', group: 'fire-alarm-group',
        device: '青松东-01 瞭望塔', partition: 3, offset: 320, status: '已消费',
        reason: '', retry: 0, size: 1240, gen: minutesAgo(7), deal: minutesAgo(7) },
      { id: 'MSG-0009', topic: 'fire-workorder-event', group: 'fire-workorder-group',
        device: '青松东-01 瞭望塔', partition: 1, offset: 88, status: '待消费',
        reason: '', retry: 0, size: 1580, gen: minutesAgo(1), deal: '' },
      { id: 'MSG-0010', topic: 'fire-video-stream', group: 'fire-frame-extract-group',
        device: '未识别设备', partition: 5, offset: 2210, status: '消费失败',
        reason: '反序列化失败', retry: 0, size: 42, gen: minutesAgo(40), deal: minutesAgo(40) },
    ];

    el.innerHTML = `
      <div class="alert alert-info">
        <b>统一看所有消息：</b>抽帧任务消息、图片识别消息、告警事件消息的成功与失败都在这里。
        抽帧任务运行失败即在本页定位具体是哪条消息、什么原因、重投了几次。
      </div>

      <div class="stat-row">
        <div class="stat-card"><div class="label">今日消息总量</div><div class="value">12,480<small>条</small></div></div>
        <div class="stat-card success"><div class="label">已消费</div>
          <div class="value">${MSGS.filter(m => m.status === '已消费').length}<small>条</small></div></div>
        <div class="stat-card danger"><div class="label">消费失败</div>
          <div class="value">${MSGS.filter(m => m.status === '消费失败').length}<small>条</small></div></div>
        <div class="stat-card warning"><div class="label">最终失败</div>
          <div class="value">${MSGS.filter(m => m.status === '最终失败').length}<small>条</small></div></div>
      </div>

      <div class="search-bar">
        <div class="search-row">
          <div class="item"><label>Topic</label>
            <select class="select" style="width:200px" data-s="topic">
              <option value="">全部 Topic</option>
              <option>fire-video-stream</option>
              <option>fire-frame-image</option>
              <option>fire-alarm-event</option>
              <option>fire-workorder-event</option>
            </select></div>
          <div class="item"><label>消息状态</label>
            <select class="select" style="width:140px" data-s="status">
              <option value="">全部状态</option>
              <option>已消费</option><option>消费失败</option>
              <option>待消费</option><option>重试中</option><option>最终失败</option>
            </select></div>
          <div class="item"><label>设备</label>
            <input class="input" style="width:170px" data-s="keyword" placeholder="设备名称"></div>
          <button class="btn btn-primary" data-act="search">搜索</button>
          <button class="btn" data-act="reset">重置</button>
          <span class="spacer"></span>
          <button class="btn" data-act="export">导出</button>
        </div>
      </div>

      <div class="card">
        <div class="card-head"><h3>消息明细</h3>
          <span class="spacer"></span>
          <span class="text-small text-muted" id="msgCount"></span></div>
        <div class="card-body" style="padding:0 16px 16px">
          <div class="table-wrap"><table class="data" id="msgTable"></table></div>
          <div class="alert alert-info" style="margin-top:12px">
            消息明细按 Topic 与时间范围检索，单次查询跨度不超过 7 天；重投策略由「消费管道与重投配置」决定，本页只查不改。
          </div>
        </div>
      </div>`;

    function renderTable() {
      const list = MSGS.filter(m =>
        (!state.topic || m.topic === state.topic) &&
        (!state.status || m.status === state.status) &&
        (!state.keyword || m.device.includes(state.keyword)));

      el.querySelector('#msgCount').textContent = '共 ' + list.length + ' 条消息';

      const t = el.querySelector('#msgTable');
      t.innerHTML = `
        <thead><tr>
          <th>消息 ID</th><th>Topic</th><th>设备</th><th class="center">分区/位点</th>
          <th class="center">状态</th><th>失败原因</th><th class="center">重试</th>
          <th class="center">体积</th><th>生成时间</th><th class="center">操作</th>
        </tr></thead>
        <tbody>
          ${list.length ? list.map(m => `<tr>
            <td style="font-family:monospace;font-size:12px">${m.id}</td>
            <td style="font-family:monospace;font-size:11px">${escapeHtml(m.topic)}</td>
            <td class="text-small">${escapeHtml(m.device)}</td>
            <td class="center text-small">${m.partition}/${m.offset}</td>
            <td class="center">${statusTag(m.status)}</td>
            <td class="text-small ${m.reason ? 'text-danger' : ''}">${escapeHtml(m.reason || '—')}</td>
            <td class="center">${m.retry || '—'}</td>
            <td class="center text-small">${formatSize(m.size)}</td>
            <td class="text-small">${escapeHtml(m.gen)}</td>
            <td class="center"><button class="btn-link" data-view="${m.id}">详情</button></td>
          </tr>`).join('') : '<tr class="empty-row"><td colspan="10">无匹配消息</td></tr>'}
        </tbody>`;

      t.querySelectorAll('[data-view]').forEach(b => b.addEventListener('click', () => {
        const m = MSGS.find(x => x.id === b.dataset.view);
        showDetail(m);
      }));
    }

    function formatSize(bytes) {
      if (bytes < 1024) return bytes + ' B';
      if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
      return (bytes / 1024 / 1024).toFixed(1) + ' MB';
    }

    function showDetail(m) {
      openModal({
        title: '消息详情 · ' + m.id,
        size: 'wide',
        hideFooter: true,
        body: `
          <div class="desc-list">
            ${descItem('消息 ID', m.id)}
            ${descItem('Topic', m.topic)}
            ${descItem('消费组', m.group)}
            ${descItem('设备编码', m.device)}
            ${descItem('分区 / 位点', m.partition + ' / ' + m.offset)}
            ${descItem('消息状态', statusTag(m.status))}
            ${descItem('失败原因', m.reason || '—')}
            ${descItem('重试次数', m.retry + ' 次')}
            ${descItem('消息体积', formatSize(m.size))}
            ${descItem('生成时间', m.gen)}
            ${descItem('消费时间', m.deal || '—')}
          </div>

          <div class="card" style="margin-top:14px;margin-bottom:0">
            <div class="card-head"><h3>消息体（原始报文）</h3></div>
            <div class="card-body">
              <div style="background:#f5f7fa;border:1px solid #e4e7ed;border-radius:4px;padding:12px;
                font-family:Consolas,monospace;font-size:12px;color:#476582;overflow-x:auto;line-height:1.7">
                {<br>
                &nbsp;&nbsp;"deviceCode": "${escapeHtml(m.device)}",<br>
                &nbsp;&nbsp;"streamUrl": "http://120.70.98.176:5007/pss/xxx.flv",<br>
                &nbsp;&nbsp;"streamType": "flv",<br>
                &nbsp;&nbsp;"grabTime": "${escapeHtml(m.gen)}"<br>
                }
              </div>
            </div>
          </div>

          ${m.status === '最终失败' ? `
            <div class="alert alert-warning" style="margin-top:14px;margin-bottom:0">
              该消息重试次数已用尽，标记为最终失败。平台不使用死信队列，失败消息在此留档；
              排查后可人工触发重放，或修正上游数据后重新产生消息。
            </div>` : ''}

          <div style="display:flex;gap:10px;justify-content:flex-end;margin-top:16px">
            <button class="btn" data-close>关 闭</button>
          </div>`,
      });
    }

    el.querySelectorAll('[data-s]').forEach(inp => {
      inp.addEventListener('input', () => { state[inp.dataset.s] = inp.value; });
      inp.addEventListener('change', () => { state[inp.dataset.s] = inp.value; });
    });
    el.querySelector('[data-act="search"]').addEventListener('click', renderTable);
    el.querySelector('[data-act="reset"]').addEventListener('click', () => {
      el.querySelectorAll('[data-s]').forEach(i => { i.value = ''; });
      state.topic = ''; state.status = ''; state.keyword = '';
      renderTable();
    });
    el.querySelector('[data-act="export"]').addEventListener('click', () => toast('已导出当前筛选结果', 'info'));

    renderTable();
  }
};
