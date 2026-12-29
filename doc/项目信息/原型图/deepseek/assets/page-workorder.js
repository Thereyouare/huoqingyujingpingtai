/* 火情预警平台原型 · 工单页面 */

/* 工单详情（我的工单与工单总览共用） */
function showWorkOrderDetail(id, opts = {}) {
  const wo = DB.find('workOrders', id);
  if (!wo) return;
  const alarm = wo.sourceId ? DB.find('alarms', wo.sourceId) : null;
  const me = DB.data.currentUser;

  const canDispose = ['待处置', '处理中', '已退回'].includes(wo.status) &&
    (wo.assignee === me.name || me.role === '管理员' || !wo.assignee);
  const canReview = ['待复核'].includes(wo.status) &&
    (me.role === '复核人' || me.role === '管理员');

  openModal({
    title: `工单详情 · ${wo.id}`,
    size: 'wide',
    hideFooter: true,
    body: `
      <div class="desc-list">
        ${descItem('工单号', wo.id)}
        ${descItem('工单类型', `<span class="tag tag-primary">${escapeHtml(wo.type)}</span>`)}
        ${descItem('紧急程度', levelTag(wo.level))}
        ${descItem('当前状态', statusTag(wo.status))}
        ${descItem('来源', wo.source)}
        ${descItem('来源单号', wo.sourceId || '—')}
        ${descItem('责任单位', wo.unit)}
        ${descItem('责任人', wo.assignee || '未派发')}
        ${descItem('创建时间', wo.createdAt)}
        ${descItem('剩余时限', wo.status === '已闭环' ? '—'
          : `<span class="${remainingMins(wo) < 0 ? 'text-danger' : ''}">${remainText(wo)}</span>`)}
        ${descItem('工单标题', escapeHtml(wo.title), true)}
      </div>

      ${alarm ? `
        <div class="card" style="margin-top:14px;margin-bottom:0">
          <div class="card-head"><h3>关联告警</h3></div>
          <div class="card-body" style="padding:12px 16px">
            <div class="desc-list">
              ${descItem('告警编号', alarm.id)}
              ${descItem('告警等级', levelTag(alarm.level))}
              ${descItem('发生时间', alarm.time)}
              ${descItem('置信度', alarm.confidence)}
              ${descItem('判定依据', escapeHtml(alarm.basis), true)}
              ${alarm.confirmNote ? descItem('确认意见', escapeHtml(alarm.confirmNote), true) : ''}
            </div>
          </div>
        </div>` : ''}

      ${wo.signIn || wo.disposeNote ? `
        <div class="card" style="margin-top:14px;margin-bottom:0">
          <div class="card-head"><h3>处置记录</h3></div>
          <div class="card-body" style="padding:12px 16px">
            <div class="desc-list">
              ${descItem('现场签到', wo.signIn ? '已签到' : '未签到')}
              ${descItem('现场照片', wo.photos + ' 张')}
              ${descItem('火情现状', wo.fireState || '—')}
              ${descItem('过火面积', wo.fireArea ? wo.fireArea + ' 亩' : '—')}
              ${descItem('处置措施', wo.measure || '—')}
              ${descItem('需要增援', wo.needSupport ? '是' : '否')}
              ${descItem('处置说明', escapeHtml(wo.disposeNote || '—'), true)}
            </div>
          </div>
        </div>` : ''}

      ${wo.reviewNote ? `
        <div class="alert alert-success" style="margin-top:14px">
          <b>复核结论：</b>${escapeHtml(wo.reviewNote)}（${escapeHtml(wo.reviewer)} ${wo.reviewedAt}）
        </div>` : ''}

      <div class="card" style="margin-top:14px;margin-bottom:0">
        <div class="card-head"><h3>处理留痕</h3></div>
        <div class="card-body" style="padding:12px 16px">
          <div style="border-left:2px solid #e4e7ed;padding-left:16px">
            ${(wo.traces || []).map(t => `
              <div style="position:relative;padding-bottom:12px">
                <span style="position:absolute;left:-21px;top:5px;width:8px;height:8px;border-radius:50%;
                  background:#409eff"></span>
                <div style="font-size:13px"><b>${escapeHtml(t.node)}</b>
                  <span class="text-muted text-small"> · ${escapeHtml(t.by)} · ${escapeHtml(t.at)}</span></div>
                <div class="text-small text-muted" style="margin-top:2px">${escapeHtml(t.content)}</div>
              </div>`).join('')}
          </div>
        </div>
      </div>

      <div style="display:flex;gap:10px;justify-content:flex-end;margin-top:16px">
        ${wo.status === '待派单' ? '<button class="btn btn-primary" data-act="dispatch">派 单</button>' : ''}
        ${['已派发', '处理中', '已退回'].includes(wo.status) ? '<button class="btn" data-act="transfer">转 派</button>' : ''}
        ${canDispose ? '<button class="btn btn-primary" data-act="dispose">现场处置</button>' : ''}
        ${canReview ? '<button class="btn btn-success" data-act="review">复 核</button>' : ''}
        <button class="btn" data-close>关 闭</button>
      </div>
    `,
  });

  const modal = document.querySelector('.modal-mask:last-child');
  const bind = (act, fn) => {
    const b = modal.querySelector(`[data-act="${act}"]`);
    if (b) b.addEventListener('click', () => { modal.remove(); fn(); });
  };
  bind('dispatch', () => openDispatch(wo.id));
  bind('transfer', () => openTransfer(wo.id));
  bind('dispose', () => openDispose(wo.id));
  bind('review', () => openReview(wo.id));
}

