/* 火情预警平台原型 · 火情工单（我的工单 / 待审核工单 / 工单列表） */

/* ---------- 工单详情（共用） ---------- */
function showWorkOrderDetail(id, opts = {}) {
  const wo = DB.find('workOrders', id);
  if (!wo) return;
  const alarm = wo.sourceId ? DB.find('alarms', wo.sourceId) : null;
  const me = DB.data.currentUser;
  const canDispose = ['待处理', '待派发', '已退回'].includes(wo.status);

  openModal({
    title: '工单详情 · ' + wo.id,
    size: 'wide', hideFooter: true,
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
        ${descItem('剩余时限', wo.status === '已完成' || wo.status === '已闭环' ? '—'
          : `<span class="${remainingMins(wo) < 0 ? 'text-danger' : ''}">${remainText(wo)}</span>`)}
        ${descItem('工单标题', escapeHtml(wo.title), true)}
      </div>

      ${alarm ? `<div class="card" style="margin-top:14px;margin-bottom:0">
        <div class="card-head"><h3>关联告警</h3></div>
        <div class="card-body" style="padding:12px 16px">
          <div class="desc-list">
            ${descItem('告警编号', alarm.id)}
            ${descItem('告警等级', levelTag(alarm.level))}
            ${descItem('发生时间', alarm.time)}
            ${descItem('置信度', alarm.confidence)}
            ${alarm.confirmNote ? descItem('确认意见', escapeHtml(alarm.confirmNote), true) : ''}
          </div>
        </div></div>` : ''}

      ${wo.disposeNote ? `<div class="card" style="margin-top:14px;margin-bottom:0">
        <div class="card-head"><h3>处置结果</h3></div>
        <div class="card-body" style="padding:12px 16px">
          <div class="desc-list">
            ${descItem('现场签到', wo.signIn ? '已签到' : '未签到')}
            ${descItem('现场照片', wo.photos + ' 张')}
            ${descItem('火情现状', wo.fireState || '—')}
            ${descItem('过火面积', wo.fireArea ? wo.fireArea + ' 亩' : '—')}
            ${descItem('处置措施', wo.measure || '—')}
            ${descItem('处置说明', escapeHtml(wo.disposeNote), true)}
          </div>
        </div></div>` : ''}

      ${wo.reviewNote ? `<div class="alert alert-success" style="margin-top:14px">
        <b>审核结论：</b>${escapeHtml(wo.reviewNote)}（${escapeHtml(wo.reviewer)} ${wo.reviewedAt}）</div>` : ''}

      <div class="card" style="margin-top:14px;margin-bottom:0">
        <div class="card-head"><h3>处理留痕</h3></div>
        <div class="card-body" style="padding:12px 16px">
          <div style="border-left:2px solid #e4e7ed;padding-left:16px">
            ${(wo.traces || []).map(t => `<div style="position:relative;padding-bottom:12px">
              <span style="position:absolute;left:-21px;top:5px;width:8px;height:8px;border-radius:50%;background:#409eff"></span>
              <div style="font-size:13px"><b>${escapeHtml(t.node)}</b>
                <span class="text-muted text-small"> · ${escapeHtml(t.by)} · ${escapeHtml(t.at)}</span></div>
              <div class="text-small text-muted" style="margin-top:2px">${escapeHtml(t.content)}</div>
            </div>`).join('')}
          </div>
        </div></div>

      <div style="display:flex;gap:10px;justify-content:flex-end;margin-top:16px">
        ${canDispose ? '<button class="btn btn-primary" data-act="dispose">现场处置</button>' : ''}
        ${wo.status === '待审核' ? '<button class="btn btn-success" data-act="review">审 核</button>' : ''}
        <button class="btn" data-close>关 闭</button>
      </div>`,
  });

  const modal = document.querySelector('.modal-mask:last-child');
  const bind = (a, fn) => {
    const b = modal.querySelector(`[data-act="${a}"]`);
    if (b) b.addEventListener('click', () => { modal.remove(); fn(); });
  };
  bind('dispose', () => openDispose(wo.id));
  bind('review', () => openReview(wo.id));
}

function remainingMins(wo) {
  if (!wo.dispatchedAt) return wo.deadline || 120;
  const start = new Date(wo.dispatchedAt.replace(/-/g, '/')).getTime();
  return (wo.deadline || 120) - Math.floor((Date.now() - start) / 60000);
}
function remainText(wo) {
  const m = remainingMins(wo);
  return m < 0 ? '已超时 ' + (-m) + ' 分钟' : '剩余 ' + m + ' 分钟';
}

/* ---------- 现场处置 ---------- */
function openDispose(woId) {
  const wo = DB.find('workOrders', woId);
  openModal({
    title: '现场处置',
    size: 'wide',
    body: `<div class="form-grid">
      <div class="form-group-title">现场签到</div>
      ${formItem({ label: '签到坐标', field: 'sign', value: '106.5123, 25.3341（已定位）', disabled: true,
        full: true, hint: '定位自动获取，作为到场凭证' })}
      <div class="form-group-title">处置情况</div>
      ${formItem({ label: '火情现状', field: 'fireState', type: 'select', required: true,
        options: ['', '已扑灭', '已控制', '蔓延中'], value: wo.fireState || '' })}
      ${formItem({ label: '过火面积（亩）', field: 'fireArea', type: 'number', value: wo.fireArea || '' })}
      ${formItem({ label: '是否需要增援', field: 'needSupport', type: 'select', options: ['否', '是'],
        hint: '选「是」将自动升级并通知上级' })}
      ${formItem({ label: '处置措施', field: 'measure', value: wo.measure || '' })}
      ${formItem({ label: '处置说明', field: 'disposeNote', type: 'textarea', required: true, full: true,
        value: wo.disposeNote || '' })}
      ${formItem({ label: '现场照片', field: 'photos', value: '已上传 2 张（演示）', disabled: true,
        full: true, hint: '必需证据，至少 1 张，缺失不能提交' })}
    </div>`,
    okText: '提交处置结果',
    onOk: (box) => {
      const f = readForm(box);
      if (!f.fireState) { toast('请选择火情现状', 'error'); return false; }
      if (!f.disposeNote.trim()) { toast('处置说明不能为空', 'error'); return false; }
      const me = DB.data.currentUser;
      Object.assign(wo, {
        signIn: true, fireState: f.fireState, fireArea: f.fireArea, measure: f.measure,
        disposeNote: f.disposeNote, needSupport: f.needSupport === '是', photos: 2,
        status: '待审核',
      });
      wo.traces = wo.traces || [];
      wo.traces.push({ node: '签到', by: me.name, at: now(), content: '现场签到' });
      wo.traces.push({ node: '提交', by: me.name, at: now(), content: '提交处置结果：' + f.fireState });
      DB.save();
      toast('处置已提交，等待审核');
      refreshWoPages();
    }
  });
}

/* ---------- 审核 ---------- */
function openReview(woId) {
  openModal({
    title: '工单审核',
    size: 'wide',
    body: `<div class="alert alert-info">请对照告警画面与现场照片判断处置是否到位。通过后工单完成；退回则回到待处理。</div>
      <div class="form-grid">
        ${formItem({ label: '审核结论', field: 'result', type: 'select', required: true, options: ['通过', '退回'] })}
        ${formItem({ label: '审核意见', field: 'note', type: 'textarea', placeholder: '退回时必须说明原因' })}
      </div>`,
    okText: '提交审核',
    onOk: (box) => {
      const f = readForm(box);
      if (f.result === '退回' && !f.note.trim()) { toast('退回时必须填写审核意见', 'error'); return false; }
      const me = DB.data.currentUser;
      const wo = DB.find('workOrders', woId);
      wo.traces = wo.traces || [];
      if (f.result === '通过') {
        Object.assign(wo, { status: '已完成', reviewNote: f.note || '处置到位', reviewer: me.name, reviewedAt: now() });
        wo.traces.push({ node: '审核', by: me.name, at: now(), content: '审核通过，工单完成' });
        const a = DB.find('alarms', wo.sourceId);
        if (a) DB.update('alarms', wo.sourceId, { status: '已闭环' });
        toast('审核通过，工单已完成');
      } else {
        Object.assign(wo, { status: '待处理', reviewNote: f.note, reviewer: me.name, reviewedAt: now() });
        wo.traces.push({ node: '退回', by: me.name, at: now(), content: '退回重新处置：' + f.note });
        toast('已退回，工单回到待处理');
      }
      DB.save();
      refreshWoPages();
    }
  });
}

function refreshWoPages() {
  if (typeof updateBadges === 'function') updateBadges();
  ['myWo', 'pendingReview', 'woList', 'workbench', 'alarmRecord'].forEach(r => {
    if (currentRoute === r && ROUTES[r]) ROUTES[r].render(document.getElementById('content'));
  });
}

/* ==================== 我的工单 ==================== */
ROUTES.myWo = {
  title: '我的工单',
  render(el) {
    const me = DB.data.currentUser || { name: 'admin', role: '管理员' };
    let tab = 'todo';

    function mine() {
      return DB.all('workOrders').filter(w => w.assignee === me.name || me.role === '管理员');
    }

    function rows(t) {
      const list = mine();
      if (t === 'todo') return list.filter(w => ['待派发', '待处理', '待审核', '已退回'].includes(w.status));
      return list.filter(w => w.status === '已完成' || w.status === '已闭环');
    }

    function renderAll() {
      const todoN = rows('todo').length;
      const doneN = rows('done').length;

      el.innerHTML = `
        <div class="alert alert-info">
          <b>我的工单：</b>只显示派给当前登录人（<b>${escapeHtml(me.name)}</b>）的工单。
          未完成包含待处理（还没处置）与待审核（已提交、等审核）；已完成是处置完且审核通过的。
        </div>

        <div class="tabs">
          <div class="tab ${tab === 'todo' ? 'active' : ''}" data-tab="todo">
            未完成<span class="badge">${todoN}</span></div>
          <div class="tab ${tab === 'done' ? 'active' : ''}" data-tab="done">已完成（${doneN}）</div>
        </div>

        <div class="card"><div class="card-body" style="padding:0 16px 16px">
          <div class="table-wrap"><table class="data" id="myWoTable"></table></div>
        </div></div>`;

      const list = rows(tab);
      const t = el.querySelector('#myWoTable');
      t.innerHTML = `
        <thead><tr><th>工单号</th><th class="center">类型</th><th class="center">等级</th>
          <th>来源</th><th>工单标题</th><th>派发时间</th>
          <th class="center">剩余时限</th><th class="center">当前环节</th>
          <th class="center">操作</th></tr></thead>
        <tbody>${list.length ? list.map(w => {
          const mins = remainingMins(w);
          const overtime = mins < 0 && w.status !== '已完成';
          const link = w.status === '待审核' ? '查看结果' : w.status === '已完成' ? '查看' : '去处置';
          return `<tr>
            <td style="font-family:monospace;font-size:12px">${w.id}</td>
            <td class="center"><span class="tag tag-primary">${escapeHtml(w.type)}</span></td>
            <td class="center">${levelTag(w.level)}</td>
            <td class="text-small">${escapeHtml(w.source)}</td>
            <td class="text-small">${escapeHtml(w.title)}</td>
            <td class="text-small">${w.dispatchedAt || '—'}</td>
            <td class="center ${overtime ? 'text-danger' : ''}">
              ${w.status === '已完成' ? '—' : remainText(w)}</td>
            <td class="center">${statusTag(w.status)}</td>
            <td class="center"><button class="btn-link" data-open="${w.id}">${link}</button></td>
          </tr>`;
        }).join('') : `<tr class="empty-row"><td colspan="9">暂无${tab === 'todo' ? '未完成' : '已完成'}工单</td></tr>`}</tbody>`;

      t.querySelectorAll('[data-open]').forEach(b => b.addEventListener('click', () => showWorkOrderDetail(b.dataset.open)));
      el.querySelectorAll('[data-tab]').forEach(x => x.addEventListener('click', () => {
        tab = x.dataset.tab; renderAll();
      }));
    }
    renderAll();
  }
};

/* ==================== 待审核工单 ==================== */
ROUTES.pendingReview = {
  title: '待审核工单',
  render(el) {
    function renderAll() {
      const list = DB.all('workOrders').filter(w => w.status === '待审核');
      el.innerHTML = `
        <div class="alert alert-info">
          <b>待审核工单：</b>处置人已提交处置结果、等待审核的工单。审核通过后工单完成并归档；退回则回到处置人的待处理。
        </div>
        <div class="card"><div class="card-head"><h3>待审核列表</h3><span class="spacer"></span>
          <span class="text-small text-muted">共 ${list.length} 单</span></div>
          <div class="card-body" style="padding:0 16px 16px">
            <div class="table-wrap"><table class="data" id="prTable"></table></div>
          </div></div>`;

      const t = el.querySelector('#prTable');
      t.innerHTML = `
        <thead><tr><th>工单号</th><th class="center">类型</th><th class="center">等级</th>
          <th>责任人</th><th>火情现状</th><th>提交时间</th>
          <th class="center">等待时长</th><th class="center" style="width:150px">操作</th></tr></thead>
        <tbody>${list.length ? list.map(w => `<tr>
          <td style="font-family:monospace;font-size:12px">${w.id}</td>
          <td class="center"><span class="tag tag-primary">${escapeHtml(w.type)}</span></td>
          <td class="center">${levelTag(w.level)}</td>
          <td>${escapeHtml(w.assignee || '—')}</td>
          <td class="text-small">${escapeHtml(w.fireState || '—')}</td>
          <td class="text-small">${escapeHtml(w.createdAt)}</td>
          <td class="center">${w.status === '待审核' ? '待审核' : '—'}</td>
          <td class="center ops">
            <button class="btn-link" data-view="${w.id}">查看</button>
            <button class="btn-link" data-review="${w.id}">审核</button>
          </td></tr>`).join('') : '<tr class="empty-row"><td colspan="8">暂无待审核工单</td></tr>'}</tbody>`;

      t.querySelectorAll('[data-view]').forEach(b => b.addEventListener('click', () => showWorkOrderDetail(b.dataset.view)));
      t.querySelectorAll('[data-review]').forEach(b => b.addEventListener('click', () => openReview(b.dataset.review)));
    }
    renderAll();
  }
};

/* ==================== 工单列表 ==================== */
ROUTES.woList = {
  title: '工单列表',
  render(el) {
    const state = { status: '', keyword: '' };

    function renderAll() {
      const all = DB.all('workOrders');
      const pending = all.filter(w => w.status === '待派发').length;
      const doing = all.filter(w => ['待处理', '已退回'].includes(w.status)).length;
      const review = all.filter(w => w.status === '待审核').length;
      const done = all.filter(w => ['已完成', '已闭环'].includes(w.status)).length;

      el.innerHTML = `
        <div class="alert alert-info">
          <b>工单列表：</b>管理员与调度员的全量工单记录，可查看全部工单并执行派单、转派。
          工单不能手工创建，唯一入口是告警确认后自动产生。
        </div>

        <div class="stat-row">
          <div class="stat-card warning"><div class="label">待派单</div><div class="value">${pending}<small>单</small></div></div>
          <div class="stat-card"><div class="label">处理中</div><div class="value">${doing}<small>单</small></div></div>
          <div class="stat-card"><div class="label">待审核</div><div class="value">${review}<small>单</small></div></div>
          <div class="stat-card success"><div class="label">已完成</div><div class="value">${done}<small>单</small></div></div>
        </div>

        <div class="search-bar"><div class="search-row">
          <div class="item"><label>工单号/标题</label>
            <input class="input" style="width:190px" data-s="keyword" placeholder="模糊搜索"></div>
          <div class="item"><label>状态</label>
            <select class="select" style="width:140px" data-s="status">
              <option value="">全部</option><option>待派发</option><option>待处理</option>
              <option>待审核</option><option>已完成</option><option>已退回</option>
            </select></div>
          <button class="btn btn-primary" data-act="search">搜索</button>
          <button class="btn" data-act="reset">重置</button>
        </div></div>

        <div class="card"><div class="card-body" style="padding:0 16px 16px">
          <div class="table-wrap"><table class="data" id="woListTable"></table></div>
        </div></div>`;

      const list = all.filter(w =>
        (!state.status || w.status === state.status) &&
        (!state.keyword || w.id.includes(state.keyword) || w.title.includes(state.keyword)));

      const t = el.querySelector('#woListTable');
      t.innerHTML = `
        <thead><tr><th>工单号</th><th class="center">类型</th><th class="center">等级</th>
          <th>来源</th><th>责任人</th><th>责任单位</th><th class="center">状态</th>
          <th>创建时间</th><th class="center">超时</th><th class="center" style="width:160px">操作</th></tr></thead>
        <tbody>${list.length ? list.map(w => {
          const mins = remainingMins(w);
          const overtime = mins < 0 && !['已完成', '已闭环'].includes(w.status);
          return `<tr>
            <td style="font-family:monospace;font-size:12px">${w.id}</td>
            <td class="center"><span class="tag tag-primary">${escapeHtml(w.type)}</span></td>
            <td class="center">${levelTag(w.level)}</td>
            <td class="text-small">${escapeHtml(w.source)}</td>
            <td>${escapeHtml(w.assignee || '未派发')}</td>
            <td class="text-small">${escapeHtml(w.unit)}</td>
            <td class="center">${statusTag(w.status)}</td>
            <td class="text-small">${escapeHtml(w.createdAt)}</td>
            <td class="center">${overtime ? '<span class="tag tag-danger">超时</span>' : '—'}</td>
            <td class="center ops">
              <button class="btn-link" data-view="${w.id}">详情</button>
              ${w.status === '待派发' ? `<button class="btn-link" data-assign="${w.id}">派单</button>` : ''}
              ${['待处理', '已退回'].includes(w.status) ? `<button class="btn-link" data-transfer="${w.id}">转派</button>` : ''}
            </td></tr>`;
        }).join('') : '<tr class="empty-row"><td colspan="10">暂无工单</td></tr>'}</tbody>`;

      t.querySelectorAll('[data-view]').forEach(b => b.addEventListener('click', () => showWorkOrderDetail(b.dataset.view)));
      t.querySelectorAll('[data-assign]').forEach(b => b.addEventListener('click', () => openAssign(b.dataset.assign)));
      t.querySelectorAll('[data-transfer]').forEach(b => b.addEventListener('click', () => openTransfer(b.dataset.transfer)));

      el.querySelectorAll('[data-s]').forEach(inp => {
        inp.addEventListener('input', () => { state[inp.dataset.s] = inp.value; });
        inp.addEventListener('change', () => { state[inp.dataset.s] = inp.value; });
      });
      el.querySelector('[data-act="search"]').addEventListener('click', renderAll);
      el.querySelector('[data-act="reset"]').addEventListener('click', () => {
        state.status = ''; state.keyword = ''; renderAll();
      });
    }

    function openAssign(woId) {
      openModal({
        title: '工单派发',
        body: `<div class="alert alert-info">派单需指定明确责任人，候选列表展示在岗状态与负载。</div>
          <div class="form-grid" style="grid-template-columns:1fr">
            ${formItem({ label: '责任单位', field: 'unit', type: 'select', required: true,
              options: ['青松林场', '白桦林场', '红石林场'] })}
            ${formItem({ label: '责任人', field: 'assignee', type: 'select', required: true,
              options: ['张伟（青松林场·在岗）', '李强（青松林场·在岗）', '王芳（白桦林场·在岗）'] })}
          </div>`,
        okText: '确认派发',
        onOk: (box) => {
          const f = readForm(box);
          const name = f.assignee.split('（')[0];
          const me = DB.data.currentUser;
          const wo = DB.find('workOrders', woId);
          Object.assign(wo, { unit: f.unit, assignee: name, dispatcher: me.name, status: '待处理', dispatchedAt: now() });
          wo.traces = wo.traces || [];
          wo.traces.push({ node: '派发', by: me.name, at: now(), content: '派发给 ' + name });
          DB.save();
          toast('已派发给 ' + name);
          renderAll();
        }
      });
    }

    function openTransfer(woId) {
      openModal({
        title: '工单转派',
        body: `<div class="form-grid" style="grid-template-columns:1fr">
          ${formItem({ label: '转派给', field: 'assignee', type: 'select', required: true,
            options: ['张伟', '李强', '王芳'] })}
          ${formItem({ label: '转派原因', field: 'reason', type: 'textarea', required: true,
            placeholder: '转派必须说明原因，用于责任追溯' })}
        </div>`,
        okText: '确认转派',
        onOk: (box) => {
          const f = readForm(box);
          if (!f.reason.trim()) { toast('转派原因不能为空', 'error'); return false; }
          const wo = DB.find('workOrders', woId);
          const old = wo.assignee;
          Object.assign(wo, { assignee: f.assignee, transferReason: f.reason });
          wo.traces = wo.traces || [];
          wo.traces.push({ node: '转派', by: DB.data.currentUser.name, at: now(),
            content: '由 ' + old + ' 转派给 ' + f.assignee + '，原因：' + f.reason });
          DB.save();
          toast('转派成功');
          renderAll();
        }
      });
    }

    renderAll();
  }
};
