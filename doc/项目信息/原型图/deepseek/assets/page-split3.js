/* 火情预警平台原型 · 抽帧策略配置（独立路由） */

/* 抽帧策略配置：按设备分组配置，一条策略可覆盖多个分组 */
ROUTES.strategy = {
  title: '抽帧策略配置',
  render(el) {
    let keyword = '';
    el.innerHTML = `
      <div class="alert alert-info">
        <b>策略按设备分组下发：</b>一条策略可以同时覆盖多个设备分组（多选）；设备通过所属分组拿到抽帧参数，
        不属于任何被策略覆盖的分组时视为<b>未配置</b>。
      </div>
      <div class="search-bar">
        <div class="search-row">
          <div class="item"><label>策略或分组</label>
            <input class="input" style="width:220px" id="strKeyword" placeholder="模糊搜索策略 ID / 分组名"></div>
          <button class="btn btn-primary" data-act="search">搜索</button>
          <button class="btn" data-act="reset">重置</button>
        </div>
      </div>
      <div class="toolbar">
        <button class="btn btn-primary" data-act="add">＋ 新增策略</button>
        <span class="spacer"></span><span class="text-small text-muted" id="strCount"></span>
      </div>
      <div class="card"><div class="card-body" style="padding:0 16px 16px">
        <div class="table-wrap"><table class="data" id="strTable"></table>
      </div></div>`;

    function ruleNames(s) {
      return (s.ruleIds || []).map(rid => (DB.find('alarmRules', rid) || {}).name || rid).join('、') || '—';
    }

    function filtered() {
      const kw = keyword.trim().toLowerCase();
      const list = DB.all('strategies');
      if (!kw) return list;
      return list.filter(s => (s.id + ' ' + (s.groupNames || '')).toLowerCase().indexOf(kw) >= 0);
    }

    function renderTable() {
      const list = filtered();
      el.querySelector('#strCount').textContent = '共 ' + list.length + ' 条策略';
      const t = el.querySelector('#strTable');
      t.innerHTML = `
        <thead><tr><th>策略 ID</th><th>覆盖设备分组</th><th class="center">抽帧间隔</th>
          <th class="center">张数</th><th class="center">图片规格</th><th>识别算法</th>
          <th>绑定告警规则</th><th class="center">复用窗口</th><th class="center">状态</th>
          <th class="center" style="width:150px">操作</th></tr></thead>
        <tbody>${list.length ? list.map(s => `<tr>
          <td style="font-family:monospace"><b>${s.id}</b></td>
          <td class="text-small">${escapeHtml(s.groupNames || '—')}</td>
          <td class="center">${s.interval} 秒</td>
          <td class="center">${s.grabCount === 0 ? '持续' : s.grabCount + ' 张'}</td>
          <td class="center text-small">${s.imgW}×${s.imgH}</td>
          <td class="text-small">${escapeHtml((s.algos || []).join('、') || '—')}</td>
          <td class="text-small">${escapeHtml(ruleNames(s))}</td>
          <td class="center">${s.reuseEnabled === '启用'
            ? '<span class="text-success">' + s.reuseWindow + ' 分</span>'
            : '<span class="text-muted">关闭</span>'}</td>
          <td class="center">${statusTag(s.status)}</td>
          <td class="center ops">
            <button class="btn-link" data-edit="${s.id}">修改</button>
            <button class="btn-link danger" data-del="${s.id}">删除</button>
          </td></tr>`).join('') : '<tr class="empty-row"><td colspan="10">没有符合条件的策略</td></tr>'}</tbody>`;
      t.querySelectorAll('[data-edit]').forEach(b => b.addEventListener('click', () => openForm(b.dataset.edit)));
      t.querySelectorAll('[data-del]').forEach(b => b.addEventListener('click', () => {
        confirmBox('确定删除该策略吗？其覆盖的分组将变为「未配置」，直到为它们配置新策略。', () => {
          DB.remove('strategies', b.dataset.del); toast('删除成功'); renderTable();
        });
      }));
    }

    function openForm(id) {
      const s = id ? DB.find('strategies', id) : null;
      const isEdit = !!s;
      const v = s || {
        groupIds: [], interval: 60, grabCount: 1, streamType: 'flv', timeStart: '00:00',
        imgW: 1280, imgH: 720, quality: 80, algos: [], ruleIds: [],
        connectTimeout: 10000, readTimeout: 10000, retryCount: 0, retryBackoff: 10,
        aiMinInterval: 0, aiConcurrency: 0, aiBackoffThreshold: 5, aiBackoffSeconds: 60,
        reuseEnabled: '停用', reuseWindow: 5, reuseRange: '同设备分组',
      };
      const enabledAlgos = DB.all('algos').filter(a => a.status === '启用');
      const rulesOf = algos => DB.all('alarmRules')
        .filter(r => r.status !== '停用' && algos.indexOf(r.algo) >= 0)
        .map(r => ({
          value: r.id,
          label: r.name + '（' + r.algo + ' / ' + (DB.resultName(r.algo, r.alarmType) || r.alarmType) + '）',
        }));
      const ruleItem = (algos, picked) => formItem({
        label: '绑定告警规则', field: 'ruleIds', type: 'checkbox', full: true,
        value: picked || [], options: rulesOf(algos),
        hint: algos.length
          ? '只列出所选识别算法下的规则；一条策略可绑定多条规则，命中哪条就按哪条的等级与触达方式走'
          : '先选识别算法，这里才会列出该算法下的告警规则',
      });

      const m = openModal({
        title: isEdit ? '修改策略 ' + s.id : '新增抽帧策略',
        size: 'wide',
        body: `<div class="form-grid">
          <div class="form-group-title">基础参数</div>
          ${formItem({ label: '覆盖设备分组', field: 'groupIds', type: 'checkbox', required: true,
            value: v.groupIds, full: true,
            options: DB.all('groups').map(g => ({ value: g.id, label: g.name + '（' + g.id + '）' })),
            hint: '一条策略可覆盖多个分组；同一分组只能被一条策略覆盖，跨策略冲突时保存会被拒绝' })}
          ${formItem({ label: '抽帧间隔（秒）', field: 'interval', type: 'number', value: v.interval, min: 5, max: 3600 })}
          ${formItem({ label: '每次抽帧张数', field: 'grabCount', type: 'number', value: v.grabCount,
            hint: '0 表示持续抽帧' })}
          ${formItem({ label: '流类型', field: 'streamType', type: 'select', value: v.streamType,
            options: ['flv', 'rtmp', 'rtsp'] })}

          <div class="form-group-title">生效时段</div>
          ${formItem({ label: '生效时段开始', field: 'timeStart', type: 'time', value: v.timeStart,
            hint: '从该时刻起生效，到次日同一时刻为新周期' })}

          <div class="form-group-title">图片规格</div>
          ${formItem({ label: '图片宽度（像素）', field: 'imgW', type: 'number', value: v.imgW })}
          ${formItem({ label: '图片高度（像素）', field: 'imgH', type: 'number', value: v.imgH })}
          ${formItem({ label: '图片质量（1-100）', field: 'quality', type: 'number', value: v.quality })}

          <div class="form-group-title">识别与告警</div>
          ${formItem({ label: '识别算法', field: 'algos', type: 'checkbox', required: true, full: true,
            value: v.algos,
            options: enabledAlgos.map(a => ({ value: a.name, label: a.name + ' ' + a.version })),
            hint: '可多选；一条策略可用多个算法做识别，告警规则再按算法匹配' })}
          <div class="form-item full" id="ruleWrap">${ruleItem(v.algos, v.ruleIds)}</div>

          <div class="form-group-title">拉流与重试</div>
          ${formItem({ label: '连接超时（毫秒）', field: 'connectTimeout', type: 'number', value: v.connectTimeout })}
          ${formItem({ label: '读取超时（毫秒）', field: 'readTimeout', type: 'number', value: v.readTimeout })}
          ${formItem({ label: '失败重试次数', field: 'retryCount', type: 'number', value: v.retryCount })}
          ${formItem({ label: '重试退避间隔（秒）', field: 'retryBackoff', type: 'number', value: v.retryBackoff })}

          <div class="form-group-title">画面复用窗口</div>
          ${formItem({ label: '启用画面复用', field: 'reuseEnabled', type: 'select', value: v.reuseEnabled,
            options: ['启用', '停用'] })}
          ${formItem({ label: '复用时间窗口（分钟）', field: 'reuseWindow', type: 'number', value: v.reuseWindow,
            min: 1, max: 60 })}
          ${formItem({ label: '复用判定范围', field: 'reuseRange', type: 'select', value: v.reuseRange,
            options: ['同设备分组', '全设备'] })}
        </div>`,
        onOk: (box) => {
          const f = readForm(box);
          const groupIds = (f.groupIds || '').split(',').filter(Boolean);
          const algos = (f.algos || '').split(',').filter(Boolean);
          const ruleIds = (f.ruleIds || '').split(',').filter(Boolean);
          if (!groupIds.length) { toast('请至少选择一个设备分组', 'error'); return false; }
          if (!algos.length) { toast('请至少选择一个识别算法', 'error'); return false; }
          const conflict = DB.all('strategies').find(x => x.id !== id &&
            groupIds.some(g => (x.groupIds || []).indexOf(g) >= 0));
          if (conflict) {
            toast('分组已被策略 ' + conflict.id + ' 覆盖，请先在该策略中解除后再分配', 'error');
            return false;
          }
          const payload = Object.assign({}, f);
          ['interval', 'grabCount', 'imgW', 'imgH', 'quality', 'retryCount', 'retryBackoff',
           'aiMinInterval', 'aiConcurrency', 'aiBackoffThreshold', 'aiBackoffSeconds',
           'reuseWindow', 'connectTimeout', 'readTimeout'].forEach(key => {
            payload[key] = Number(payload[key]);
          });
          payload.groupIds = groupIds;
          payload.groupNames = groupIds
            .map(g => (DB.find('groups', g) || {}).name || g).join('、');
          payload.algos = algos;
          payload.ruleIds = ruleIds;
          if (isEdit) { DB.update('strategies', id, payload); toast('修改成功'); }
          else {
            DB.add('strategies', Object.assign(
              { id: 'S' + String(Date.now()).slice(-4), status: '已生效' }, payload));
            toast('新增成功');
          }
          renderTable();
        },
      });

      /* 识别算法变化 → 重新渲染「绑定告警规则」，并保留仍然可用的已选规则 */
      const algoBoxes = m.box.querySelectorAll('[data-cb="algos"]');
      algoBoxes.forEach(cb => cb.addEventListener('change', () => {
        const pickedAlgos = Array.from(algoBoxes).filter(x => x.checked).map(x => x.value);
        const wrap = m.box.querySelector('#ruleWrap');
        const kept = Array.from(wrap.querySelectorAll('[data-cb="ruleIds"]'))
          .filter(x => x.checked).map(x => x.value);
        const stillValid = rulesOf(pickedAlgos)
          .filter(o => kept.indexOf(o.value) >= 0).map(o => o.value);
        wrap.innerHTML = ruleItem(pickedAlgos, stillValid);
      }));
    }

    el.querySelector('[data-act="search"]').addEventListener('click', () => {
      keyword = el.querySelector('#strKeyword').value; renderTable();
    });
    el.querySelector('[data-act="reset"]').addEventListener('click', () => {
      el.querySelector('#strKeyword').value = ''; keyword = ''; renderTable();
    });
    el.querySelector('[data-act="add"]').addEventListener('click', () => openForm(null));
    renderTable();
  }
};