function remainingMins(wo) {
  if (!wo.dispatchedAt) return wo.deadline;
  const start = new Date(wo.dispatchedAt.replace(/-/g, '/')).getTime();
  return wo.deadline - Math.floor((Date.now() - start) / 60000);
}
function remainText(wo) {
  const m = remainingMins(wo);
  if (m < 0) return `已超时 ${-m} 分钟`;
  return `剩余 ${m} 分钟`;
}

/* 派单 */
function openDispatch(woId) {
  const people = [
    { name: '张伟', unit: '青松林场', duty: '在岗' },
    { name: '李强', unit: '青松林场', duty: '在岗' },
    { name: '王芳', unit: '白桦林场', duty: '在岗' },
    { name: '赵敏', unit: '红石林场', duty: '休假' },
  ];
  openModal({
    title: '工单派发',
    body: `
      <div class="alert alert-info">派单需指定明确责任人，候选列表展示在岗状态与当前负载。</div>
      <div class="form-grid" style="grid-template-columns:1fr">
        ${formItem({ label: '责任单位', field: 'unit', type: 'select', required: true,
          options: ['青松林场', '白桦林场', '红石林场'] })}
        ${formItem({ label: '责任人', field: 'assignee', type: 'select', required: true,
          options: people.map(p => ({ value: p.name, label: `${p.name}（${p.unit}·${p.duty}）` })) })}
      </div>`,
    okText: '确认派发',
    onOk: (box) => {
      const f = readForm(box);
      const me = DB.data.currentUser;
      DB.update('workOrders', woId, {
        unit: f.unit, assignee: f.assignee, dispatcher: me.name,
        status: '已派发', dispatchedAt: now(),
      });
      const wo = DB.find('workOrders', woId);
      wo.traces.push({ node: '派发', by: me.name, at: now(), content: `派发给 ${f.assignee}（${f.unit}）` });
      DB.save();
      toast(`已派发给 ${f.assignee}`);
      refreshWoPages();
    }
  });
}

/* 转派 */
function openTransfer(woId) {
  openModal({
    title: '工单转派',
    body: `<div class="form-grid" style="grid-template-columns:1fr">
      ${formItem({ label: '转派给', field: 'assignee', type: 'select', required: true,
        options: ['张伟', '李强', '王芳', '赵敏'] })}
      ${formItem({ label: '转派原因', field: 'reason', type: 'textarea', required: true,
        placeholder: '转派必须说明原因，用于责任追溯' })}
    </div>`,
    okText: '确认转派',
    onOk: (box) => {
      const f = readForm(box);
      if (!f.reason.trim()) { toast('转派原因不能为空', 'error'); return false; }
      const wo = DB.find('workOrders', woId);
      const old = wo.assignee;
      wo.assignee = f.assignee;
      wo.transferReason = f.reason;
      wo.traces.push({ node: '转派', by: DB.data.currentUser.name, at: now(),
        content: `由 ${old} 转派给 ${f.assignee}，原因：${f.reason}` });
      DB.save();
      toast('转派成功');
      refreshWoPages();
    }
  });
}

