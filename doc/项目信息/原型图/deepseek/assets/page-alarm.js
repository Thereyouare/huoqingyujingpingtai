/* 火情预警平台原型 · 告警页面 */

ROUTES.alarm = {
  title: '告警列表与详情',
  render(el) {
    const state = { page: 1, size: 10, status: '', level: '', keyword: '' };

    el.innerHTML = `
      <div class="search-bar">
        <div class="search-row">
          <div class="item"><label>告警编号</label>
            <input class="input" style="width:170px" data-s="keyword" placeholder="编号或设备名"></div>
          <div class="item"><label>告警等级</label>
            <select class="select" style="width:110px" data-s="level">
              <option value="">全部</option><option>紧急</option><option>重要</option><option>一般</option>
            </select></div>
          <div class="item"><label>状态</label>
            <select class="select" style="width:120px" data-s="status">
              <option value="">全部</option><option>待确认</option><option>已确认</option>
              <option>处理中</option><option>已闭环</option><option>误报</option>
            </select></div>
          <button class="btn btn-primary" data-act="search">搜索</button>
          <button class="btn" data-act="reset">重置</button>
        </div>
      </div>

      <div class="card">
        <div class="card-head">
          <h3>告警列表</h3>
          <span class="spacer"></span>
          <span class="text-small text-muted" id="alarmCount"></span>
        </div>
        <div class="card-body" style="padding:0 16px 16px">
          <div class="table-wrap"><table class="data" id="alarmTable"></table></div>
          <div id="alarmPager"></div>
        </div>
      </div>`;

    function filtered() {
      return DB.all('alarms').filter(a => {
        const dev = DB.find('devices', a.deviceId);
        const kw = state.keyword;
        return (!state.status || a.status === state.status) &&
               (!state.level || a.level === state.level) &&
               (!kw || a.id.includes(kw) || (dev && dev.name.includes(kw)));
      }).sort((a, b) => {
        const rank = { '紧急': 0, '重要': 1, '一般': 2 };
        if (a.status === '待确认' && b.status !== '待确认') return -1;
        if (b.status === '待确认' && a.status !== '待确认') return 1;
        return (rank[a.level] || 9) - (rank[b.level] || 9);
      });
    }

    function renderTable() {
      const list = filtered();
      const start = (state.page - 1) * state.size;
      const rows = list.slice(start, start + state.size);
      document.getElementById('alarmCount').textContent = `共 ${list.length} 条告警`;

      const t = document.getElementById('alarmTable');
      t.innerHTML = `
        <thead><tr>
          <th>告警编号</th><th class="center">等级</th><th>设备</th><th>区域</th>
          <th>发生时间</th><th class="center">置信度</th><th class="center">判定</th>
          <th class="center">状态</th><th>处置人</th><th class="center" style="width:150px">操作</th>
        </tr></thead>
        <tbody>
          ${rows.length ? rows.map(a => `<tr>
            <td style="font-family:monospace;font-size:12px">${a.id}</td>
            <td class="center">${levelTag(a.level)}</td>
            <td>${escapeHtml(DB.deviceName(a.deviceId))}</td>
            <td>${escapeHtml(DB.areaName(a.areaId))}</td>
            <td class="text-small">${escapeHtml(a.time)}</td>
            <td class="center">${a.confidence}</td>
            <td class="center"><span class="text-small">${escapeHtml(a.judge)}</span></td>
            <td class="center">${statusTag(a.status)}</td>
            <td>${escapeHtml(a.handler || '—')}</td>
            <td class="center ops">
              <button class="btn-link" data-view="${a.id}">详情</button>
              ${a.status === '待确认' ? `<button class="btn-link" data-confirm="${a.id}">确认</button>` : ''}
              ${a.workOrderId ? `<button class="btn-link" data-wo="${a.workOrderId}">工单</button>` : ''}
            </td>
          </tr>`).join('') : '<tr class="empty-row"><td colspan="10">暂无告警</td></tr>'}
        </tbody>`;

      renderPagination(document.getElementById('alarmPager'), {
        page: state.page, pageSize: state.size, total: list.length,
        onChange: (p, s) => { state.page = p; if (s) state.size = s; renderTable(); }
      });

      t.querySelectorAll('[data-view]').forEach(b => b.addEventListener('click', () => showDetail(b.dataset.view)));
      t.querySelectorAll('[data-confirm]').forEach(b => b.addEventListener('click', () => openConfirm(b.dataset.confirm)));
      t.querySelectorAll('[data-wo]').forEach(b => b.addEventListener('click', () => {
        const wo = DB.find('workOrders', b.dataset.wo);
        if (wo) showWorkOrderDetail(wo.id);
      }));
    }

    /* ---------- 告警详情 ---------- */
    function showDetail(id) {
      const a = DB.find('alarms', id);
      const dev = DB.find('devices', a.deviceId);

      openModal({
        title: `告警详情 · ${a.id}`,
        size: 'wide',
        hideFooter: true,
        body: `
          <div class="desc-list">
            ${descItem('告警编号', a.id)}
            ${descItem('告警等级', levelTag(a.level))}
            ${descItem('设备', escapeHtml(dev ? dev.name : '—'))}
            ${descItem('设备分组', escapeHtml(DB.deviceGroups(a.deviceId)))}
            ${descItem('区域', DB.areaName(a.areaId))}
            ${descItem('发生时间', a.time)}
            ${descItem('置信度', a.confidence)}
            ${descItem('判定结果', a.judge)}
            ${descItem('当前状态', statusTag(a.status))}
            ${descItem('关联工单', a.workOrderId || '—')}
            ${descItem('当前处置人', a.handler || '—')}
            ${descItem('判定依据', escapeHtml(a.basis), true)}
          </div>

          <div class="card" style="margin-top:16px;margin-bottom:0">
            <div class="card-head"><h3>画面窗口</h3>
              <span class="spacer"></span>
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
            <div class="alert alert-warning" style="margin-top:16px;margin-bottom:0">
              该告警尚未确认。确认后将自动生成工单并进入处置流程；标记误报将关闭该告警。
            </div>
            <div style="display:flex;gap:10px;justify-content:flex-end;margin-top:14px">
              <button class="btn" data-act="misreport">标记误报</button>
              <button class="btn btn-primary" data-act="confirm">确认告警</button>
            </div>` : a.misReportReason ? `
            <div class="alert alert-info" style="margin-top:16px;margin-bottom:0">
              该告警已标记为误报，原因：<b>${escapeHtml(a.misReportReason)}</b>
            </div>` : ''}
        `,
      });

      const modal = document.querySelector('.modal-mask:last-child');
      const confirmBtn = modal.querySelector('[data-act="confirm"]');
      if (confirmBtn) confirmBtn.addEventListener('click', () => {
        modal.remove();
        openConfirm(id);
      });
      const misBtn = modal.querySelector('[data-act="misreport"]');
      if (misBtn) misBtn.addEventListener('click', () => {
        modal.remove();
        openMisreport(id);
      });
    }

    /* ---------- 确认告警（生成工单并按分组负责人自动派发） ---------- */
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
        title: '确认告警',
        body: `
          <div class="alert alert-info">
            确认后系统自动生成火情处置工单，并按<b>设备所属分组负责人</b>直接派发，工单状态为「待接单」。
            工单不能手工创建，唯一入口就是告警确认。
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
            title: `${dev ? dev.name : ''} 确认火情处置`,
            unit: DB.areaName(a.areaId),
            assignee: group.owner, assigneeAccount: group.ownerAccount,
            dispatcher: '系统自动派发', status: '待接单',
            createdAt: now(), dispatchedAt: now(), deadline: 120, transferReason: '',
            signIn: false, disposeNote: '', photos: 0, fireState: '', fireArea: '',
            measure: '', needSupport: false, reviewNote: '', reviewer: '', reviewedAt: '',
            traces: [
              { node: '生成', by: me ? me.name : '系统', at: now(), content: `由告警 ${id} 确认后自动生成` },
              { node: '派发', by: '系统', at: now(),
                content: `按设备分组「${group.name}」负责人自动派发给 ${group.owner}` },
            ],
          };
          DB.add('workOrders', wo);
          DB.update('alarms', id, { status: '已派发', confirmNote: f.note, workOrderId: wo.id });

          toast(`已确认，自动生成工单 ${wo.id} 并派发给 ${group.owner}`);
          renderTable();
        }
      });
    }

    /* ---------- 标记误报 ---------- */
    function openMisreport(id) {
      openModal({
        title: '标记误报',
        body: `<div class="form-grid" style="grid-template-columns:1fr">
          ${formItem({ label: '误报原因', field: 'reason', type: 'select', required: true,
            options: ['光影', '烟尘', '动物', '杂物', '画面遮挡', '其他'] })}
          ${formItem({ label: '补充说明', field: 'note', type: 'textarea',
            placeholder: '选择「其他」时必须填写' })}
          ${formItem({ label: '是否反馈算法方', field: 'feedback', type: 'select', value: '是',
            options: ['是', '否'], hint: '为是时该样本纳入算法优化反馈' })}
        </div>`,
        onOk: (box) => {
          const f = readForm(box);
          if (f.reason === '其他' && !f.note.trim()) {
            toast('选择「其他」时必须填写补充说明', 'error'); return false;
          }
          DB.update('alarms', id, { status: '误报', misReportReason: f.reason, confirmNote: f.note });
          toast('已标记为误报，该告警不再触发升级通知');
          renderTable();
        }
      });
    }

    el.querySelectorAll('[data-s]').forEach(inp => {
      inp.addEventListener('input', () => state[inp.dataset.s] = inp.value);
      inp.addEventListener('change', () => state[inp.dataset.s] = inp.value);
    });
    el.querySelector('[data-act="search"]').addEventListener('click', () => { state.page = 1; renderTable(); });
    el.querySelector('[data-act="reset"]').addEventListener('click', () => {
      el.querySelectorAll('[data-s]').forEach(i => { i.value = ''; state[i.dataset.s] = ''; });
      state.page = 1; renderTable();
    });

    renderTable();
  }
};

