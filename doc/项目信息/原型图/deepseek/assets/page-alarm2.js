/* 火情预警平台原型 · 告警管理 / 通知与触达 二级页面
 * 每个二级模块 = 一个独立路由
 */

/* 注：告警记录 / 告警规则配置 / 告警统计 / 告警归档 已分别独立成页，
 * 见 page-new.js（告警记录）与 page-alarm.js（告警规则配置）、page-extra.js（告警统计、告警归档） */

/* ==================== 通知与触达 ==================== */

/* 五种渠道类型：一种类型只允许一行（与后端 uk_channel_type 一致） */
const NOTIFY_TYPES = [
  { type: 'in_site',  name: '站内消息' },
  { type: 'sms',      name: '短信' },
  { type: 'voice',    name: '语音外呼' },
  { type: 'intercom', name: '对讲' },
  { type: 'push',     name: 'APP推送' },
];

/* 每种类型需要的非密参数（键名与后端 requiredConfigKeys 一致） */
const NOTIFY_FIELDS = {
  in_site:  [],
  sms:      [{ key: 'apiUrl', label: '发送地址' }, { key: 'sign', label: '短信签名' },
             { key: 'templateId', label: '模板ID' }],
  voice:    [{ key: 'apiUrl', label: '外呼地址' }, { key: 'templateId', label: '模板ID' },
             { key: 'fromNumber', label: '主叫号码' }],
  intercom: [{ key: 'apiUrl', label: '对接地址' }, { key: 'channelCode', label: '频道号' }],
  push:     [{ key: 'apiUrl', label: '服务地址' }, { key: 'appId', label: '应用标识' }],
};

/* 需要凭证的类型（密钥/证书加密存 app_key_cipher，页面只显示掩码） */
const NOTIFY_CRED = { sms: true, voice: true, push: true };

/* 计算参数齐全度：缺项要点名，前端与后端同一套口径 */
function notifyMissing(ch) {
  const miss = (NOTIFY_FIELDS[ch.type] || [])
    .filter(f => !String((ch.config || {})[f.key] || '').trim())
    .map(f => f.key);
  if (NOTIFY_CRED[ch.type] && !ch.appKeyMasked) miss.push('凭证(appKey)');
  return miss.length ? '缺少参数：' + miss.join('、') : '';
}

