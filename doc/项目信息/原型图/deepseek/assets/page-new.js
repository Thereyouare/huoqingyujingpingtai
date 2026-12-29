/* 火情预警平台原型 · 工作台 / 火情告警 / 火情工单 / 算法结果（新结构） */

/* ==================== 工作台 · 我的待办 ==================== */

/* ==================== 工作台 · 态势总览 ==================== */
ROUTES.overview = {
  title: '态势总览',
  render(el) {
    const devices = DB.all('devices');
    const online = devices.filter(d => d.online === '在线').length;
    const alarms = DB.all('alarms');
    const wos = DB.all('workOrders');
    const cnt = s => wos.filter(w => w.status === s).length;

    el.innerHTML = `
      <h2 class="page-title">态势总览</h2>
      <p class="page-desc">当日火情态势与设备在线情况，只读展示，默认每分钟刷新。</p>

      <div class="stat-row">
        <div class="stat-card"><div class="label">今日告警量</div><div class="value">${alarms.length}<small>条</small></div></div>
        <div class="stat-card success"><div class="label">今日已闭环</div>
          <div class="value">${alarms.filter(a => a.status === '已闭环').length}<small>条</small></div></div>
        <div class="stat-card ${online === devices.length ? 'success' : 'warning'}">
          <div class="label">设备在线率</div>
          <div class="value">${devices.length ? Math.round(online / devices.length * 100) : 0}<small>%</small></div></div>
        <div class="stat-card"><div class="label">待办工单</div>
          <div class="value">${cnt('待派发') + cnt('待处理') + cnt('待审核')}<small>单</small></div></div>
      </div>

      <div style="display:grid;grid-template-columns:1.2fr 1fr;gap:16px">
        <div class="card">
          <div class="card-head"><h3>工单处置进度</h3></div>
          <div class="card-body">
            ${[['待派单', cnt('待派发'), '#e6a23c'], ['处理中', cnt('待处理'), '#409eff'],
               ['待审核', cnt('待审核'), '#e6a23c'], ['已完成', cnt('已完成') + cnt('已闭环'), '#67c23a']]
              .map(([n, v, c]) => `
              <div style="margin-bottom:12px">
                <div style="display:flex;justify-content:space-between;font-size:13px;margin-bottom:4px">
                  <span>${n}</span><span><b>${v}</b> 单</span></div>
                <div style="height:8px;background:#f0f0f0;border-radius:4px;overflow:hidden">
                  <div style="height:100%;width:${wos.length ? (v / wos.length * 100) : 0}%;background:${c}"></div>
                </div>
              </div>`).join('')}
          </div>
        </div>

        <div class="card">
          <div class="card-head"><h3>设备状态分布</h3></div>
          <div class="card-body">
            ${['在线', '异常', '离线'].map(st => {
              const n = devices.filter(d => d.online === st).length;
              const color = st === '在线' ? '#67c23a' : st === '异常' ? '#e6a23c' : '#909399';
              return `<div style="display:flex;align-items:center;gap:10px;margin-bottom:10px">
                <span style="width:8px;height:8px;border-radius:50%;background:${color}"></span>
                <span style="flex:1;font-size:13px">${st}</span>
                <b>${n}</b><span class="text-muted text-small">台</span></div>`;
            }).join('')}
            <div class="alert alert-info" style="margin-top:16px;margin-bottom:0">
              火情热力：按设备经纬度聚合展示，无经纬度的设备不参与。
            </div>
          </div>
        </div>
      </div>`;
  }
};

