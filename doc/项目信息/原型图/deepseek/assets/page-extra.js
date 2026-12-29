/* 火情预警平台原型 · 补充页面（告警统计 / 告警归档 / 算法目录管理） */

/* ==================== 火情告警 · 告警统计 ==================== */
/* 统计口径：闭环率 / 误报率的分母为「已复核」（已闭环 + 误报），不含待确认，
 * 避免待复核积压把闭环率拉低，从而失真。 */
ROUTES.alarmStat = {
  title: '告警统计',
  render(el) {
    const state = { days: 30 };

    el.innerHTML = `
      <div class="alert alert-info">
        <b>告警统计：</b>按<b>设备分组</b>汇总告警量、闭环率、误报率与平均时长。
        统计为只读视图，数据直接来自告警记录，不做二次计算。
      </div>

      <div class="search-bar"><div class="search-row">
        <div class="item"><label>统计区间</label>
          <select class="select" style="width:130px" data-s="days">
            <option value="7">近 7 天</option><option value="30" selected>近 30 天</option>
            <option value="90">近 90 天</option><option value="365">近 1 年</option>
          </select></div>
        <span class="text-small text-muted">统计维度：设备分组</span>
      </div></div>

      <div class="stat-row" id="asCards"></div>
      <div id="asBody"></div>`;

    function reviewed() {
      // 已复核 = 已闭环 + 误报；待确认 / 已派发的还没有结论，不计入率的分母
      return DB.all('alarms').filter(a => a.status === '已闭环' || a.status === '误报');
    }

    function renderCards() {
      const all = DB.all('alarms');
      const rev = reviewed();
      const closed = rev.filter(a => a.status === '已闭环');
      const mis = rev.filter(a => a.status === '误报');
      const rate = (n) => rev.length ? Math.round(n / rev.length * 100) : 0;
      el.querySelector('#asCards').innerHTML = `
        <div class="stat-card"><div class="label">告警总量</div>
          <div class="value">${all.length}<small>条</small></div></div>
        <div class="stat-card"><div class="label">已复核</div>
          <div class="value">${rev.length}<small>条</small></div></div>
        <div class="stat-card success"><div class="label">闭环率</div>
          <div class="value">${rate(closed.length)}<small>%</small></div></div>
        <div class="stat-card warning"><div class="label">误报率</div>
          <div class="value">${rate(mis.length)}<small>%</small></div></div>`;
    }

    function renderBody() {
      const rev = reviewed();
      const groups = DB.all('groups');
      const rows = groups.map(g => {
        const devIds = g.deviceIds || [];
        const list = rev.filter(a => devIds.indexOf(a.deviceId) >= 0);
        const c = list.filter(a => a.status === '已闭环').length;
        const m = list.filter(a => a.status === '误报').length;
        const pct = (n) => list.length ? Math.round(n / list.length * 100) : 0;
        return `<tr>
          <td><b>${escapeHtml(g.name)}</b></td>
          <td class="text-small">${escapeHtml(g.owner || '—')}</td>
          <td class="center">${devIds.length}</td>
          <td class="center">${list.length}</td>
          <td class="center">${c}</td>
          <td class="center">${m}</td>
          <td class="center">${pct(c)}%</td>
          <td class="center">${pct(m)}%</td>
        </tr>`;
      }).join('');
      const ungrouped = rev.filter(a => !DB.deviceGroup(a.deviceId));
      el.querySelector('#asBody').innerHTML = `
        <div class="card">
          <div class="card-head"><h3>按设备分组统计</h3><span class="spacer"></span>
            <span class="text-small text-muted">共 ${groups.length} 个分组</span></div>
          <div class="card-body" style="padding:0 16px 16px">
            <div class="table-wrap"><table class="data">
              <thead><tr><th>设备分组</th><th>负责人</th><th class="center">设备数</th>
                <th class="center">已复核告警</th><th class="center">已闭环</th>
                <th class="center">误报</th><th class="center">闭环率</th>
                <th class="center">误报率</th></tr></thead>
              <tbody>${rows || '<tr class="empty-row"><td colspan="8">暂无数据</td></tr>'}</tbody>
            </table></div>
            ${ungrouped.length ? `<div class="alert alert-warning" style="margin-top:12px">
              另有 <b>${ungrouped.length}</b> 条告警的设备未归属任何分组，未计入上表，请先在设备分组中完成归属。
            </div>` : ''}
            <div class="alert alert-info" style="margin-top:12px">
              统计口径：闭环率 = 已闭环 ÷ 已复核；误报率 = 误报 ÷ 已复核。待确认与已派发的告警尚无结论，不计入分母。
            </div>
          </div>
        </div>`;
    }

    el.querySelector('[data-s="days"]').addEventListener('change', (e) => {
      state.days = Number(e.target.value); renderCards(); renderBody();
    });
    renderCards();
    renderBody();
  }
};