/* 现场处置 */
function openDispose(woId) {
  const wo = DB.find('workOrders', woId);
  openModal({
    title: '现场处置',
    size: 'wide',
    body: `<div class="form-grid">
      <div class="form-group-title">现场签到</div>
      ${formItem({ label: '签到坐标', field: 'signIn', value: '106.5123, 25.3341（已定位）',
        disabled: true, full: true, hint: '定位自动获取，作为到场凭证' })}

      <div class="form-group-title">处置情况</div>
      ${formItem({ label: '火情现状', field: 'fireState', type: 'select', required: true,
        options: ['', '已扑灭', '已控制', '蔓延中'], value: wo.fireState || '' })}
      ${formItem({ label: '过火面积（亩）', field: 'fireArea', type: 'number', value: wo.fireArea || '' })}
      ${formItem({ label: '是否需要增援', field: 'needSupport', type: 'select', value: '否', options: ['否', '是'],
        hint: '选择「是」将自动升级并通知上级' })}
      ${formItem({ label: '处置措施', field: 'measure', value: wo.measure || '',
        placeholder: '如：灭火器扑救 + 开挖隔离带' })}
      ${formItem({ label: '处置说明', field: 'disposeNote', type: 'textarea', required: true,
        full: true, value: wo.disposeNote || '', placeholder: '现场情况描述与处置过程' })}
      ${formItem({ label: '现场照片', field: 'photos', value: '已上传 2 张（演示）', disabled: true,
        full: true, hint: '闭环必备证据，至少 1 张，缺失不能提交' })}
    </div>`,
    okText: '提交处置结果',
    onOk: (box) => {
      const f = readForm(box);
      if (!f.fireState) { toast('请选择火情现状', 'error'); return false; }
      if (!f.disposeNote.trim()) { toast('处置说明不能为空', 'error'); return false; }

      const me = DB.data.currentUser;
      wo.signIn = true;
      wo.fireState = f.fireState;
      wo.fireArea = f.fireArea;
      wo.measure = f.measure;
      wo.disposeNote = f.disposeNote;
      wo.needSupport = f.needSupport === '是';
      wo.photos = 2;
      wo.status = '待复核';
      wo.traces.push({ node: '签到', by: me.name, at: now(), content: '现场签到' });
      wo.traces.push({ node: '提交', by: me.name, at: now(), content: `提交处置结果：${f.fireState}` });
      if (wo.needSupport) {
        wo.traces.push({ node: '升级', by: '系统', at: now(), content: '需要增援，已自动升级通知上级' });
      }
      DB.save();
      toast('处置已提交，等待复核');
      refreshWoPages();
    }
  });
}

/* 复核 */
function openReview(woId) {
  openModal({
    title: '复核与闭环',
    body: `<div class="alert alert-info">
      请对照告警画面与现场照片判断处置是否到位。通过后工单闭环并归档；退回则重新处置。
    </div>
    <div class="form-grid" style="grid-template-columns:1fr">
      ${formItem({ label: '复核结论', field: 'result', type: 'select', required: true,
        options: ['通过', '退回'] })}
      ${formItem({ label: '复核意见', field: 'note', type: 'textarea',
        placeholder: '退回时必须说明原因' })}
    </div>`,
    okText: '提交复核',
    onOk: (box) => {
      const f = readForm(box);
      if (f.result === '退回' && !f.note.trim()) {
        toast('退回时必须填写复核意见', 'error'); return false;
      }
      const me = DB.data.currentUser;
      const wo = DB.find('workOrders', woId);

      if (f.result === '通过') {
        Object.assign(wo, {
          status: '已闭环', reviewNote: f.note || '处置到位', reviewer: me.name, reviewedAt: now(),
        });
        wo.traces.push({ node: '复核', by: me.name, at: now(), content: '复核通过，工单闭环' });
        const alarm = DB.find('alarms', wo.sourceId);
        if (alarm) DB.update('alarms', wo.sourceId, { status: '已闭环' });
        toast('工单已闭环并归档');
      } else {
        Object.assign(wo, { status: '已退回', reviewNote: f.note, reviewer: me.name, reviewedAt: now() });
        wo.traces.push({ node: '退回', by: me.name, at: now(), content: `退回重新处置：${f.note}` });
        toast('已退回，工单回到处理中');
      }
      DB.save();
      refreshWoPages();
    }
  });
}