/* ==================== 火情告警 · 告警记录 ==================== */
ROUTES.alarmRecord = {
  title: '告警记录',
  render(el) {
    const state = { status: '待确认', keyword: '' };

    el.innerHTML = `
      <div class="alert alert-info">
        <b>告警记录：</b>接收识别结论并判定是否构成火情。<b>待确认的告警都在这里处理</b>——可查看现场画面与判定依据、
        执行确认或标记误报。确认后自动生成工单，并<b>按设备所属分组的负责人直接派发</b>。
      </div>

      <div class="search-bar"><div class="search-row">
        <div class="item"><label>告警状态</label>
          <select class="select" style="width:130px" data-s="status">
            <option value="">全部</option><option>待确认</option><option>已派发</option><option>已闭环</option><option>误报</option>
          </select></div>
        <div class="item"><label>编号/设备</label>
          <input class="input" style="width:180px" data-s="keyword" placeholder="模糊搜索"></div>
        <button class="btn btn-primary" data-act="search">搜索</button>
        <button class="btn" data-act="reset">重置</button>
      </div></div>

      <div class="card">
        <div class="card-head"><h3>告警列表</h3><span class="spacer"></span>
          <span class="text-small text-muted" id="arCount"></span></div>
        <div class="card-body" style="padding:0 16px 16px">
          <div class="table-wrap"><table class="data" id="arTable"></table></div>
        </div>
      </div>`;

    function filtered() {
      return DB.all('alarms').filter(a => {
        const dev = DB.find('devices', a.deviceId);
        // 已归档（已闭环 / 误报）不在告警记录列表中出现，归「告警归档」页管理
        const inScope = a.status === '待确认' || a.status === '已派发';
        if (!inScope) return false;
        if (state.status && a.status !== state.status) return false;
        if (state.keyword) {
          const kw = state.keyword;
          if (!(a.id.includes(kw) || (dev && dev.name.includes(kw)))) return false;
        }
        return true;
      }).sort((a, b) => {
        if (a.status === '待确认' && b.status !== '待确认') return -1;
        if (b.status === '待确认' && a.status !== '待确认') return 1;
        return (a.level === '紧急' ? 0 : a.level === '重要' ? 1 : 2) -
               (b.level === '紧急' ? 0 : b.level === '重要' ? 1 : 2);
      });
    }

    function renderTable() {
      const list = filtered();
      el.querySelector('#arCount').textContent = '共 ' + list.length + ' 条';
      const t = el.querySelector('#arTable');
      t.innerHTML = `
        <thead><tr><th>告警编号</th><th class="center">等级</th><th>设备</th><th>设备分组</th><th>区域</th>
          <th>发生时间</th><th class="center">置信度</th><th class="center">判定</th>
          <th class="center">状态</th><th class="center" style="width:180px">操作</th></tr></thead>
        <tbody>${list.length ? list.map(a => `<tr>
          <td style="font-family:monospace;font-size:12px">${a.id}</td>
          <td class="center">${levelTag(a.level)}</td>
          <td>${escapeHtml(DB.deviceName(a.deviceId))}</td>
          <td class="text-small">${escapeHtml(DB.deviceGroups(a.deviceId))}</td>
          <td>${escapeHtml(DB.areaName(a.areaId))}</td>
          <td class="text-small">${escapeHtml(a.time)}</td>
          <td class="center">${a.confidence}</td>
          <td class="center text-small">${escapeHtml(a.judge)}</td>
          <td class="center">${statusTag(a.status)}</td>
          <td class="center ops">
            <button class="btn-link" data-view="${a.id}">详情</button>
            ${a.status === '待确认' ? `<button class="btn-link" data-confirm="${a.id}">确认</button>
              <button class="btn-link danger" data-mis="${a.id}">误报</button>` : ''}
            ${a.workOrderId ? `<button class="btn-link" data-wo="${a.workOrderId}">工单</button>` : ''}
          </td></tr>`).join('') : '<tr class="empty-row"><td colspan="10">暂无记录</td></tr>'}</tbody>`;

      t.querySelectorAll('[data-view]').forEach(b => b.addEventListener('click', () => showAlarmDetail(b.dataset.view)));
      t.querySelectorAll('[data-confirm]').forEach(b => b.addEventListener('click', () => openConfirm(b.dataset.confirm)));
      t.querySelectorAll('[data-mis]').forEach(b => b.addEventListener('click', () => openMisreport(b.dataset.mis)));
      t.querySelectorAll('[data-wo]').forEach(b => b.addEventListener('click', () => showWorkOrderDetail(b.dataset.wo)));
    }

    /* 详情：画面窗口为命中那一帧的单帧快照 */
    function showAlarmDetail(id) {
      const a = DB.find('alarms', id);
      openModal({
        title: '告警详情 · ' + a.id,
        size: 'wide', hideFooter: true,
        body: `
          <div class="desc-list">
            ${descItem('告警编号', a.id)}
            ${descItem('告警等级', levelTag(a.level))}
            ${descItem('设备', escapeHtml(DB.deviceName(a.deviceId)))}
            ${descItem('设备分组', escapeHtml(DB.deviceGroups(a.deviceId)))}
            ${descItem('区域', DB.areaName(a.areaId))}
            ${descItem('发生时间', a.time)}
            ${descItem('置信度', a.confidence)}
            ${descItem('判定结果', a.judge)}
            ${descItem('当前状态', statusTag(a.status))}
            ${a.confirmNote ? descItem('确认意见', escapeHtml(a.confirmNote), true) : ''}
            ${a.misReportReason ? descItem('误报原因', a.misReportReason) : ''}
            ${descItem('判定依据', escapeHtml(a.basis), true)}
          </div>
          <div class="card" style="margin-top:14px;margin-bottom:0">
            <div class="card-head"><h3>画面窗口</h3><span class="spacer"></span>
              <span class="text-small text-muted">命中帧快照（单帧）</span></div>
            <div class="card-body">
              <div style="max-width:420px">
                <div style="position:relative;width:100%;height:236px;border:1px solid #e4e7ed;
                  border-radius:4px;overflow:hidden;background:linear-gradient(135deg,#e8eef5,#f5f7fa)">
                  <div style="position:absolute;inset:0;display:flex;align-items:center;justify-content:center;
                    color:#c0c4cc;font-size:12px">命中帧快照</div>
                  <div style="position:absolute;right:12%;top:22%;width:26%;height:30%;
                    border:2px solid #f56c6c;border-radius:2px;box-sizing:border-box"></div>
                </div>
                <div style="margin-top:8px;font-size:12px;color:#606266;line-height:1.8">
                  <div>帧编号：<span style="font-family:monospace">${escapeHtml(a.frameNo || '—')}</span></div>
                  <div>抽帧时间：${escapeHtml(a.frameTime || a.time)}</div>
                  <div style="word-break:break-all">存储路径：${escapeHtml(a.framePath || '—')}</div>
                  <div>识别框位置：${escapeHtml(a.bbox || '—')}</div>
                </div>
              </div>
            </div>
          </div>
          ${a.status === '待确认' ? `
            <div style="display:flex;gap:10px;justify-content:flex-end;margin-top:16px">
              <button class="btn" data-act="mis">标记误报</button>
              <button class="btn btn-primary" data-act="confirm">确认告警</button>
            </div>` : ''}`,
      });
      const modal = document.querySelector('.modal-mask:last-child');
      const c = modal.querySelector('[data-act="confirm"]');
      if (c) c.addEventListener('click', () => { modal.remove(); openConfirm(id); });
      const m = modal.querySelector('[data-act="mis"]');
      if (m) m.addEventListener('click', () => { modal.remove(); openMisreport(id); });
    }

    /* 确认：只保留确认意见；工单按设备所属分组负责人自动派发 */
    function openConfirm(id) {
      const a = DB.find('alarms', id);
      const dev = DB.find('devices', a.deviceId);
      const group = DB.deviceGroup(a.deviceId);
      if (!group) {
        toast('该设备尚未归属任何设备分组，无法确定负责人，请先在设备分组中配置', 'error');
        return;
      }
      if (!(group.ownerUserIds || []).length) {
        toast('分组「' + group.name + '」未配置负责人，无法自动派发，请先补充负责人', 'error');
        return;
      }
      openModal({
        title: '确认告警 ' + a.id,
        body: `<div class="alert alert-info">
            确认后自动生成火情处置工单，并按<b>设备所属分组负责人</b>直接派发，工单状态为「待接单」。
            工单不能手工创建，唯一入口就是这里。
          </div>
          <div class="desc-list" style="margin-bottom:12px">
            ${descItem('设备分组', escapeHtml(group.name))}
            ${descItem('分组负责人', escapeHtml(group.owner || '—'))}
            ${descItem('负责人账号', escapeHtml(group.ownerAccount || '—'))}
            ${descItem('联系电话', escapeHtml(group.ownerPhone || '—'))}
          </div>
          <div class="form-grid" style="grid-template-columns:1fr">
            ${formItem({ label: '确认意见', field: 'note', type: 'textarea', required: true,
              placeholder: '请说明现场判断依据，如：画面确有明火，位于东南坡' })}
          </div>`,
        okText: '确认并生成工单',
        onOk: (box) => {
          const f = readForm(box);
          if (!f.note.trim()) { toast('确认意见不能为空', 'error'); return false; }
          const me = DB.data.currentUser;
          const wo = {
            id: DB.nextWoId(), type: '火情处置', level: a.level, source: '告警', sourceId: id,
            title: (dev ? dev.name : '') + ' 确认火情处置', unit: DB.areaName(a.areaId),
            assignee: group.owner, assigneeAccount: group.ownerAccount,
            dispatcher: '系统自动派发', status: '待接单', createdAt: now(), dispatchedAt: now(),
            deadline: 120, transferReason: '', signIn: false, disposeNote: '', photos: 0,
            fireState: '', fireArea: '', measure: '', needSupport: false,
            reviewNote: '', reviewer: '', reviewedAt: '',
            traces: [
              { node: '生成', by: me ? me.name : '系统', at: now(),
                content: '由告警 ' + id + ' 确认后自动生成' },
              { node: '派发', by: '系统', at: now(),
                content: '按设备分组「' + group.name + '」负责人自动派发给 ' + group.owner },
            ],
          };
          DB.add('workOrders', wo);
          DB.update('alarms', id, { status: '已派发', confirmNote: f.note, workOrderId: wo.id });
          toast('已确认，工单 ' + wo.id + ' 已派发给 ' + group.owner);
          renderTable();
        }
      });
    }

    function openMisreport(id) {
      openModal({
        title: '标记误报',
        body: `<div class="form-grid" style="grid-template-columns:1fr">
          ${formItem({ label: '误报原因', field: 'reason', type: 'select', required: true,
            options: ['光影', '烟尘', '动物', '杂物', '画面遮挡', '其他'] })}
          ${formItem({ label: '补充说明', field: 'note', type: 'textarea', placeholder: '选「其他」时必填' })}
        </div>`,
        onOk: (box) => {
          const f = readForm(box);
          if (f.reason === '其他' && !f.note.trim()) {
            toast('选「其他」时必须填写补充说明', 'error'); return false;
          }
          DB.update('alarms', id, { status: '误报', misReportReason: f.reason, confirmNote: f.note });
          toast('已标记为误报，该告警已归档');
          renderTable();
        }
      });
    }

    el.querySelectorAll('[data-s]').forEach(inp => {
      inp.addEventListener('input', () => { state[inp.dataset.s] = inp.value; });
      inp.addEventListener('change', () => { state[inp.dataset.s] = inp.value; });
    });
    el.querySelector('[data-act="search"]').addEventListener('click', renderTable);
    el.querySelector('[data-act="reset"]').addEventListener('click', () => {
      el.querySelectorAll('[data-s]').forEach(i => { i.value = ''; });
      state.status = ''; state.keyword = ''; renderTable();
    });
    renderTable();
  }
};

