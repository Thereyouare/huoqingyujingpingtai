/* 火情预警平台原型 · 设备在线直播（补充页面） */
ROUTES.live = {
  title: '设备在线直播',
  render(el) {
    let currentId = DB.all('devices')[0]?.id;
    const online = DB.all('devices').filter(d => d.online === '在线');

    function renderAll() {
      const dev = DB.find('devices', currentId);
      el.innerHTML = `
        <div style="display:grid;grid-template-columns:260px 1fr;gap:16px;align-items:start">
          <div class="card">
            <div class="card-head"><h3>在线设备</h3><span class="spacer"></span>
              <span class="text-small text-muted">${online.length} 路</span></div>
            <div class="card-body" style="padding:8px" id="liveList"></div>
          </div>
          <div class="card">
            <div class="card-head"><h3>${escapeHtml(dev ? dev.name : '—')}</h3>
              <span class="spacer"></span>
              <span class="text-small text-muted">${dev ? escapeHtml(dev.location) : ''}</span></div>
            <div class="card-body">
              <div style="height:360px;border-radius:4px;background:linear-gradient(135deg,#1a2332,#2a3b52);
                display:flex;flex-direction:column;align-items:center;justify-content:center;color:#8ba3c7;gap:12px">
                <div style="font-size:42px;opacity:.5">▶</div>
                <div style="font-size:13px">实时画面占位（原型无真实视频源）</div>
                <div style="font-size:12px;color:#5a7ba6">${dev ? escapeHtml(dev.url) : ''}</div>
              </div>
              <div class="form-grid" style="grid-template-columns:repeat(3,1fr);margin-top:16px">
                ${formItem({ label: '清晰度', field: 'q', type: 'select', options: ['标清', '高清'] })}
                ${formItem({ label: '播放时长上限（分钟）', field: 't', type: 'number', value: 10 })}
                ${formItem({ label: '操作', field: 'o', value: '截图 / 重新申请地址', disabled: true })}
              </div>
              <div class="alert alert-info" style="margin-top:12px">
                播放地址有时效，过期需重新申请；多路同时观看时按需降码率，避免拖垮取流通道。
              </div>
            </div>
          </div>
        </div>`;

      const list = document.getElementById('liveList');
      list.innerHTML = online.map(d => `
        <div class="menu-item" data-dev="${d.id}" style="color:var(--text-1);border-radius:4px;padding:10px;
          ${d.id === currentId ? 'background:#ecf5ff;color:var(--primary)' : ''}">
          <div style="font-weight:500">${escapeHtml(d.name)}</div>
          <div class="text-small text-muted" style="margin-top:2px">${escapeHtml(DB.areaName(d.areaId))}</div>
        </div>`).join('') || '<div class="empty">暂无在线设备</div>';
      list.querySelectorAll('[data-dev]').forEach(x => x.addEventListener('click', () => {
        currentId = x.dataset.dev; renderAll();
      }));
    }
    renderAll();
  }
};