ROUTES.notifyChannel = {
  title: '通知渠道配置',
  render(el) {
    function paint() {
      const rows = DB.all('notifyChannels');
      const configuredTypes = rows.map(r => r.type);

      el.innerHTML = `
        <div class="alert alert-info">
          <b>本页只配置渠道参数。</b>一种渠道类型只能配一行；告警派发时按「降级顺序」从小到大逐个尝试，
          成功即停；参数齐全（需凭证的渠道也已配凭证）才会出现在「告警规则配置」的「触达方式」下拉里。
          本页不决定哪条告警发给谁。
        </div>

        <div class="toolbar">
          <button class="btn btn-primary" data-act="add">+ 新增渠道</button>
          <span class="spacer"></span>
          <span class="text-small text-muted">共 ${rows.length} 个渠道，已启用 ${rows.filter(r => r.enabled).length} 个</span>
        </div>

        <div class="table-wrap"><table class="data">
          <thead><tr>
            <th>渠道名称</th><th class="center">渠道类型</th><th class="center">降级顺序</th>
            <th class="center">参数齐全</th><th class="center">凭证</th><th class="center">状态</th>
            <th>最近连通测试</th><th class="center">操作</th>
          </tr></thead>
          <tbody>${rows.map(r => {
            const miss = notifyMissing(r);
            return `<tr>
              <td>${escapeHtml(r.name)}</td>
              <td class="center"><span class="tag tag-info">${escapeHtml(r.typeName)}</span></td>
              <td class="center">${r.degradeOrder || 0}</td>
              <td class="center">${miss
                ? `<span class="tag tag-danger" title="${escapeHtml(miss)}">缺失</span>`
                : `<span class="tag tag-success">齐全</span>`}</td>
              <td class="center text-small">${r.appKeyMasked || '<span class="text-muted">未配置</span>'}</td>
              <td class="center">${r.enabled
                ? '<span class="tag tag-success">启用</span>'
                : '<span class="tag tag-info">停用</span>'}</td>
              <td class="text-small">${r.testStatus === '通过'
                ? `<span class="tag tag-success">通过</span>`
                : r.testStatus === '失败'
                  ? `<span class="tag tag-danger">失败</span>`
                  : '<span class="tag tag-info">未测试</span>'}
                ${r.testTime ? `<span class="text-muted"> ${escapeHtml(r.testTime)}</span>` : ''}
                ${r.testMessage ? `<div class="text-muted">${escapeHtml(r.testMessage)}</div>` : ''}</td>
              <td class="center">
                <button class="btn-link" data-test="${r.id}">测试</button>
                <button class="btn-link" data-edit="${r.id}">配置</button>
                <button class="btn-link" data-toggle="${r.id}">${r.enabled ? '停用' : '启用'}</button>
              </td>
            </tr>`;
          }).join('')}</tbody>
        </table></div>

        <div class="alert alert-warning">
          说明：只有「参数齐全」的渠道会被派发；缺参渠道会被跳过并写一条失败记录，页面「通知记录」里能看到原因。
        </div>`;

      el.querySelectorAll('[data-toggle]').forEach(b => b.addEventListener('click', () => {
        const ch = DB.find('notifyChannels', b.dataset.toggle);
        ch.enabled = !ch.enabled;
        DB.update('notifyChannels', ch.id, { enabled: ch.enabled });
        toast(`${ch.name} 已${ch.enabled ? '启用' : '停用'}`);
        paint();
      }));

      el.querySelectorAll('[data-test]').forEach(b => b.addEventListener('click', () => {
        const ch = DB.find('notifyChannels', b.dataset.test);
        const miss = notifyMissing(ch);
        if (miss) {
          // 缺参不做前端拦截：直接把缺项打在结果里，和后端一致
          DB.update('notifyChannels', ch.id, { testStatus: '失败', testTime: now(), testMessage: miss });
          toast(`${ch.name}：${miss}`, 'error');
          paint();
          return;
        }
        confirmBox(`连通性测试会向当前登录账号真实发送一条测试通知，确认继续？`, () => {
          DB.update('notifyChannels', ch.id, {
            testStatus: '通过', testTime: now(),
            testMessage: '测试成功：已向当前账号发送一条测试通知',
          });
          toast(`${ch.name} 连通性测试：发送成功`);
          paint();
        }, { title: '连通性测试' });
      }));

      el.querySelectorAll('[data-edit]').forEach(b => b.addEventListener('click', () => {
        const ch = DB.find('notifyChannels', b.dataset.edit);
        openChannelForm(ch);
      }));

      el.querySelector('[data-act="add"]').addEventListener('click', () => {
        const left = NOTIFY_TYPES.filter(t => !configuredTypes.includes(t.type));
        if (!left.length) {
          toast('五种渠道类型都已配置，一种类型只允许一行', 'error');
          return;
        }
        openChannelForm(null, left);
      });
    }

    /* 新增 / 编辑表单：参数按类型动态渲染 */
    function openChannelForm(ch, allowedTypes) {
      const isEdit = !!ch;
      const initType = ch ? ch.type : (allowedTypes ? allowedTypes[0].type : 'in_site');
      const typeOptions = isEdit
        ? NOTIFY_TYPES.filter(t => t.type === ch.type)
        : allowedTypes || NOTIFY_TYPES;

      function buildBody(type) {
        const fields = NOTIFY_FIELDS[type] || [];
        return `
          <div class="form-grid">
            ${formItem({ label: '渠道名称', field: 'name', value: ch ? ch.name : (NOTIFY_TYPES.find(t => t.type === type) || {}).name, required: true })}
            ${formItem({ label: '渠道类型', field: 'type', type: 'select',
              options: typeOptions.map(t => ({ label: t.name, value: t.type })),
              value: type, disabled: isEdit,
              hint: isEdit ? '类型不可改，要换类型请删除后重建' : '一种渠道类型只允许配置一行' })}
            ${formItem({ label: '降级顺序', field: 'order', type: 'number',
              value: ch ? ch.degradeOrder : 0, hint: '升序逐个尝试，成功即停；0 表示未设置' })}
            ${formItem({ label: '渠道状态', field: 'status', type: 'select',
              options: [{ label: '启用', value: '1' }, { label: '停用', value: '0' }],
              value: ch ? (ch.enabled ? '1' : '0') : '1' })}
          </div>
          ${fields.length ? `<div class="form-grid" style="margin-top:10px">
            ${fields.map(f => formItem({
              label: f.label + '（必填）', field: 'cfg_' + f.key, value: ch ? (ch.config || {})[f.key] : '',
            })).join('')}
          </div>` : `<div class="alert alert-info">站内消息走 SSE 推送，无需填写接口参数。</div>`}
          ${NOTIFY_CRED[type] ? `<div class="form-grid" style="margin-top:10px">
            ${formItem({ label: '凭证（必填）', field: 'appKey', type: 'password',
              value: '',
              hint: ch && ch.appKeyMasked ? '已配置，留空表示沿用原凭证' : '服务商提供的账号密钥/签名密钥，加密存储' })}
          </div>` : ''}
          <div class="form-grid" style="margin-top:10px">
            ${formItem({ label: '备注', field: 'remark', value: ch ? (ch.remark || '') : '' })}
          </div>`;
      }

      const modal = openModal({
        title: isEdit ? '配置通知渠道' : '新增通知渠道',
        size: 'wide',
        body: `<div id="notify-form-wrap">${buildBody(initType)}</div>`,
        onOk: (box) => {
          const f = readForm(box);
          const type = isEdit ? ch.type : f.type;
          const config = {};
          (NOTIFY_FIELDS[type] || []).forEach(x => { config[x.key] = (f['cfg_' + x.key] || '').trim(); });
          const ordered = { type, typeName: (NOTIFY_TYPES.find(t => t.type === type) || {}).name,
                            name: (f.name || '').trim(), enabled: f.status === '1',
                            degradeOrder: Number(f.order) || 0, config,
                            remark: (f.remark || '').trim() };
          const miss = notifyMissing({
            ...ordered,
            appKeyMasked: (f.appKey || '').trim() ? '******' : (ch ? ch.appKeyMasked : ''),
          });
          if (!ordered.name) { toast('请填写渠道名称', 'error'); return false; }
          if (miss) { toast(miss, 'error'); return false; }
          // 一种类型一行：新增时再兜一次
          if (!isEdit && DB.all('notifyChannels').some(r => r.type === type)) {
            toast('该渠道类型已配置，一种渠道类型只允许一行', 'error');
            return false;
          }
          const patch = {
            ...ordered,
            appKeyMasked: (f.appKey || '').trim() ? '******' : (ch ? ch.appKeyMasked : ''),
            complete: !miss, missing: miss,
          };
          if (isEdit) {
            DB.update('notifyChannels', ch.id, patch);
          } else {
            DB.add('notifyChannels', { id: uid('N'), ...patch,
              testStatus: '未测试', testTime: '', testMessage: '', complete: !miss, missing: miss });
          }
          toast(isEdit ? '渠道配置已保存' : '渠道已新增');
          paint();
        },
      });

      // 类型切换时重绘参数区
      const typeSel = modal.box.querySelector('[data-field="type"]');
      if (typeSel) {
        typeSel.addEventListener('change', () => {
          const wrap = modal.box.querySelector('#notify-form-wrap');
          let draftType = typeSel.value;
          wrap.innerHTML = buildBody(draftType);
          const again = wrap.querySelector('[data-field="type"]');
          again.value = draftType;
          again.addEventListener('change', () => {
            wrap.innerHTML = buildBody(again.value);
            bindType(again.value);
          });
        });
      }
      function bindType(t) {
        const again = modal.box.querySelector('[data-field="type"]');
        if (again) again.addEventListener('change', () => { modal.box.querySelector('#notify-form-wrap').innerHTML = buildBody(again.value); bindType(again.value); });
      }
    }

    paint();
  }
};