function refreshWoPages() {
  updateBadges();
  if (currentRoute === 'myWo')   if (currentRoute === 'alarm') ROUTES.alarm.render(document.getElementById('content'));
  if (currentRoute === 'workbench') {
    const me = DB.data.currentUser;
    let tab = 'todo';

    el.innerHTML = `
      <div class="alert alert-info">
        <b>我的工单：</b>只显示派给当前登录人（<b>${escapeHtml(me.name)}</b>）的工单。
        工单不能手工创建，唯一入口是告警确认后自动产生。
      </div>
      <div class="tabs">
        <div class="tab active" data-tab="todo">待办</div>
        <div class="tab" data-tab="archive">我的归档</div>
      </div>
      <div class="card">
        <div class="card-body" style="padding:0 16px 16px">
          <div class="table-wrap"><table class="data" id="woTable"></table></div>
        </div>
      </div>`;

    function mine() {
      return DB.all('workOrders').filter(w => w.assignee === me.name || me.role === '管理员');
    }

    function renderTable() {
      const list = tab === 'todo'
        ? mine().filter(w => ['待派发', '已派发', '待处置', '处理中', '待复核', '已退回'].includes(w.status))
        : mine().filter(w => ['已闭环'].includes(w.status));

      const t = document.getElementById('woTable');
      t.innerHTML = `
        <thead><tr>
          <th>工单号</th><th class="center">类型</th><th class="center">等级</th>
          <th>来源</th><th>工单标题</th><th>派发时间</th>
          <th class="center">剩余时限</th><th class="center">状态</th>
          <th class="center">签到</th><th class="center" style="width:110px">操作</th>
        </tr></thead>
        <tbody>
          ${list.length ? list.map(w => {
            const mins = remainingMins(w);
            return `<tr>
              <td style="font-family:monospace;font-size:12px">${w.id}</td>
              <td class="center"><span class="tag tag-primary">${escapeHtml(w.type)}</span></td>
              <td class="center">${levelTag(w.level)}</td>
              <td class="text-small">${escapeHtml(w.source)}</td>
              <td class="text-small">${escapeHtml(w.title)}</td>
              <td class="text-small">${w.dispatchedAt || '—'}</td>
              <td class="center ${mins < 0 && w.status !== '已闭环' ? 'text-danger' : ''}">
                ${w.status === '已闭环' ? '—' : remainText(w)}</td>
              <td class="center">${statusTag(w.status)}</td>
              <td class="center">${w.signIn ? '<span class="text-success">已签到</span>' : '<span class="text-muted">否</span>'}</td>
              <td class="center"><button class="btn-link" data-open="${w.id}">处理</button></td>
            </tr>`;
          }).join('') : `<tr class="empty-row"><td colspan="10">暂无${tab === 'todo' ? '待办' : '归档'}工单</td></tr>`}
        </tbody>`;

      t.querySelectorAll('[data-open]').forEach(b => b.addEventListener('click', () => showWorkOrderDetail(b.dataset.open)));
    }

    el.querySelectorAll('[data-tab]').forEach(t => {
      t.addEventListener('click', () => {
        el.querySelectorAll('[data-tab]').forEach(x => x.classList.remove('active'));
        t.classList.add('active');
        tab = t.dataset.tab;
        renderTable();
      });
    });

    renderTable();
  }
};

/* ==================== 工单总览 ==================== */

/* ==================== 工作台 ==================== */
