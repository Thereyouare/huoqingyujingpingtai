/* 火情预警平台原型 · UI 工具库 */

/* ---------- 提示 ---------- */
function toast(msg, type = 'success') {
  let wrap = document.querySelector('.toast-wrap');
  if (!wrap) {
    wrap = document.createElement('div');
    wrap.className = 'toast-wrap';
    document.body.appendChild(wrap);
  }
  const icons = { success: '✓', error: '✕', warning: '!', info: 'i' };
  const el = document.createElement('div');
  el.className = `toast toast-${type}`;
  el.innerHTML = `<span>${icons[type] || ''}</span><span>${escapeHtml(msg)}</span>`;
  wrap.appendChild(el);
  setTimeout(() => {
    el.style.opacity = '0';
    el.style.transition = 'opacity .25s';
    setTimeout(() => el.remove(), 260);
  }, 2200);
}

function escapeHtml(s) {
  return String(s == null ? '' : s)
    .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
}

/* ---------- 弹窗 ---------- */
let modalStack = [];

function openModal(opts) {
  const { title, body, size = '', okText = '确 定', cancelText = '取 消',
          onOk, onCancel, hideFooter = false } = opts;

  const mask = document.createElement('div');
  mask.className = 'modal-mask';
  const box = document.createElement('div');
  box.className = 'modal ' + size;
  box.innerHTML = `
    <div class="modal-head">
      <span>${escapeHtml(title)}</span>
      <span class="close" data-close>×</span>
    </div>
    <div class="modal-body">${body}</div>
    ${hideFooter ? '' : `
    <div class="modal-foot">
      <button class="btn" data-close>${cancelText}</button>
      <button class="btn btn-primary" data-ok>${okText}</button>
    </div>`}
  `;
  mask.appendChild(box);
  document.body.appendChild(mask);

  const close = (result) => {
    mask.remove();
    modalStack = modalStack.filter(m => m !== close);
  };

  mask.querySelectorAll('[data-close]').forEach(el => {
    el.addEventListener('click', () => {
      if (onCancel) onCancel(box);
      close();
    });
  });
  mask.addEventListener('click', e => {
    if (e.target === mask) {
      if (onCancel) onCancel(box);
      close();
    }
  });
  const okBtn = mask.querySelector('[data-ok]');
  if (okBtn) {
    okBtn.addEventListener('click', () => {
      const ret = onOk ? onOk(box, close) : undefined;
      if (ret !== false) close();
    });
  }

  modalStack.push(close);
  return { box, close, mask };
}

/* 确认框 */
function confirmBox(msg, onOk, opts = {}) {
  return openModal({
    title: opts.title || '提示',
    size: 'narrow',
    body: `<div style="padding:8px 4px;font-size:14px;line-height:1.7;">${escapeHtml(msg)}</div>`,
    okText: opts.okText || '确 定',
    onOk: () => { if (onOk) onOk(); },
  });
}

/* ---------- 表单读取 ---------- */
function readForm(root) {
  // 先把复选框组的当前勾选状态同步回隐藏域，再统一读取
  root.querySelectorAll('[data-cbgroup]').forEach(g => {
    const field = g.dataset.cbgroup;
    const picked = [];
    g.querySelectorAll('[data-cb]').forEach(cb => { if (cb.checked) picked.push(cb.value); });
    const hidden = g.querySelector('[data-field="' + field + '"]');
    if (hidden) hidden.value = picked.join(',');
  });
  const out = {};
  root.querySelectorAll('[data-field]').forEach(el => {
    out[el.dataset.field] = el.type === 'checkbox' ? el.checked : el.value;
  });
  return out;
}

/* 生成表单项 */
/* 多选复选框组：field 会渲染出隐藏 input 承接 readForm 的取值（逗号串） */
function checkboxGroup(opts) {
  const { field, value = [], options = [], disabled = false } = opts;
  const vals = Array.isArray(value) ? value : String(value || '').split(',').filter(Boolean);
  const boxes = options.map(o => {
    const v = typeof o === 'string' ? o : o.value;
    const t = typeof o === 'string' ? o : o.label;
    const ck = vals.some(x => String(x) === String(v)) ? 'checked' : '';
    return `<label class="checkbox-item">
      <input type="checkbox" data-cb="${field}" value="${escapeHtml(v)}" ${ck}
        ${disabled ? 'disabled' : ''}>${escapeHtml(t)}</label>`;
  }).join('');
  return `<div class="checkbox-group" data-cbgroup="${field}">${boxes}
    <input type="hidden" data-field="${field}" value="${escapeHtml(vals.join(','))}"></div>`;
}