ROUTES.notifyRecord = {
  title: '通知记录',
  render(el) {
    const EVENT_OPTIONS = ['火情告警', '工单', '节点过载', '消息积压', '连通性测试'];
    const STATUS_OPTIONS = ['已发送', '失败', '已送达', '重发中'];
    const state = { keyword: '', eventType: '', status: '' };

    function paint() {
      const all = DB.all('notices');
      const list = all.filter(n =>
        (!state.eventType || n.eventType === state.eventType)
        && (!state.status || n.status === state.status)
        && (!state.keyword || [n.id, n.bizNo, n.receiver, n.content].join(' ')
              .toLowerCase().includes(state.keyword.toLowerCase())));

      el.innerHTML = `
        <div class="alert alert-info">
          记录只反映实际发送结果（含失败原因），用于追溯与重发；导出<b>只覆盖火情告警事件</b>，
          工单/节点过载等事件不在导出范围。
        </div>

        <div class="toolbar">
          ${formItem({ label: '模糊搜索', field: 'kw', value: state.keyword, placeholder: '编号/业务编号/接收人' })}
          ${formItem({ label: '事件类型', field: 'ev', type: 'select', value: state.eventType,
            options: ['', ...EVENT_OPTIONS] })}
          ${formItem({ label: '发送状态', field: 'st', type: 'select', value: state.status,
            options: ['', ...STATUS_OPTIONS] })}
          <span class="spacer"></span>
          <button class="btn" data-act="export" ${state.eventType && state.eventType !== '火情告警' ? 'disabled title="导出只覆盖火情告警事件"' : ''}>导出</button>
          <button class="btn btn-primary" data-act="query">查询</button>
          <button class="btn" data-act="reset">重置</button>
        </div>

        <div class="table-wrap"><table class="data">
          <thead><tr>
            <th>编号</th><th>事件类型</th><th>业务编号</th><th>通知方式</th><th>接收人</th>
            <th class="center">状态</th><th>失败原因</th><th class="center">次数</th>
            <th>发送时间</th><th>送达时间</th><th class="center">操作</th>
          </tr></thead>
          <tbody>${list.map(n => `<tr>
            <td style="font-family:monospace;font-size:12px">${escapeHtml(n.id)}</td>
            <td class="center"><span class="tag ${n.eventType === '火情告警' ? 'tag-danger' : 'tag-info'}">${escapeHtml(n.eventType)}</span></td>
            <td style="font-family:monospace;font-size:12px">${escapeHtml(n.bizNo)}</td>
            <td class="text-small">${escapeHtml(n.channel)}</td>
            <td class="text-small">${escapeHtml(n.receiver)}</td>
            <td class="center">${statusTag(n.status)}</td>
            <td class="text-small">${n.failReason ? escapeHtml(n.failReason) : '<span class="text-muted">—</span>'}</td>
            <td class="center">${n.sendCount || 1}</td>
            <td class="text-small">${escapeHtml(n.sendTime)}</td>
            <td class="text-small">${n.deliverTime ? escapeHtml(n.deliverTime) : '<span class="text-muted">—</span>'}</td>
            <td class="center">
              <button class="btn-link" data-view="${n.id}">查看</button>
              <button class="btn-link" data-resend="${n.id}" ${(n.status === '失败' || n.status === '重发中') ? '' : 'disabled title="只有失败/重发中的记录可以重发"'}>重发</button>
            </td>
          </tr>`).join('')}</tbody>
        </table></div>
        <div class="text-small text-muted" style="margin-top:8px">当前条件命中 ${list.length} 条（共 ${all.length} 条）</div>`;

      el.querySelector('[data-act="query"]').addEventListener('click', () => {
        const f = readForm(el);
        state.keyword = f.kw || '';
        state.eventType = f.ev || '';
        state.status = f.st || '';
        paint();
      });
      el.querySelector('[data-act="reset"]').addEventListener('click', () => {
        state.keyword = ''; state.eventType = ''; state.status = '';
        paint();
      });
      el.querySelector('[data-act="export"]').addEventListener('click', () => {
        if (state.eventType && state.eventType !== '火情告警') {
          toast('只支持导出火情告警通知，请把事件类型切到「火情告警」', 'error');
          return;
        }
        toast(`已导出 ${list.filter(n => n.eventType === '火情告警').length} 条火情告警通知`);
      });

      el.querySelectorAll('[data-view]').forEach(b => b.addEventListener('click', () => {
        const n = DB.all('notices').find(x => x.id === b.dataset.view);
        openModal({
          title: '通知记录详情',
          size: 'wide',
          hideFooter: true,
          body: `<div class="desc-grid">
            ${descItem('通知编号', n.id)}
            ${descItem('事件类型', n.eventType)}
            ${descItem('业务编号', n.bizNo)}
            ${descItem('通知方式', n.channel, false)}
            ${descItem('接收人', n.receiver)}
            ${descItem('发送状态', n.status)}
            ${descItem('发送次数', String(n.sendCount || 1))}
            ${descItem('失败原因', n.failReason || '—', true)}
            ${descItem('发送时间', n.sendTime)}
            ${descItem('送达时间', n.deliverTime || '—')}
            ${descItem('重发时间', n.resendTime || '—')}
            ${descItem('重发人', n.resendUser || '—')}
          </div>`,
        });
      }));

      el.querySelectorAll('[data-resend]').forEach(b => b.addEventListener('click', () => {
        const n = DB.all('notices').find(x => x.id === b.dataset.resend);
        confirmBox('重发会真实调用渠道接口，确认重发这条通知？', () => {
          DB.update('notices', n.id, {
            status: '重发中', sendCount: (n.sendCount || 1) + 1,
            resendTime: now(), resendUser: (DB.data.currentUser && DB.data.currentUser.name) || 'admin',
          });
          toast('已提交重发');
          paint();
        }, { title: '重发通知' });
      }));
    }

    paint();
  }
};