/* ==================== 火情告警 · 告警归档与统计 ==================== */
/* 归档 = 已走到终态的告警（已闭环 / 误报），是查询视图，不是数据搬运。
 * 归档页只读，不提供修改入口；已归档告警不在「告警记录」列表中出现。 */
ROUTES.alarmArchive = {
  title: '告警归档与统计',
  render(el) {
    const state = { status: '', keyword: '' };

    el.innerHTML = `
      <div class="alert alert-info">
        <b>告警归档：</b>已闭环与已误报的告警在这里沉淀，<b>只读</b>，不提供修改入口。
        统计分析请到「告警统计」页查看。
      </div>

      <div class="search-bar"><div class="search-row">
        <div class="item"><label>归档状态</label>
          <select class="select" style="width:120px" data-s="status">
            <option value="">全部</option><option>已闭环</option><option>误报</option>
          </select></div>
        <div class="item"><label>编号/设备</label>
          <input class="input" style="width:180px" data-s="keyword" placeholder="模糊搜索"></div>
        <button class="btn btn-primary" data-act="search">搜索</button>
        <button class="btn" data-act="reset">重置</button>
      </div></div>

      <div class="card">
        <div class="card-head"><h3>归档记录</h3><span class="spacer"></span>
          <span class="text-small text-muted" id="aaCount"></span></div>
        <div class="card-body" style="padding:0 16px 16px">
          <div class="table-wrap"><table class="data" id="aaTable"></table></div>
        </div>
      </div>`;

    function filtered() {
      return DB.all('alarms').filter(a => {
        if (a.status !== '已闭环' && a.status !== '误报') return false;
        if (state.status && a.status !== state.status) return false;
        if (state.keyword) {
          const kw = state.keyword;
          const dev = DB.find('devices', a.deviceId);
          if (!(a.id.includes(kw) || (dev && dev.name.includes(kw)))) return false;
        }
        return true;
      }).sort((a, b) => (a.time < b.time ? 1 : -1));
    }

    function renderTable() {
      const list = filtered();
      el.querySelector('#aaCount').textContent = '共 ' + list.length + ' 条';
      const t = el.querySelector('#aaTable');
      t.innerHTML = `
        <thead><tr><th>告警编号</th><th>设备</th><th>设备分组</th><th class="center">等级</th>
          <th>处置人</th><th>发生时间</th><th>归档结论</th>
          <th class="center">关联工单</th></tr></thead>
        <tbody>${list.length ? list.map(a => `<tr>
          <td style="font-family:monospace;font-size:12px">${a.id}</td>
          <td>${escapeHtml(DB.deviceName(a.deviceId))}</td>
          <td class="text-small">${escapeHtml(DB.deviceGroups(a.deviceId))}</td>
          <td class="center">${levelTag(a.level)}</td>
          <td>${escapeHtml(a.handler || '—')}</td>
          <td class="text-small">${escapeHtml(a.time)}</td>
          <td class="center">${statusTag(a.status)}</td>
          <td class="center">
            ${a.workOrderId ? `<button class="btn-link" data-wo="${a.workOrderId}">${a.workOrderId}</button>` : '—'}
          </td>
        </tr>`).join('') : '<tr class="empty-row"><td colspan="8">暂无归档记录</td></tr>'}</tbody>`;

      t.querySelectorAll('[data-wo]').forEach(b => b.addEventListener('click', () => {
        showWorkOrderDetail(b.dataset.wo);
      }));
    }

    el.querySelectorAll('[data-s]').forEach(inp => {
      inp.addEventListener('input', () => state[inp.dataset.s] = inp.value);
      inp.addEventListener('change', () => state[inp.dataset.s] = inp.value);
    });
    el.querySelector('[data-act="search"]').addEventListener('click', renderTable);
    el.querySelector('[data-act="reset"]').addEventListener('click', () => {
      el.querySelectorAll('[data-s]').forEach(i => { i.value = ''; state[i.dataset.s] = ''; });
      renderTable();
    });
    renderTable();
  }
};