function formItem(opts) {
  const { label, field, type = 'input', value = '', options = [], required = false,
          hint = '', placeholder = '', full = false, disabled = false, rows = 3, min, max } = opts;

  let control = '';
  if (type === 'checkbox') {
    control = checkboxGroup({ field, value, options, disabled });
  } else if (type === 'select') {
    const opts2 = options.map(o => {
      const v = typeof o === 'string' ? o : o.value;
      const t = typeof o === 'string' ? o : o.label;
      const sel = String(v) === String(value) ? 'selected' : '';
      return `<option value="${escapeHtml(v)}" ${sel}>${escapeHtml(t)}</option>`;
    }).join('');
    control = `<select class="select" data-field="${field}" ${disabled ? 'disabled' : ''}>${opts2}</select>`;
  } else if (type === 'textarea') {
    control = `<textarea class="textarea" data-field="${field}" rows="${rows}"
      placeholder="${escapeHtml(placeholder)}" ${disabled ? 'disabled' : ''}>${escapeHtml(value)}</textarea>`;
  } else if (type === 'number') {
    control = `<input class="input" type="number" data-field="${field}" value="${escapeHtml(value)}"
      ${min != null ? `min="${min}"` : ''} ${max != null ? `max="${max}"` : ''}
      placeholder="${escapeHtml(placeholder)}" ${disabled ? 'disabled' : ''}>`;
  } else if (type === 'password') {
    // 凭证类字段：不把已有值回填到输入框，避免密文展示
    control = `<input class="input" type="password" data-field="${field}" value="${escapeHtml(value)}"
      autocomplete="new-password" placeholder="${escapeHtml(placeholder)}" ${disabled ? 'disabled' : ''}>`;
  } else if (type === 'time') {
    control = `<input class="input" type="time" data-field="${field}" value="${escapeHtml(value)}"
      ${disabled ? 'disabled' : ''}>`;
  } else {
    control = `<input class="input" data-field="${field}" value="${escapeHtml(value)}"
      placeholder="${escapeHtml(placeholder)}" ${disabled ? 'disabled' : ''}>`;
  }

  return `<div class="form-item ${full ? 'full' : ''}">
    <label>${required ? '<span class="req">*</span>' : ''}${escapeHtml(label)}</label>
    ${control}
    ${hint ? `<div class="hint">${escapeHtml(hint)}</div>` : ''}
  </div>`;
}

/* ---------- 渲染辅助 ---------- */
function statusTag(text) {
  const map = {
    '启用': 'success', '正常': 'success', '在线': 'success', '已具备': 'success',
    '已生效': 'success', '已确认': 'primary', '处理中': 'warning', '已送达': 'success',
    '停用': 'info', '离线': 'info', '已归档': 'info', '不报': 'info',
    '草稿': 'info',
    '异常': 'danger', '异常暂停': 'danger', '已失败': 'danger', '紧急': 'danger',
    '重要': 'warning', '一般': 'info',
    '待确认': 'warning', '待处置': 'warning', '待复核': 'warning', '待派发': 'warning',
    '误报': 'info', '已闭环': 'success', '已退回': 'danger', '手动停用': 'info',
    '待建设': 'danger', '部分具备': 'warning',
    '失败': 'danger', '已发送': 'primary', '重发中': 'warning',
    '未测试': 'info', '通过': 'success',
  };
  return `<span class="tag tag-${map[text] || 'info'}">${escapeHtml(text)}</span>`;
}

function levelTag(level) {
  const map = { '紧急': 'danger', '重要': 'warning', '一般': 'info' };
  return `<span class="tag tag-${map[level] || 'info'}">${escapeHtml(level)}</span>`;
}

/* 分页渲染 */
function renderPagination(container, { page, pageSize, total, onChange }) {
  const pages = Math.max(1, Math.ceil(total / pageSize));
  let html = `<div class="pagination">
    <span>共 ${total} 条</span>
    <button class="page-btn" ${page <= 1 ? 'disabled' : ''} data-p="${page - 1}">‹</button>`;
  const start = Math.max(1, page - 2);
  const end = Math.min(pages, start + 4);
  for (let i = start; i <= end; i++) {
    html += `<button class="page-btn ${i === page ? 'active' : ''}" data-p="${i}">${i}</button>`;
  }
  html += `<button class="page-btn" ${page >= pages ? 'disabled' : ''} data-p="${page + 1}">›</button>
    <select class="select sm" style="width:auto" data-size>
      ${[10, 20, 50].map(s => `<option value="${s}" ${s === pageSize ? 'selected' : ''}>${s} 条/页</option>`).join('')}
    </select>
  </div>`;
  container.innerHTML = html;
  container.querySelectorAll('[data-p]').forEach(b => {
    b.addEventListener('click', () => {
      const p = Number(b.dataset.p);
      if (p >= 1 && p <= pages) onChange(p);
    });
  });
  container.querySelector('[data-size]').addEventListener('change', e => {
    onChange(1, Number(e.target.value));
  });
}

/* 简单列表筛选 */
function filterList(list, filters) {
  return list.filter(item => {
    for (const [k, v] of Object.entries(filters)) {
      if (!v) continue;
      const val = String(item[k] == null ? '' : item[k]);
      if (!val.toLowerCase().includes(String(v).toLowerCase())) return false;
    }
    return true;
  });
}

/* 描述型详情 */
function descItem(label, value, full = false) {
  return `<div class="desc-item ${full ? 'full' : ''}">
    <span class="k">${escapeHtml(label)}</span>
    <span class="v">${value == null || value === '' ? '—' : value}</span>
  </div>`;
}

/* 消息时间格式化 */
function timeAgo(str) {
  if (!str) return '—';
  const t = new Date(str.replace(/-/g, '/')).getTime();
  if (isNaN(t)) return str;
  const diff = Math.floor((Date.now() - t) / 1000);
  if (diff < 60) return '刚刚';
  if (diff < 3600) return Math.floor(diff / 60) + ' 分钟前';
  if (diff < 86400) return Math.floor(diff / 3600) + ' 小时前';
  return Math.floor(diff / 86400) + ' 天前';
}