/* ==================== 算法网关 · 算法结果 ==================== */
ROUTES.aiResult = {
  title: '算法结果',
  render(el) {
    // 数据统一放在 db.js 的 aiResults，告警规则的「告警类型」下拉要读同一份，避免两处定义不一致
    const RESULTS = DB.all('aiResults');
    const state = { algo: '', type: '', keyword: '' };

    el.innerHTML = `
      <div class="alert alert-info">
        <b>本功能只录入结果类型，不决定告警等级。</b>一种算法可有多条结果；结果与告警等级的对应关系在
        「火情告警 > 告警规则配置 > 算法结果映射」中配置。
      </div>

      <div class="search-bar"><div class="search-row">
        <div class="item"><label>所属算法</label>
          <select class="select" style="width:170px" data-s="algo">
            <option value="">全部</option>
            ${DB.all('algos').map(a => `<option value="${escapeHtml(a.name)}">${escapeHtml(a.name)}</option>`).join('')}
          </select></div>
        <div class="item"><label>结果类型</label>
          <select class="select" style="width:130px" data-s="type">
            <option value="">全部</option><option>火情类</option><option>烟雾类</option>
            <option>非火情类</option><option>其他</option>
          </select></div>
        <div class="item"><label>编码/名称</label>
          <input class="input" style="width:170px" data-s="keyword" placeholder="模糊搜索"></div>
        <button class="btn btn-primary" data-act="search">搜索</button>
        <button class="btn" data-act="reset">重置</button>
      </div></div>

      <div class="toolbar">
        <button class="btn btn-primary" data-act="add">＋ 录入算法结果</button>
        <span class="spacer"></span>
        <span class="text-small text-muted" id="airCount"></span>
      </div>

      <div class="card"><div class="card-body" style="padding:0 16px 16px">
        <div class="table-wrap"><table class="data" id="airTable"></table></div>
        <div class="alert alert-warning" style="margin-top:12px">
          已被告警规则引用的结果不允许停用与删除，需先在规则中解除关联。
        </div>
      </div></div>`;

    function filtered() {
      return RESULTS.filter(r => {
        if (state.algo && r.algo !== state.algo) return false;
        if (state.type && r.type !== state.type) return false;
        if (state.keyword) {
          const kw = state.keyword;
          if (!(String(r.code).includes(kw) || String(r.name).includes(kw))) return false;
        }
        return true;
      });
    }

    function renderTable() {
      const list = filtered();
      el.querySelector('#airCount').textContent = '共 ' + list.length + ' 条结果';
      el.querySelector('#airTable').innerHTML = `
        <thead><tr><th>所属算法</th><th>结果编码</th><th>结果名称</th>
          <th class="center">结果类型</th><th>含义说明</th>
          <th class="center">关联规则数</th><th class="center">状态</th>
          <th class="center" style="width:180px">操作</th></tr></thead>
        <tbody>${list.length ? list.map(r => `<tr>
          <td class="text-small">${escapeHtml(r.algo)}</td>
          <td style="font-family:monospace;font-size:12px">${escapeHtml(r.code)}</td>
          <td><b>${escapeHtml(r.name)}</b></td>
          <td class="center"><span class="tag tag-info">${escapeHtml(r.type)}</span></td>
          <td class="text-small">${escapeHtml(r.desc)}</td>
          <td class="center ${r.rules ? '' : 'text-muted'}">${r.rules || '—'}</td>
          <td class="center">${statusTag(r.status)}</td>
          <td class="center ops">
            <button class="btn-link" data-edit="${escapeHtml(r.id)}">修改</button>
            <button class="btn-link" data-toggle="${escapeHtml(r.id)}">${r.status === '启用' ? '停用' : '启用'}</button>
            <button class="btn-link danger" data-del="${escapeHtml(r.id)}">删除</button>
          </td>
        </tr>`).join('') : '<tr class="empty-row"><td colspan="8">没有符合条件的结果</td></tr>'}</tbody>`;

      el.querySelectorAll('[data-edit]').forEach(b =>
        b.addEventListener('click', () => toast('修改表单（演示）', 'info')));

      el.querySelectorAll('[data-toggle]').forEach(b => b.addEventListener('click', () => {
        const r = DB.find('aiResults', b.dataset.toggle);
        if (r.status === '启用') {
          const owner = DB.takenByRuleName(r.algo, r.code);
          if (owner) {
            toast('该结果已被规则「' + owner + '」引用，不能停用，请先解除关联', 'error');
            return;
          }
        }
        DB.update('aiResults', r.id, { status: r.status === '启用' ? '停用' : '启用' });
        toast(r.status === '启用' ? '已停用' : '已启用');
        renderTable();
      }));

      el.querySelectorAll('[data-del]').forEach(b => b.addEventListener('click', () => {
        const r = DB.find('aiResults', b.dataset.del);
        const owner = DB.takenByRuleName(r.algo, r.code);
        if (owner) {
          toast('该结果已被规则「' + owner + '」引用，不能删除，请先解除关联', 'error');
          return;
        }
        confirmBox('确定删除结果「' + r.name + '（' + r.code + '）」吗？删除后不可恢复。', () => {
          DB.remove('aiResults', r.id);
          toast('已删除');
          renderTable();
        });
      }));
    }

    el.querySelectorAll('[data-s]').forEach(inp => {
      inp.addEventListener('input', () => { state[inp.dataset.s] = inp.value; });
      inp.addEventListener('change', () => { state[inp.dataset.s] = inp.value; });
    });
    el.querySelector('[data-act="search"]').addEventListener('click', renderTable);
    el.querySelector('[data-act="reset"]').addEventListener('click', () => {
      el.querySelectorAll('[data-s]').forEach(i => { i.value = ''; });
      state.algo = ''; state.type = ''; state.keyword = '';
      renderTable();
    });

    el.querySelector('[data-act="add"]').addEventListener('click', () => {
      openModal({
        title: '录入算法结果',
        body: `<div class="form-grid">
          ${formItem({ label: '所属算法', field: 'algo', type: 'select', required: true,
            options: DB.all('algos').map(a => a.name) })}
          ${formItem({ label: '结果编码', field: 'code', required: true,
            hint: '算法实际返回的编码值，同一算法下唯一' })}
          ${formItem({ label: '结果名称', field: 'name', required: true, hint: '便于识别的中文名' })}
          ${formItem({ label: '结果类型', field: 'type', type: 'select',
            options: ['火情类', '烟雾类', '非火情类', '其他'] })}
          ${formItem({ label: '含义说明', field: 'desc', type: 'textarea', full: true })}
        </div>`,
        onOk: (box) => {
          const f = readForm(box);
          if (!f.code.trim() || !f.name.trim()) { toast('结果编码与名称不能为空', 'error'); return false; }
          toast('已录入，可到告警规则配置中关联告警等级');
        }
      });
    });

    renderTable();
  }
};
