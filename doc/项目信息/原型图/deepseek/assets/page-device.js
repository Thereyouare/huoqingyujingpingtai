/* 火情预警平台原型 · 设备与策略页面 */

/* ==================== 设备档案 ==================== */
ROUTES.device = {
  title: '设备档案',
  render(el) {
    const state = { page: 1, size: 10, code: '', name: '', areaId: '', online: '', enabled: '' };

    el.innerHTML = `
      <div class="search-bar">
        <div class="search-row">
          <div class="item"><label>设备编码</label>
            <input class="input" style="width:190px" data-s="code" placeholder="模糊搜索"></div>
          <div class="item"><label>设备名称</label>
            <input class="input" style="width:170px" data-s="name" placeholder="模糊搜索"></div>
          <div class="item"><label>所属区域</label>
            <select class="select" style="width:140px" data-s="areaId">
              <option value="">全部</option>
              ${DB.all('areas').map(a => `<option value="${a.id}">${a.name}</option>`).join('')}
            </select></div>
          <div class="item"><label>在线状态</label>
            <select class="select" style="width:110px" data-s="online">
              <option value="">全部</option><option>在线</option><option>离线</option><option>异常</option>
            </select></div>
          <div class="item"><label>启停用</label>
            <select class="select" style="width:100px" data-s="enabled">
              <option value="">全部</option><option>启用</option><option>停用</option>
            </select></div>
          <button class="btn btn-primary" data-act="search">搜索</button>
          <button class="btn" data-act="reset">重置</button>
        </div>
      </div>

      <div class="card">
        <div class="card-head">
          <button class="btn btn-primary" data-act="add">＋ 新增设备</button>
          <button class="btn btn-success" data-act="edit" id="btnEdit" disabled>修改</button>
          <button class="btn btn-danger" data-act="del" id="btnDel" disabled>删除</button>
          <span class="spacer"></span>
          <span class="text-small text-muted" id="devCount"></span>
        </div>
        <div class="card-body" style="padding:0 16px 16px">
          <div class="table-wrap"><table class="data" id="devTable"></table></div>
          <div id="devPager"></div>
        </div>
      </div>`;

    let selectedId = null;

    function filtered() {
      return DB.all('devices').filter(d =>
        (!state.code || d.code.includes(state.code)) &&
        (!state.name || d.name.includes(state.name)) &&
        (!state.areaId || d.areaId === state.areaId) &&
        (!state.online || d.online === state.online) &&
        (!state.enabled || d.enabled === state.enabled)
      );
    }

    function renderTable() {
      const list = filtered();
      const total = list.length;
      const start = (state.page - 1) * state.size;
      const rows = list.slice(start, start + state.size);
      document.getElementById('devCount').textContent = `共 ${total} 台设备`;

      const table = document.getElementById('devTable');
      table.innerHTML = `
        <thead><tr>
          <th style="width:38px" class="center"><input type="checkbox" id="selAll"></th>
          <th>设备编码</th><th>设备名称</th><th>类型</th><th>所属区域</th><th>分组</th>
          <th class="center">在线状态</th><th>最近抽帧</th><th class="center">连续失败</th>
          <th class="center">启停用</th><th class="center" style="width:150px">操作</th>
        </tr></thead>
        <tbody>
          ${rows.length ? rows.map(d => `
            <tr data-id="${d.id}" class="${selectedId === d.id ? 'selected' : ''}">
              <td class="center"><input type="checkbox" data-sel="${d.id}" ${selectedId === d.id ? 'checked' : ''}></td>
              <td style="font-family:monospace;font-size:12px">${escapeHtml(d.code)}</td>
              <td><b>${escapeHtml(d.name)}</b></td>
              <td>${escapeHtml(d.type)}</td>
              <td>${escapeHtml(DB.areaName(d.areaId))}</td>
              <td class="text-small">${escapeHtml(DB.groupNames(d.groupIds))}</td>
              <td class="center">${statusTag(d.online)}</td>
              <td class="text-small">${escapeHtml(d.lastGrab || '—')}</td>
              <td class="center ${d.failCount > 5 ? 'text-danger' : ''}">${d.failCount}</td>
              <td class="center">${statusTag(d.enabled)}</td>
              <td class="center ops">
                <button class="btn-link" data-view="${d.id}">查看</button>
                <button class="btn-link" data-edit="${d.id}">修改</button>
                <button class="btn-link danger" data-del="${d.id}">删除</button>
              </td>
            </tr>`).join('') : `<tr class="empty-row"><td colspan="11">暂无数据</td></tr>`}
        </tbody>`;

      renderPagination(document.getElementById('devPager'), {
        page: state.page, pageSize: state.size, total,
        onChange: (p, s) => { state.page = p; if (s) { state.size = s; } renderTable(); }
      });

      table.querySelectorAll('[data-sel]').forEach(cb => {
        cb.addEventListener('change', e => {
          selectedId = e.target.checked ? e.target.dataset.sel : null;
          document.getElementById('btnEdit').disabled = !selectedId;
          document.getElementById('btnDel').disabled = !selectedId;
          renderTable();
        });
      });
      const selAll = document.getElementById('selAll');
      if (selAll) selAll.addEventListener('change', e => {
        rows.forEach(r => { if (e.target.checked) selectedId = r.id; });
        if (!e.target.checked) selectedId = null;
        renderTable();
      });
      table.querySelectorAll('[data-view]').forEach(b => b.addEventListener('click', () => showDetail(b.dataset.view)));
      table.querySelectorAll('[data-edit]').forEach(b => b.addEventListener('click', () => showForm(b.dataset.edit)));
      table.querySelectorAll('[data-del]').forEach(b => b.addEventListener('click', () => delDevice(b.dataset.del)));
    }

    function showDetail(id) {
      const d = DB.find('devices', id);
      const eff = DB.effectiveStrategy(id);
      openModal({
        title: '设备详情',
        size: 'wide',
        hideFooter: true,
        body: `
          <div class="desc-list">
            ${descItem('设备编号', d.code)}
            ${descItem('设备名称', d.name)}
            ${descItem('设备类型', d.type)}
            ${descItem('所属区域', DB.areaName(d.areaId))}
            ${descItem('安装位置', d.location)}
            ${descItem('经纬度', `${d.lng}, ${d.lat}`)}
            ${descItem('设备分组', DB.groupNames(d.groupIds))}
            ${descItem('启停用', statusTag(d.enabled))}
            ${descItem('在线状态', statusTag(d.online))}
            ${descItem('最近取流', d.lastGrab || '—')}
            ${descItem('连续失败', d.failCount + ' 次')}
            ${descItem('播放地址', `<span style="font-family:monospace;font-size:12px">${escapeHtml(d.url)}</span>`)}
            ${descItem('生效策略', `${eff.strategy ? eff.strategy.id : '—'}（${eff.source}）`, true)}
            ${descItem('备注', d.remark || '—', true)}
          </div>
          <div class="alert alert-info" style="margin-top:14px;margin-bottom:0">
            <b>生效策略说明：</b>设备不直接绑定策略，而是通过「设备 → 设备分组 → 抽帧策略」间接继承。
            当前来源为 <b>${eff.source}</b>，优先级顺序：通道级覆盖 > 分组继承 > 全局默认。
          </div>`,
      });
    }

    function showForm(id) {
      const d = id ? DB.find('devices', id) : null;
      const isEdit = !!d;
      openModal({
        title: isEdit ? '修改设备' : '新增设备',
        size: 'wide',
        body: `<div class="form-grid">
          ${formItem({ label: '设备编号', field: 'code', value: d?.code || '', required: true,
            hint: '全局唯一，建议与视频云侧编号一致', disabled: isEdit })}
          ${formItem({ label: '设备名称', field: 'name', value: d?.name || '', required: true })}
          ${formItem({ label: '设备类型', field: 'type', type: 'select',
            value: d?.type || '枪机', options: ['枪机', '球机', '卡口', '无人机', '瞭望塔'] })}
          ${formItem({ label: '所属区域', field: 'areaId', type: 'select',
            value: d?.areaId || 'AR01', options: DB.all('areas').map(a => ({ value: a.id, label: a.name })) })}
          ${formItem({ label: '安装位置', field: 'location', value: d?.location || '', required: true,
            hint: '用于工单派单时定位' })}
          ${formItem({ label: '经纬度', field: 'lng', value: d?.lng || '', placeholder: '经度，如 106.5123' })}
          ${formItem({ label: '纬度', field: 'lat', value: d?.lat || '', placeholder: '纬度，如 25.3341' })}
          ${formItem({ label: '设备分组', field: 'groupIds', type: 'select',
            value: (d?.groupIds || [])[0] || '',
            options: [{ value: '', label: '不分组' }].concat(DB.all('groups').map(g => ({ value: g.id, label: g.name }))),
            hint: '决定设备继承哪条抽帧策略' })}
          ${formItem({ label: '启停用', field: 'enabled', type: 'select', value: d?.enabled || '启用',
            options: ['启用', '停用'], hint: '停用后不再参与抽帧与告警' })}
          ${formItem({ label: '播放地址', field: 'url', value: d?.url || '',
            hint: '由视频云绑定后回填，此处仅供演示录入' })}
          ${formItem({ label: '备注', field: 'remark', type: 'textarea', value: d?.remark || '', full: true })}
        </div>`,
        onOk: (box) => {
          const f = readForm(box);
          if (!f.code.trim()) { toast('设备编号不能为空', 'error'); return false; }
          if (!f.name.trim()) { toast('设备名称不能为空', 'error'); return false; }
          const dup = DB.all('devices').find(x => x.code === f.code && x.id !== id);
          if (dup) { toast('设备编号已存在', 'error'); return false; }

          const payload = {
            code: f.code.trim(), name: f.name.trim(), type: f.type,
            areaId: f.areaId, location: f.location, lng: f.lng, lat: f.lat,
            groupIds: f.groupIds ? [f.groupIds] : [],
            enabled: f.enabled, url: f.url, remark: f.remark,
          };
          if (isEdit) {
            DB.update('devices', id, payload);
            toast('修改成功');
          } else {
            DB.add('devices', Object.assign({
              id: DB.nextDeviceId(), online: '在线', lastGrab: now(), failCount: 0,
            }, payload));
            toast('新增成功');
          }
          renderTable();
        }
      });
    }

    function delDevice(id) {
      const d = DB.find('devices', id);
      if (!d) return;
      const hasAlarm = DB.all('alarms').some(a => a.deviceId === id && a.status !== '已闭环' && a.status !== '误报');
      if (hasAlarm) { toast('该设备存在未闭环告警，不能删除', 'error'); return; }
      confirmBox(`确定删除设备「${d.name}」吗？`, () => {
        DB.remove('devices', id);
        selectedId = null;
        toast('删除成功');
        renderTable();
      });
    }

    el.querySelectorAll('[data-s]').forEach(inp => {
      inp.addEventListener('input', () => { state[inp.dataset.s] = inp.value; });
      inp.addEventListener('change', () => { state[inp.dataset.s] = inp.value; });
    });
    el.querySelector('[data-act="search"]').addEventListener('click', () => { state.page = 1; renderTable(); });
    el.querySelector('[data-act="reset"]').addEventListener('click', () => {
      el.querySelectorAll('[data-s]').forEach(i => { i.value = ''; state[i.dataset.s] = ''; });
      state.page = 1; renderTable();
    });
    el.querySelector('[data-act="add"]').addEventListener('click', () => showForm(null));
    el.querySelector('[data-act="edit"]').addEventListener('click', () => selectedId && showForm(selectedId));
    el.querySelector('[data-act="del"]').addEventListener('click', () => selectedId && delDevice(selectedId));

    renderTable();
  }
};