/* ==================== 告警规则配置 ==================== */
ROUTES.alarmRule = {
  title: '告警规则配置',
  render(el) {
    el.innerHTML = `
      <div class="alert alert-info">
        <b>规则职责边界：</b>本功能只负责「哪个算法的哪个识别结果算火情、阈值多少、怎么去重、通知哪些渠道」。
        规则<b>不绑定设备分组</b>——分组与规则的对应在「通道抽帧策略」里组合；
        告警之后由谁处置，由设备分组的负责人决定（告警确认时自动派发），不在规则里配。
      </div>
      <div class="alert alert-warning">
        <b>唯一约束：</b>同一「识别算法 + 识别结果」只能被<b>一条</b>告警规则占用。
        抽帧拿到识别结果后，靠这个组合就能唯一定位到规则，不需要再按设备分组区分。
        已被占用的识别结果在新增规则时不会出现在下拉里。
      </div>
      <div class="toolbar">
        <button class="btn btn-primary" data-act="add">＋ 新增规则</button>
        <span class="spacer"></span>
      </div>
      <div class="card">
        <div class="card-body" style="padding:0 16px 16px">
          <div class="table-wrap"><table class="data" id="ruleTable"></table></div>
        </div>
      </div>`;

    function renderTable() {
      const list = DB.all('alarmRules');
      const t = document.getElementById('ruleTable');
      t.innerHTML = `
        <thead><tr>
          <th>规则名称</th><th class="center">识别算法</th><th class="center">告警类型</th>
          <th class="center">告警等级</th><th class="center">置信度阈值</th>
          <th class="center">连续命中</th><th class="center">判定窗口</th>
          <th class="center">去重窗口</th><th class="center" style="width:130px">操作</th>
        </tr></thead>
        <tbody>
          ${list.length ? list.map(r => `<tr>
            <td><b>${escapeHtml(r.name)}</b></td>
            <td class="center text-small">${escapeHtml(r.algo || '—')}</td>
            <td class="center"><span class="tag tag-info">${escapeHtml(DB.resultName(r.algo, r.alarmType))}</span></td>
            <td class="center">${levelTag(r.level)}</td>
            <td class="center">${r.confidence}</td>
            <td class="center">${r.hitCount} 次</td>
            <td class="center">${r.window} 分钟</td>
            <td class="center">${r.dedup} 分钟</td>
            <td class="center ops">
              <button class="btn-link" data-edit="${r.id}">修改</button>
              <button class="btn-link danger" data-del="${r.id}">删除</button>
            </td>
          </tr>`).join('') : '<tr class="empty-row"><td colspan="9">暂无规则</td></tr>'}
        </tbody>`;
      t.querySelectorAll('[data-edit]').forEach(b => b.addEventListener('click', () => openForm(b.dataset.edit)));
      t.querySelectorAll('[data-del]').forEach(b => b.addEventListener('click', () => {
        confirmBox('确定删除该规则吗？', () => {
          DB.remove('alarmRules', b.dataset.del);
          toast('删除成功'); renderTable();
        });
      }));
    }

    function openForm(id) {
      const r = id ? DB.find('alarmRules', id) : null;
      const defaultAlgo = (DB.enabledAlgos()[0] || {}).name || '';
      const v = r || {
        name: '', algo: defaultAlgo, alarmType: '', confidence: 0.7, hitCount: 2,
        window: 10, level: '重要', notifyWays: ['站内消息'], dedup: 15
      };
      // 编辑存量规则时，即使所选算法或结果已停用，也要能回显出来
      const algoOptions = DB.enabledAlgos().map(a => a.name);
      if (v.algo && algoOptions.indexOf(v.algo) < 0) algoOptions.unshift(v.algo);
      /* 可选告警类型 = 该算法下「尚未被其他规则占用」的识别结果。
       * 编辑时必须排除自己，否则自己的结果会被误判为占用 */
      const buildResultOptions = algo => {
        const avail = DB.availableResults(algo, id || null);
        const opts = avail.map(res => ({ value: res.code, label: res.name }));
        // 编辑时当前值若已停用，仍要能回显（但不允许改成别的已占用结果）
        if (id && v.alarmType && !opts.some(o => o.value === v.alarmType)) {
          opts.unshift({ value: v.alarmType, label: DB.resultName(algo, v.alarmType) });
        }
        return opts;
      };
      const resultOptions = buildResultOptions(v.algo);

      const modal = openModal({
        title: r ? '修改告警规则' : '新增告警规则',
        size: 'wide',
        body: `<div class="form-grid">
          <div class="form-group-title">基础信息</div>
          ${formItem({ label: '规则名称', field: 'name', value: v.name, required: true, full: true })}
          ${formItem({ label: '识别算法', field: 'algo', type: 'select', value: v.algo, required: true,
            options: algoOptions, hint: '先选算法，告警类型只能从该算法的识别结果里选' })}
          ${formItem({ label: '告警类型', field: 'alarmType', type: 'select', value: v.alarmType, required: true,
            options: resultOptions,
            hint: '该算法下的识别结果；一个结果只能被一条规则占用，已被占用的不在此列出' })}
          ${formItem({ label: '告警等级', field: 'level', type: 'select', value: v.level,
            options: ['紧急', '重要', '一般'], hint: '命中本规则时产生的告警等级' })}

          <div class="form-group-title">判定条件</div>
          ${formItem({ label: '置信度阈值', field: 'confidence', type: 'number', value: v.confidence,
            min: 0, max: 1, hint: '0~1，调低更灵敏但误报增多' })}
          ${formItem({ label: '连续命中次数', field: 'hitCount', type: 'number', value: v.hitCount,
            hint: '同一火点连续命中达到该次数才判为疑似火情' })}
          ${formItem({ label: '判定窗口（分钟）', field: 'window', type: 'number', value: v.window,
            hint: '连续命中计数的时间范围' })}

          <div class="form-group-title">通知设置</div>
          ${formItem({ label: '触达方式', field: 'notifyWays', type: 'checkbox', value: v.notifyWays,
            options: ['站内消息', '短信', '语音外呼', '对讲机'], full: true,
            hint: '本规则产生的告警走哪些渠道；渠道参数在「通知与触达 > 通知渠道配置」中维护' })}

          <div class="form-group-title">去重条件</div>
          ${formItem({ label: '去重窗口（分钟）', field: 'dedup', type: 'number', value: v.dedup,
            hint: '同一火点在窗口内的告警合并为一条' })}
        </div>`,
        onOk: (box) => {
          const f = readForm(box);
          if (!f.name.trim()) { toast('规则名称不能为空', 'error'); return false; }
          f.notifyWays = f.notifyWays ? f.notifyWays.split(',').filter(Boolean) : [];
          if (!f.algo) { toast('请选择识别算法', 'error'); return false; }
          if (!f.alarmType) { toast('请选择告警类型', 'error'); return false; }
          // 兜底校验：告警类型必须属于所选算法，防止通过脚本篡改提交
          const validCodes = DB.resultsOfAlgo(f.algo, true).map(x => x.code);
          if (validCodes.indexOf(f.alarmType) < 0) {
            toast('告警类型不属于所选算法「' + f.algo + '」', 'error'); return false;
          }
          /* 唯一约束兜底：同一「算法 + 结果」只能被一条规则占用。
           * 下拉里已过滤掉被占用的，这里再校验一次，防止并发提交或脚本篡改 */
          const owner = DB.ruleOfResult(f.algo, f.alarmType, id || null);
          if (owner) {
            toast('「' + f.algo + '」的识别结果「' + DB.resultName(f.algo, f.alarmType) +
                  '」已被规则「' + owner.name + '」占用，一个识别结果只能配一条规则', 'error');
            return false;
          }
          if (!f.notifyWays.length) { toast('请至少选择一种触达方式', 'error'); return false; }
          ['confidence', 'hitCount', 'window', 'dedup'].forEach(k => { f[k] = Number(f[k]); });
          if (r) { DB.update('alarmRules', id, f); toast('修改成功'); }
          else { DB.add('alarmRules', Object.assign({ id: 'R' + Date.now().toString().slice(-4) }, f)); toast('新增成功'); }
          renderTable();
        }
      });

      /* 算法切换 → 告警类型选项跟着换（只列未被占用的结果），并自动选中第一条 */
      const algoSel = modal.box.querySelector('[data-field="algo"]');
      const typeSel = modal.box.querySelector('[data-field="alarmType"]');
      if (algoSel && typeSel) {
        algoSel.addEventListener('change', () => {
          const list = DB.availableResults(algoSel.value, id || null);
          typeSel.innerHTML = list.length
            ? list.map(res => `<option value="${res.code}">${escapeHtml(res.name)}</option>`).join('')
            : '<option value="">该算法下的识别结果已被规则占满</option>';
          typeSel.value = list.length ? list[0].code : '';
        });
      }
    }

    el.querySelector('[data-act="add"]').addEventListener('click', () => openForm(null));
    renderTable();
  }
};