/* ==================== 算法网关 · 算法目录管理 ==================== */
ROUTES.aiCatalog = {
  title: '算法目录管理',
  render(el) {
    const state = { keyword: '', scene: '', status: '' };

    // 算法目录里「名称 + 版本」才是唯一标识：同一算法允许登记多个版本，
    // 所以编辑/启停/删除都拿这个组合键定位，不能再用名称单独定位。
    const algoKey = a => String(a.name) + '|' + String(a.version);
    const PLATFORMS = [
      { label: '电信星河', value: 'tele' },
      { label: 'DeepSeek', value: 'deepseek' },
    ];
    const SCENE_OPTIONS = ['白天', '夜间', '林区', '草场', '多烟雾'];
    const STATUS_OPTIONS = ['草稿', '启用', '停用'];
    const platformLabel = code => (PLATFORMS.find(p => p.value === code) || {}).label || '—';
    const splitScene = scene => String(scene || '').split('/').map(s => s.trim()).filter(Boolean);

    // 适用场景是「白天 / 林区 / 草场」这类组合串，筛选项取其原子关键词
    const SCENES = [...new Set(DB.all('algos')
      .flatMap(a => String(a.scene || '').split('/'))
      .map(s => s.trim()).filter(Boolean))];

    el.innerHTML = `
      <div class="alert alert-info">
        <b>算法目录：</b>登记平台可用的识别能力，是全平台唯一的算法来源。
        抽帧策略在这里选择用哪个算法，告警规则按「算法 + 识别结果」匹配。
        同一算法名称下可配置多个版本，但同一时刻只允许一个版本启用。
      </div>

      <div class="search-bar"><div class="search-row">
        <div class="item"><label>算法名称</label>
          <input class="input" style="width:180px" data-s="keyword" placeholder="模糊搜索"></div>
        <div class="item"><label>适用场景</label>
          <select class="select" style="width:130px" data-s="scene">
            <option value="">全部</option>
            ${SCENES.map(s => `<option value="${escapeHtml(s)}">${escapeHtml(s)}</option>`).join('')}
          </select></div>
        <div class="item"><label>状态</label>
          <select class="select" style="width:120px" data-s="status">
            <option value="">全部</option><option>草稿</option><option>启用</option><option>停用</option>
          </select></div>
        <button class="btn btn-primary" data-act="search">搜索</button>
        <button class="btn" data-act="reset">重置</button>
      </div></div>

      <div class="toolbar">
        <button class="btn btn-primary" data-act="add">＋ 登记算法</button>
        <span class="spacer"></span>
        <span class="text-small text-muted" id="aicCount"></span>
      </div>

      <div class="card"><div class="card-body" style="padding:0 16px 16px">
        <div class="table-wrap"><table class="data" id="aicTable"></table></div>
        <div class="alert alert-warning" style="margin-top:12px">
          被抽帧策略引用的算法不允许停用与删除，需先修改引用它的策略；删除前也需先清空该算法下的全部结果。
        </div>
      </div></div>`;

    function resultsOf(name) {
      return DB.all('aiResults').filter(r => r.algo === name);
    }

    function rulesOf(name) {
      return DB.all('alarmRules').filter(r => r.algo === name);
    }

    function filtered() {
      return DB.all('algos').filter(a => {
        if (state.keyword && !String(a.name).includes(state.keyword)) return false;
        if (state.scene && !String(a.scene || '').includes(state.scene)) return false;
        if (state.status && a.status !== state.status) return false;
        return true;
      });
    }

    function renderTable() {
      const list = filtered();
      el.querySelector('#aicCount').textContent = '共 ' + list.length + ' 个算法';
      el.querySelector('#aicTable').innerHTML = `
        <thead><tr><th>算法名称</th><th>版本</th><th>平台</th><th>适用场景</th>
          <th class="center">超时</th><th class="center">结果数</th><th class="center">被规则引用</th>
          <th class="center">状态</th><th class="center" style="width:180px">操作</th></tr></thead>
        <tbody>${list.length ? list.map(a => {
          // 结果数与引用数实时统计，不再写死
          const n = resultsOf(a.name).length;
          const ref = rulesOf(a.name).length;
          const key = algoKey(a);
          return `<tr>
            <td><b>${escapeHtml(a.name)}</b></td>
            <td class="text-small">${escapeHtml(a.version)}</td>
            <td class="text-small">${escapeHtml(platformLabel(a.platform))}</td>
            <td class="text-small">${escapeHtml(a.scene || '—')}</td>
            <td class="center">${escapeHtml(a.timeout)}s</td>
            <td class="center ${n ? '' : 'text-muted'}">${n || '—'}</td>
            <td class="center ${ref ? '' : 'text-muted'}">${ref || '—'}</td>
            <td class="center">${statusTag(a.status)}</td>
            <td class="center ops">
              <button class="btn-link" data-edit="${escapeHtml(key)}">编辑</button>
              <button class="btn-link" data-toggle="${escapeHtml(key)}">${a.status === '启用' ? '停用' : '启用'}</button>
              <button class="btn-link danger" data-del="${escapeHtml(key)}">删除</button>
            </td></tr>`;
        }).join('') : '<tr class="empty-row"><td colspan="9">没有符合条件的算法</td></tr>'}</tbody>`;

      el.querySelectorAll('[data-edit]').forEach(b => b.addEventListener('click', () => {
        const a = DB.all('algos').find(x => algoKey(x) === b.dataset.edit);
        if (a) openAlgoForm(a);
      }));

      el.querySelectorAll('[data-toggle]').forEach(b => b.addEventListener('click', () => {
        const a = DB.all('algos').find(x => algoKey(x) === b.dataset.toggle);
        if (!a) return;
        const ref = rulesOf(a.name).length;
        if (a.status === '启用' && ref) {
          toast('该算法已被 ' + ref + ' 条告警规则引用，不能停用，请先修改这些规则', 'error');
          return;
        }
        if (a.status !== '启用') {
          // 同一算法名称同一时刻只允许一个版本启用，与后端规则保持一致
          const otherEnabled = DB.all('algos').find(x =>
            x.name === a.name && x.status === '启用' && algoKey(x) !== algoKey(a));
          if (otherEnabled) {
            toast('「' + a.name + '」的 ' + otherEnabled.version + ' 已启用，请先停用该版本', 'error');
            return;
          }
          a.status = '启用';
          toast('已启用');
        } else {
          a.status = '停用';
          toast('已停用');
        }
        DB.save();
        renderTable();
      }));

      el.querySelectorAll('[data-del]').forEach(b => b.addEventListener('click', () => {
        const a = DB.all('algos').find(x => algoKey(x) === b.dataset.del);
        if (!a) return;
        const n = resultsOf(a.name).length;
        const ref = rulesOf(a.name).length;
        if (n) {
          toast('该算法下还有 ' + n + ' 条识别结果，需先到「算法结果」里删除', 'error');
          return;
        }
        if (ref) {
          toast('该算法已被 ' + ref + ' 条告警规则引用，不能删除，请先解除引用', 'error');
          return;
        }
        confirmBox('确定删除算法「' + a.name + ' ' + a.version + '」吗？删除后不可恢复。', () => {
          DB.data.algos = DB.all('algos').filter(x => algoKey(x) !== algoKey(a));
          DB.save();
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
      state.keyword = ''; state.scene = ''; state.status = '';
      renderTable();
    });
    el.querySelector('[data-act="add"]').addEventListener('click', () => openAlgoForm(null));

    /* ---------- 登记 / 修改算法：三段式表单 ---------- */
    function clearAlgoErrors(box) {
      box.querySelectorAll('.field-err').forEach(e => e.remove());
      box.querySelectorAll('[data-field]').forEach(el => { el.style.borderColor = ''; });
    }

    // 只报第一处错误并把焦点挪过去，比一次性糊一片红字更好定位
    function failAlgo(box, field, msg) {
      const el = box.querySelector('[data-field="' + field + '"]');
      if (!el) { toast(msg, 'error'); return false; }
      el.style.borderColor = 'var(--danger)';
      const hint = document.createElement('div');
      hint.className = 'hint field-err';
      hint.style.color = 'var(--danger)';
      hint.textContent = msg;
      el.closest('.form-item').appendChild(hint);
      el.focus();
      return false;
    }

    function prepareAlgoForm(box) {
      const platformEl = box.querySelector('[data-field="platform"]');
      const uuidEl = box.querySelector('[data-field="deviceUuid"]');
      const uuidItem = uuidEl.closest('.form-item');

      // 设备 UUID 只有电信星河需要，切到别的平台就隐藏并清空，避免存下无效值
      const syncPlatform = () => {
        const isTele = platformEl.value === 'tele';
        uuidItem.style.display = isTele ? '' : 'none';
        if (!isTele) uuidEl.value = '';
      };
      platformEl.addEventListener('change', syncPlatform);
      syncPlatform();

      // 区域固定两位大写字母：边输边转大写、剔掉非法字符，省得提交时才报错
      const regionEl = box.querySelector('[data-field="region"]');
      regionEl.addEventListener('input', () => {
        regionEl.value = regionEl.value.toUpperCase().replace(/[^A-Z]/g, '').slice(0, 2);
      });

      box.querySelector('[data-test]').addEventListener('click', () => {
        const f = readForm(box);
        const out = box.querySelector('[data-test-result]');
        const url = String(f.apiUrl || '').trim();
        if (!/^https?:\/\//i.test(url)) {
          out.style.color = 'var(--danger)';
          out.textContent = '接口地址为空或格式不对，需以 http:// 或 https:// 开头';
          return;
        }
        out.style.color = 'var(--success, #67c23a)';
        out.textContent = '连接成功：HTTP 200，耗时 812 ms（演示数据）';
      });

      // 改动任一字段就清掉上一次的红字，避免旧错误一直挂在页面上
      box.querySelectorAll('[data-field]').forEach(el => {
        el.addEventListener('input', () => clearAlgoErrors(box));
        el.addEventListener('change', () => clearAlgoErrors(box));
      });
    }

    function submitAlgoForm(box, editing) {
      clearAlgoErrors(box);
      const f = readForm(box);
      const name = String(f.name || '').trim();
      const version = String(f.version || '').trim();
      const apiUrl = String(f.apiUrl || '').trim();
      const region = String(f.region || '').trim().toUpperCase();
      const deviceUuid = String(f.deviceUuid || '').trim();
      const timeout = Number(f.timeout);
      const retryTimes = Number(f.retryTimes);

      if (!name) return failAlgo(box, 'name', '算法名称不能为空');
      if (name.length > 100) return failAlgo(box, 'name', '算法名称最多 100 个字符');
      if (!version) return failAlgo(box, 'version', '版本号不能为空');
      if (!/^[vV]?[0-9]+(\.[0-9]+)*$/.test(version)) return failAlgo(box, 'version', '版本号只允许数字与小数点，如 2.1.0');
      if (!f.platform) return failAlgo(box, 'platform', '请选择 AI 平台');
      if (!apiUrl && !editing) return failAlgo(box, 'apiUrl', '首次登记必须填写接口地址');
      if (apiUrl && !/^https?:\/\//i.test(apiUrl)) return failAlgo(box, 'apiUrl', '接口地址需以 http:// 或 https:// 开头');
      if (!/^[A-Z]{2}$/.test(region)) return failAlgo(box, 'region', '区域必须是两位大写字母，如 BJ、HE');
      if (f.platform === 'tele' && !deviceUuid) return failAlgo(box, 'deviceUuid', '电信星河平台必须填写设备 UUID');
      if (!(timeout >= 5 && timeout <= 120)) return failAlgo(box, 'timeout', '超时时间需在 5 ~ 120 秒之间');
      if (!(retryTimes >= 0 && retryTimes <= 5)) return failAlgo(box, 'retryTimes', '重试次数需在 0 ~ 5 次之间');

      const all = DB.all('algos');
      // 「名称 + 版本」唯一：同一版本重复登记直接拦在表单里，不用等后端报错
      const sameKey = algoKey({ name: name, version: version });
      const dup = all.find(a => algoKey(a) === sameKey && (!editing || algoKey(a) !== algoKey(editing)));
      if (dup) return failAlgo(box, 'version', '「' + name + ' ' + version + '」已登记过，请换一个版本号');

      if (String(f.status) === '启用') {
        const enabledSameName = all.find(a => a.name === name && a.status === '启用'
          && (!editing || algoKey(a) !== algoKey(editing)));
        if (enabledSameName) {
          return failAlgo(box, 'status', '「' + name + '」的 ' + enabledSameName.version + ' 已处于启用，同一时刻只允许一个版本启用');
        }
      }

      const record = {
        name: name,
        version: version,
        // 场景控件回的是逗号串，存成列表页展示用的「白天 / 林区」样式
        scene: f.scene ? String(f.scene).split(',').filter(Boolean).join(' / ') : '',
        platform: f.platform,
        apiUrl: apiUrl,
        appId: String(f.appId || '').trim(),
        region: region,
        deviceUuid: f.platform === 'tele' ? deviceUuid : '',
        timeout: timeout,
        retryTimes: retryTimes,
        status: String(f.status),
        remark: String(f.remark || '').trim(),
      };

      if (editing) {
        // 密钥回显是掩码，留空或仍是掩码都按「保留原密钥」处理
        const rawKey = String(f.appKey || '');
        record.appKey = (rawKey && rawKey !== '******') ? rawKey : (editing.appKey || '');
        if (!apiUrl) record.apiUrl = editing.apiUrl || '';
        Object.assign(editing, record);
        DB.save();
        toast('已保存算法修改');
      } else {
        record.appKey = String(f.appKey || '');
        DB.add('algos', record);
        toast('登记成功：' + name + ' ' + version);
      }
      renderTable();
      return true;
    }

    function openAlgoForm(editing) {
      const isEdit = !!editing;
      const scenes = isEdit ? splitScene(editing.scene) : [];
      const body = `<div class="form-grid">
        <div class="form-group-title">算法基础</div>
        ${formItem({
          label: '算法名称', field: 'name', required: true,
          value: isEdit ? editing.name : '',
          placeholder: '如「烟火识别」',
          hint: '全平台唯一的算法来源；同一名称可登记多个版本，告警规则按名称匹配、不区分版本'
        })}
        ${formItem({
          label: '版本号', field: 'version', required: true,
          value: isEdit ? editing.version : '1.0.0',
          placeholder: '如 1.0.0',
          hint: '同一算法名称同一时刻只允许一个版本处于「启用」'
        })}
        ${formItem({
          label: '适用场景', field: 'scene', type: 'checkbox', value: scenes,
          options: SCENE_OPTIONS, full: true,
          hint: '可多选，抽帧策略按场景筛选算法；不选表示不限定场景'
        })}
        ${formItem({
          label: '状态', field: 'status', type: 'select',
          value: isEdit ? (editing.status || '草稿') : '草稿',
          options: STATUS_OPTIONS,
          hint: '草稿不会进入策略候选；停用不影响已生成的告警与工单'
        })}

        <div class="form-group-title">接口与超时</div>
        ${formItem({
          label: 'AI 平台', field: 'platform', type: 'select', required: true,
          value: isEdit ? (editing.platform || 'tele') : 'tele',
          options: PLATFORMS,
          hint: '决定走哪个平台的识别客户端，登记后不建议再改'
        })}
        ${formItem({
          label: '接口地址', field: 'apiUrl', required: !isEdit,
          value: isEdit ? (editing.apiUrl || '') : '',
          placeholder: 'https://识别服务地址',
          hint: isEdit ? '留空表示不修改原有地址' : '平台侧识别接口，需以 http:// 或 https:// 开头'
        })}
        ${formItem({
          label: '应用 ID', field: 'appId', value: isEdit ? (editing.appId || '') : '',
          placeholder: '平台分配的应用标识'
        })}
        ${formItem({
          label: '应用密钥', field: 'appKey', type: 'password',
          value: isEdit ? '******' : '',
          placeholder: isEdit ? '留空表示不修改' : '平台分配的应用密钥',
          hint: '保存后回显为 ******；编辑时留空或保持 ****** 均表示保留原密钥'
        })}
        ${formItem({
          label: '区域', field: 'region', required: true,
          value: isEdit ? (editing.region || '') : '',
          placeholder: 'BJ',
          hint: '两位大写省份拼音缩写，如 BJ、HE；输入自动转大写'
        })}
        ${formItem({
          label: '设备 UUID', field: 'deviceUuid',
          value: isEdit ? (editing.deviceUuid || '') : '',
          hint: '仅「电信星河」平台需要，按设备 UUID 路由到对应算法实例'
        })}
        ${formItem({
          label: '超时时间（秒）', field: 'timeout', type: 'number', required: true,
          value: isEdit ? (editing.timeout || 30) : 30, min: 5, max: 120,
          hint: '超过该时长判定本次识别失败，5 ~ 120 秒'
        })}
        ${formItem({
          label: '重试次数（次）', field: 'retryTimes', type: 'number',
          value: isEdit ? (editing.retryTimes == null ? 0 : editing.retryTimes) : 0, min: 0, max: 5,
          hint: '识别失败后的重试次数，0 表示不重试'
        })}
        <div class="full" style="display:flex;align-items:center;gap:12px">
          <button class="btn" data-test>测试连接</button>
          <span class="text-small text-muted" data-test-result>只校验地址格式，不会真正调用平台（演示）</span>
        </div>

        <div class="form-group-title">备注</div>
        ${formItem({
          label: '备注', field: 'remark', type: 'textarea', full: true, rows: 3,
          value: isEdit ? (editing.remark || '') : '',
          placeholder: '算法用途、训练数据、已知局限等，可留空'
        })}
      </div>`;

      const modal = openModal({
        title: isEdit ? '修改算法' : '登记算法',
        size: 'wide',
        body: body,
        okText: '保 存',
        onOk: box => submitAlgoForm(box, editing),
      });
      prepareAlgoForm(modal.box);
    }

    renderTable();
  }
};

/* ==================== 设备管理 · 设备自动巡检 ==================== */
ROUTES.monitorPolicy = {
  title: '设备自动巡检',
  render(el) {
    let currentId = (DB.all('policies') || [])[0]?.id || null;

    function renderAll() {
      const policies = DB.all('policies') || [];
      const p = DB.find('policies', currentId);

      el.innerHTML = `
        <div class="alert alert-info">
          <b>设备自动巡检：</b>按设定时间点与间隔巡检设备取流状态，发现掉线或异常时统一生成设备类工单。
          <b>策略与分组是一对多</b>——一条策略可被多个分组关联，一个分组只能关联一条策略。
        </div>

        <div class="toolbar">
          <button class="btn btn-primary" data-act="add">＋ 新建巡检策略</button>
          <span class="spacer"></span>
          <span class="text-small text-muted">共 ${policies.length} 条策略</span>
        </div>

        <div class="card">
          <div class="card-body" style="padding:0 16px 16px">
            <div class="table-wrap"><table class="data">
              <thead><tr><th>策略名称</th><th>判定方式</th><th class="center">失败阈值</th>
                <th class="center">离线阈值</th><th>巡检时间</th><th>关联分组</th>
                <th class="center">状态</th><th class="center" style="width:120px">操作</th></tr></thead>
              <tbody>${policies.length ? policies.map(x => {
                const gs = DB.all('groups').filter(g => g.policyId === x.id).map(g => g.name);
                return `<tr>
                  <td><b>${escapeHtml(x.name)}</b></td>
                  <td class="text-small">${escapeHtml(x.judgeMode)}</td>
                  <td class="center">${x.failThreshold} 次</td>
                  <td class="center">${x.offlineMinutes} 分</td>
                  <td class="text-small">${escapeHtml(x.startTime)} 起 · 每 ${x.intervalMinutes} 分 · ${x.inspectTimes} 次</td>
                  <td class="text-small">${gs.length ? escapeHtml(gs.join('、')) : '<span class="text-muted">未关联</span>'}</td>
                  <td class="center">${statusTag(x.status)}</td>
                  <td class="center"><button class="btn-link" data-edit="${x.id}">编辑</button></td>
                </tr>`;
              }).join('') : '<tr class="empty-row"><td colspan="8">暂无巡检策略，请点击上方新建</td></tr>'}</tbody>
            </table></div>
          </div>
        </div>

        <div class="card">
          <div class="card-head"><h3>策略详情与执行信息</h3>
            <span class="spacer"></span>
            <span class="text-small text-muted">${p ? escapeHtml(p.name) : '请选择策略'}</span></div>
          <div class="card-body" id="policyDetail">
            ${p ? renderDetail(p) : '<div class="empty">请在上方选择一条策略查看详情</div>'}
          </div>
        </div>`;

      el.querySelectorAll('[data-edit]').forEach(b => b.addEventListener('click', () => {
        currentId = b.dataset.edit; openForm(b.dataset.edit);
      }));
      el.querySelector('[data-act="add"]').addEventListener('click', () => openForm(null));
    }

    function renderDetail(p) {
      const gs = DB.all('groups').filter(g => g.policyId === p.id);
      const devs = [];
      gs.forEach(g => (g.deviceIds || []).forEach(did => {
        const d = DB.find('devices', did);
        if (d && !devs.find(x => x.id === d.id)) devs.push(d);
      }));
      const hits = devs.filter(d => d.failCount >= p.failThreshold || d.online === '离线');

      return `
        <div class="desc-list">
          ${descItem('判定方式', escapeHtml(p.judgeMode))}
          ${descItem('连续失败次数阈值', p.failThreshold + ' 次')}
          ${descItem('离线持续时间阈值', p.offlineMinutes + ' 分钟')}
          ${descItem('巡检开始时间', escapeHtml(p.startTime))}
          ${descItem('巡检间隔', p.intervalMinutes + ' 分钟')}
          ${descItem('巡检次数', p.inspectTimes + ' 次')}
          ${descItem('重复抑制窗口', p.suppressHours + ' 小时')}
          ${descItem('恢复后自动关单', p.autoClose)}
          ${descItem('关联分组', gs.length ? escapeHtml(gs.map(g => g.name).join('、')) : '未关联', true)}
        </div>

        <div class="stat-row" style="grid-template-columns:repeat(3,1fr);margin-top:16px">
          <div class="stat-card"><div class="label">关联分组</div>
            <div class="value">${gs.length}<small>个</small></div></div>
          <div class="stat-card"><div class="label">覆盖设备</div>
            <div class="value">${devs.length}<small>台</small></div></div>
          <div class="stat-card ${hits.length ? 'danger' : 'success'}"><div class="label">当前命中</div>
            <div class="value">${hits.length}<small>台</small></div></div>
        </div>

        <div class="card-head" style="border:none;padding:18px 0 8px"><h3>今日执行记录</h3></div>
        <div class="table-wrap"><table class="data">
          <thead><tr><th>轮次</th><th>执行时间</th><th>巡检范围</th><th class="center">巡检设备数</th>
            <th class="center">命中数</th><th class="center">生成工单</th><th class="center">耗时</th></tr></thead>
          <tbody>${Array.from({ length: Math.min(p.inspectTimes, 3) }, (_, i) => {
            const t = i * p.intervalMinutes;
            return `<tr>
              <td class="center">第 ${i + 1} 轮</td>
              <td class="text-small">${i === 0 ? escapeHtml(p.lastRun) : '待执行'}</td>
              <td class="text-small">${gs.length} 个分组 / ${devs.length} 台</td>
              <td class="center">${devs.length}</td>
              <td class="center ${i === 0 && hits.length ? 'text-danger' : ''}">${i === 0 ? (hits.length || '—') : '—'}</td>
              <td class="center">${i === 0 ? (hits.length || '—') : '—'}</td>
              <td class="center">${i === 0 ? '1.2 秒' : '—'}</td>
            </tr>`;
          }).join('')}</tbody>
        </table></div>

        <div class="card-head" style="border:none;padding:18px 0 8px"><h3>设备级明细（最近一次）</h3></div>
        <div class="table-wrap"><table class="data">
          <thead><tr><th>设备</th><th>所属分组</th><th class="center">在线状态</th>
            <th class="center">连续失败</th><th class="center">是否命中</th><th>处理结果</th><th>生成工单</th></tr></thead>
          <tbody>${devs.length ? devs.map(d => {
            const g = gs.find(x => (x.deviceIds || []).includes(d.id));
            const hit = d.failCount >= p.failThreshold || d.online === '离线';
            return `<tr>
              <td><b>${escapeHtml(d.name)}</b></td>
              <td class="text-small">${escapeHtml(g ? g.name : '—')}</td>
              <td class="center">${statusTag(d.online)}</td>
              <td class="center ${d.failCount >= p.failThreshold ? 'text-danger' : ''}">${d.failCount}</td>
              <td class="center">${hit ? '<span class="tag tag-danger">已命中</span>'
                : '<span class="tag tag-success">正常</span>'}</td>
              <td class="text-small">${hit ? '生成设备类工单' : '—'}</td>
              <td class="text-small" style="font-family:monospace">${hit ? 'WO2026111900' + (d.id.slice(-1)) : '—'}</td>
            </tr>`;
          }).join('') : '<tr class="empty-row"><td colspan="7">该策略未关联分组或无设备</td></tr>'}</tbody>
        </table></div>`;
    }

    function openForm(id) {
      const p = id ? DB.find('policies', id) : null;
      const groups = DB.all('groups');
      // 已被其他策略关联的分组不能重复选择（一个分组只关联一条策略）
      const takenGroups = groups.filter(g => g.policyId && g.policyId !== id);
      const availGroups = groups.filter(g => !g.policyId || g.policyId === id);
      const linked = p ? groups.filter(g => g.policyId === p.id).map(g => g.id) : [];

      openModal({
        title: p ? '编辑巡检策略' : '新建巡检策略',
        size: 'wide',
        body: `<div class="form-grid">
          ${formItem({ label: '策略名称', field: 'name', value: p?.name || '', required: true, full: true })}
          ${formItem({ label: '判定方式', field: 'judgeMode', type: 'select',
            value: p?.judgeMode || '两者同时满足',
            options: ['连续失败次数', '离线持续时长', '两者同时满足'],
            hint: '选「同时满足」需两个条件都达标才判定命中' })}
          ${formItem({ label: '连续失败次数阈值', field: 'failThreshold', type: 'number',
            value: p?.failThreshold || 5, hint: '设得过小会被网络抖动误触发' })}
          ${formItem({ label: '离线持续时间阈值（分钟）', field: 'offlineMinutes', type: 'number',
            value: p?.offlineMinutes || 30 })}

          <div class="form-group-title">巡检时间</div>
          ${formItem({ label: '巡检开始时间', field: 'startTime', type: 'time',
            value: p?.startTime || '08:00', hint: '每天从这个时间点开始第一轮巡检' })}
          ${formItem({ label: '巡检间隔（分钟）', field: 'intervalMinutes', type: 'number',
            value: p?.intervalMinutes || 60, hint: '两轮巡检之间的间隔' })}
          ${formItem({ label: '巡检次数（次）', field: 'inspectTimes', type: 'number',
            value: p?.inspectTimes || 3, hint: '每次从开始时间起执行多少轮，如 8:00 起、间隔 60 分、3 次 → 8:00/9:00/10:00' })}

          <div class="form-group-title">重复抑制</div>
          ${formItem({ label: '重复抑制窗口（小时）', field: 'suppressHours', type: 'number',
            value: p?.suppressHours || 2, hint: '同一设备在窗口内只生成一张工单' })}
          ${formItem({ label: '恢复后自动关闭工单', field: 'autoClose', type: 'select',
            value: p?.autoClose || '否', options: ['否', '是'], hint: '默认否，避免设备抖动误关' })}

          <div class="form-group-title">关联分组（多选：一条策略可关联多个分组，一个分组只关联一条策略）</div>
          <div class="form-item" style="grid-column:1 / -1">
            <label>关联分组</label>
            <div class="checkbox-group" data-field="groupIds">
              ${availGroups.length ? availGroups.map(g => `
                <label class="checkbox-item">
                  <input type="checkbox" value="${g.id}" ${linked.includes(g.id) ? 'checked' : ''}>
                  <span>${escapeHtml(g.name)}</span>
                </label>`).join('') : '<span class="text-muted">没有可用分组</span>'}
            </div>
            <div class="hint">
              可多选。已被其他策略关联的分组不在此列表${takenGroups.length ? '：' + takenGroups.map(g => g.name).join('、') : ''}
            </div>
          </div>
        </div>
        <div class="alert alert-warning" style="margin-top:12px">
          巡检命中后<b>统一生成设备类工单</b>，不再区分严重程度分档。
        </div>`,
        onOk: (box) => {
          const f = readForm(box);
          if (!f.name.trim()) { toast('策略名称不能为空', 'error'); return false; }
          const sel = box.querySelector('[data-field="groupIds"]');
          // 复选框取值：一个策略可关联多个分组
          const picked = sel
            ? Array.from(sel.querySelectorAll('input[type="checkbox"]:checked')).map(c => c.value).filter(Boolean)
            : [];
          const payload = {
            name: f.name, judgeMode: f.judgeMode,
            failThreshold: Number(f.failThreshold), offlineMinutes: Number(f.offlineMinutes),
            startTime: f.startTime, intervalMinutes: Number(f.intervalMinutes),
            inspectTimes: Number(f.inspectTimes),
            suppressHours: Number(f.suppressHours), autoClose: f.autoClose,
          };
          let pid = id;
          if (p) { DB.update('policies', id, payload); toast('修改成功'); }
          else {
            const np = DB.add('policies', Object.assign({ id: 'P' + Date.now().toString().slice(-4),
              status: '启用', lastRun: '—' }, payload));
            pid = np.id; currentId = np.id;
            toast('新建成功');
          }
          // 更新分组的关联关系：先解除本策略原有分组，再按新选择绑定
          DB.all('groups').forEach(g => {
            if (g.policyId === pid && !picked.includes(g.id)) DB.update('groups', g.id, { policyId: '' });
          });
          picked.forEach(gid => DB.update('groups', gid, { policyId: pid }));
          renderAll();
        }
      });
    }

    renderAll();
  }
};