/* ==================== 设备分组 ==================== */
ROUTES.group = {
  title: '设备分组',
  render(el) {
    let activeTab = 'basic';   // basic | strategy | devices
    let currentId = DB.all('groups')[0]?.id || null;

    el.innerHTML = `
      <div style="display:grid;grid-template-columns:320px 1fr;gap:16px;align-items:start">
        <div class="card">
          <div class="card-head">
            <h3>分组列表</h3>
            <span class="spacer"></span>
            <button class="btn btn-primary btn-sm" data-act="addGroup">＋ 新增</button>
          </div>
          <div class="card-body" style="padding:8px" id="groupList"></div>
        </div>
        <div class="card">
          <div class="card-head">
            <h3 id="groupTitle">—</h3>
            <span class="spacer"></span>
            <button class="btn btn-sm" data-act="editGroup">修改基本信息</button>
            <button class="btn btn-sm btn-danger" data-act="delGroup">删除分组</button>
          </div>
          <div class="card-body" id="groupDetail"></div>
        </div>
      </div>`;

    function renderList() {
      const box = document.getElementById('groupList');
      const groups = DB.all('groups');
      if (!groups.length) { box.innerHTML = '<div class="empty">暂无分组</div>'; return; }
      box.innerHTML = groups.map(g => `
        <div class="menu-item" data-gid="${g.id}"
          style="color:var(--text-1);border-radius:4px;padding:10px 12px;${g.id === currentId ? 'background:#ecf5ff;color:var(--primary)' : ''}">
          <div style="font-weight:500">${escapeHtml(g.name)}</div>
          <div class="text-small text-muted" style="margin-top:2px">
            ${(g.deviceIds || []).length} 台设备 · ${escapeHtml(g.owner || '未指定')}
          </div>
        </div>`).join('');
      box.querySelectorAll('[data-gid]').forEach(x => {
        x.addEventListener('click', () => { currentId = x.dataset.gid; activeTab = 'basic'; renderList(); renderDetail(); });
      });
    }

    function renderDetail() {
      const g = DB.find('groups', currentId);
      const title = document.getElementById('groupTitle');
      const box = document.getElementById('groupDetail');
      if (!g) { title.textContent = '—'; box.innerHTML = '<div class="empty">请选择一个分组</div>'; return; }
      title.textContent = g.name;

      const st = DB.strategyOfGroup(g.id);
      const devs = (g.deviceIds || []).map(id => DB.find('devices', id)).filter(Boolean);

      box.innerHTML = `
        <div class="tabs">
          <div class="tab ${activeTab === 'basic' ? 'active' : ''}" data-tab="basic">基本信息</div>
          <div class="tab ${activeTab === 'strategy' ? 'active' : ''}" data-tab="strategy">
            抽帧策略 ${st ? '<span class="tag tag-success" style="margin-left:4px">已覆盖</span>' : '<span class="tag tag-warning" style="margin-left:4px">未覆盖</span>'}
          </div>
          <div class="tab ${activeTab === 'devices' ? 'active' : ''}" data-tab="devices">成员设备（${devs.length}）</div>
          <div class="tab ${activeTab === 'inspect' ? 'active' : ''}" data-tab="inspect">巡检执行</div>
        </div>

        ${activeTab === 'basic' ? `
          <div class="desc-list">
            ${descItem('分组名称', g.name)}
            ${descItem('关联责任人', g.owner || '—')}
            ${descItem('启用状态', statusTag(g.status))}
            ${descItem('成员设备数', devs.length + ' 台', true)}
            ${descItem('订阅 Topic', 'fire-video-stream（演示）', true)}
            ${descItem('备注', g.remark || '—', true)}
          </div>` : ''}

        ${activeTab === 'strategy' ? `
          <div class="alert alert-info">
            <b>策略说明：</b>抽帧策略在「通道抽帧策略 &gt; 抽帧策略配置」里<b>按设备分组</b>配置，
            一条策略可覆盖多个分组。本页只展示该分组当前被哪条策略覆盖，抽帧参数请到策略配置页修改。
          </div>
          <div class="desc-list">
            ${descItem('覆盖本分组的策略', st ? st.id : '未被任何策略覆盖')}
            ${descItem('抽帧间隔 / 张数', st ? st.interval + ' 秒 / ' + (st.grabCount === 0 ? '持续' : st.grabCount + ' 张') : '—')}
            ${descItem('识别算法', st && (st.algos || []).length ? st.algos.join('、') : '—', true)}
            ${descItem('绑定告警规则', st && (st.ruleIds || []).length
              ? st.ruleIds.map(rid => (DB.find('alarmRules', rid) || {}).name || rid).join('、') : '—', true)}
          </div>` : ''}

        ${activeTab === 'devices' ? `
          ${devs.length ? `<div class="table-wrap"><table class="data">
            <thead><tr><th>设备编码</th><th>设备名称</th><th class="center">在线状态</th>
              <th>生效策略</th><th class="center">策略来源</th></tr></thead>
            <tbody>${devs.map(d => {
              const eff = DB.effectiveStrategy(d.id);
              return `<tr>
                <td style="font-family:monospace;font-size:12px">${escapeHtml(d.code)}</td>
                <td>${escapeHtml(d.name)}</td>
                <td class="center">${statusTag(d.online)}</td>
                <td>${eff.strategy ? escapeHtml(eff.strategy.id) : '—'}</td>
                <td class="center">${statusTag(eff.source)}</td>
              </tr>`;
            }).join('')}</tbody>
          </table></div>` : '<div class="empty">该分组暂无设备</div>'}` : ''}

        ${activeTab === 'inspect' ? renderInspectTab(g, devs) : ''}
      `;

      box.querySelectorAll('[data-tab]').forEach(t => {
        t.addEventListener('click', () => { activeTab = t.dataset.tab; renderDetail(); });
      });
      // 巡检策略关联：一个分组只关联一条策略（单选）
      const savePol = box.querySelector('[data-act="savePolicy"]');
      if (savePol) savePol.addEventListener('click', () => {
        const sel = box.querySelector('[data-field="policyId"]').value;
        DB.update('groups', g.id, { policyId: sel });
        toast(sel ? '已关联巡检策略' : '已解除关联，该分组不再参与自动巡检');
        renderDetail();
      });
    }

    /* 巡检执行标签页：策略关联 + 执行记录 + 设备级明细 */
    function renderInspectTab(g, devs) {
      // 一个分组只关联一条巡检策略
      const policy = g.policyId ? DB.find('policies', g.policyId) : null;
      const allPolicies = DB.all('policies') || [];

      // 执行记录（按策略的巡检时间生成）
      const execs = policy ? Array.from({ length: Math.min(policy.inspectTimes, 3) }, (_, i) => {
        const hit = devs.filter(d => d.failCount >= policy.failThreshold || d.online === '离线').length;
        return {
          round: i + 1,
          time: i === 0 ? (policy.lastRun || '待执行') : '待执行',
          checked: devs.length,
          hit: i === 0 ? hit : 0,
          orders: i === 0 ? hit : 0,
          cost: i === 0 ? '1.2 秒' : '—',
        };
      }) : [];

      // 设备级明细
      const details = devs.map(d => {
        const abnormal = d.online !== '在线';
        const hit = policy ? (d.failCount >= policy.failThreshold || d.online === '离线') : false;
        return {
          dev: d,
          failCount: d.failCount || 0,
          offlineMin: abnormal ? 45 : 0,
          hit: hit,
          orderNo: hit ? 'WO2026111900' + d.id.slice(-1) : '—',
        };
      });

      return `
        <div class="alert alert-info">
          <b>一个分组只能关联一条巡检策略</b>（策略与分组是一对多：一条策略可被多个分组关联）。
          巡检按策略设定的开始时间、间隔与次数执行，命中后统一生成设备类工单。
        </div>

        <div class="form-grid" style="grid-template-columns:1fr">
          ${formItem({ label: '关联巡检策略', field: 'policyId', type: 'select',
            value: g.policyId || '',
            options: [{ value: '', label: '不关联（不参与自动巡检）' }].concat(
              allPolicies.map(p => ({ value: p.id, label: p.name }))),
            hint: '请到「设备自动巡检」中创建与管理策略' })}
        </div>
        <div class="mt-12">
          <button class="btn btn-primary" data-act="savePolicy">保存关联</button>
        </div>

        ${policy ? `
        <div class="desc-list" style="margin-top:16px">
          ${descItem('判定方式', escapeHtml(policy.judgeMode))}
          ${descItem('巡检时间', policy.startTime + ' 起 · 每 ' + policy.intervalMinutes + ' 分 · ' + policy.inspectTimes + ' 次')}
          ${descItem('重复抑制窗口', policy.suppressHours + ' 小时')}
        </div>` : ''}

        <div class="stat-row" style="grid-template-columns:repeat(3,1fr);margin-top:16px">
          <div class="stat-card ${policy ? 'success' : 'warning'}"><div class="label">关联策略</div>
            <div class="value" style="font-size:16px">${policy ? escapeHtml(policy.name) : '未关联'}</div></div>
          <div class="stat-card"><div class="label">今日巡检轮次</div>
            <div class="value">${execs.length}<small>次</small></div></div>
          <div class="stat-card warning"><div class="label">命中设备</div>
            <div class="value">${details.filter(x => x.hit).length}<small>台</small></div></div>
        </div>

        <div class="card-head" style="border:none;padding:18px 0 8px"><h3>执行记录</h3></div>
        <div class="table-wrap"><table class="data">
          <thead><tr><th>轮次</th><th>执行时间</th><th class="center">巡检设备数</th>
            <th class="center">命中数</th><th class="center">生成工单</th><th class="center">耗时</th></tr></thead>
          <tbody>${execs.length ? execs.map(e => `<tr>
            <td class="center">第 ${e.round} 轮</td>
            <td class="text-small">${escapeHtml(e.time)}</td>
            <td class="center">${e.checked}</td>
            <td class="center ${e.hit ? 'text-danger' : ''}">${e.hit || '—'}</td>
            <td class="center">${e.orders || '—'}</td>
            <td class="center">${e.cost}</td>
          </tr>`).join('') : '<tr class="empty-row"><td colspan="6">未关联巡检策略</td></tr>'}</tbody>
        </table></div>

        <div class="card-head" style="border:none;padding:18px 0 8px"><h3>设备级巡检明细（最近一次）</h3></div>
        <div class="table-wrap"><table class="data">
          <thead><tr><th>设备</th><th class="center">在线状态</th><th class="center">连续失败</th>
            <th class="center">离线时长</th><th class="center">是否命中</th>
            <th>处理结果</th><th>生成工单</th></tr></thead>
          <tbody>${details.length ? details.map(x => `<tr>
            <td><b>${escapeHtml(x.dev.name)}</b></td>
            <td class="center">${statusTag(x.dev.online)}</td>
            <td class="center ${x.failCount >= 5 ? 'text-danger' : ''}">${x.failCount}</td>
            <td class="center">${x.offlineMin ? x.offlineMin + ' 分钟' : '—'}</td>
            <td class="center">${x.hit ? '<span class="tag tag-danger">已命中</span>'
              : '<span class="tag tag-success">正常</span>'}</td>
            <td class="text-small">${x.hit ? '生成设备类工单' : '—'}</td>
            <td class="text-small" style="font-family:monospace">${x.orderNo}</td>
          </tr>`).join('') : '<tr class="empty-row"><td colspan="7">该分组暂无设备</td></tr>'}</tbody>
        </table></div>`;
    }

    function showGroupForm(id) {
      openModal({
        title: g ? '修改分组' : '新增分组',
        body: `<div class="form-grid">
          ${formItem({ label: '分组名称', field: 'name', value: g?.name || '', required: true,
            full: true, hint: '分组名称唯一' })}
          ${formItem({ label: '关联责任人', field: 'owner', value: g?.owner || '',
            hint: '工单派单时优先匹配该责任人' })}
          ${formItem({ label: '启用状态', field: 'status', type: 'select', value: g?.status || '启用',
            options: ['启用', '停用'] })}
          ${formItem({ label: '备注', field: 'remark', value: g?.remark || '' })}
        </div>`,
        onOk: (box) => {
          const f = readForm(box);
          if (!f.name.trim()) { toast('分组名称不能为空', 'error'); return false; }
          if (g) {
            DB.update('groups', id, f);
            toast('修改成功');
          } else {
            const ng = DB.add('groups', Object.assign({ id: DB.nextGroupId(), deviceIds: [] }, f));
            currentId = ng.id;
            toast('新增成功');
          }
          renderList(); renderDetail();
        }
      });
    }

    el.querySelector('[data-act="addGroup"]').addEventListener('click', () => showGroupForm(null));
    el.querySelector('[data-act="editGroup"]').addEventListener('click', () => currentId && showGroupForm(currentId));
    el.querySelector('[data-act="delGroup"]').addEventListener('click', () => {
      const g = DB.find('groups', currentId);
      if (!g) return;
      if ((g.deviceIds || []).length) { toast('分组下还有设备，请先解绑', 'error'); return; }
      confirmBox(`确定删除分组「${g.name}」吗？`, () => {
        DB.remove('groups', currentId);
        currentId = DB.all('groups')[0]?.id || null;
        toast('删除成功');
        renderList(); renderDetail();
      });
    });

    renderList();
    renderDetail();
  }
};
