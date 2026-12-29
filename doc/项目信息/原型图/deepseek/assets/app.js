/* 火情预警平台原型 · 主框架（登录 / 菜单 / 路由） */



/* ---------- 登录 ---------- */
function renderLogin() {
  const app = document.getElementById('app');
  app.innerHTML = `
  <div class="login-wrap">
    <div class="login-box">
      <h1>智能视觉火情预警平台</h1>
      <p class="sub">Fire Alarm Early Warning Platform</p>
      <div class="field">
        <label>账号</label>
        <input class="input" id="loginUser" value="admin" placeholder="请输入账号">
      </div>
      <div class="field">
        <label>密码</label>
        <input class="input" id="loginPwd" type="password" value="123456" placeholder="请输入密码">
      </div>
      <div class="field">
        <label>登录角色</label>
        <select class="select" id="loginRole">
          <option value="值班员">值班员（确认告警、查看工单）</option>
          <option value="调度员">调度员（派单、转派）</option>
          <option value="复核人">复核人（复核闭环）</option>
          <option value="管理员">管理员（全部权限）</option>
        </select>
      </div>
      <button class="btn btn-primary" style="width:100%;height:38px;" id="loginBtn">登 录</button>
      <div class="login-hint">
        <b>原型说明：</b>数据保存在浏览器 localStorage，刷新不丢失。<br>
        切换角色会影响「我的工单」中能看到哪些工单。
      </div>
    </div>
  </div>`;
  document.getElementById('loginBtn').addEventListener('click', doLogin);
  document.getElementById('loginPwd').addEventListener('keydown', e => {
    if (e.key === 'Enter') doLogin();
  });
}

function doLogin() {
  const user = document.getElementById('loginUser').value.trim() || 'admin';
  const role = document.getElementById('loginRole').value;
  DB.data.currentUser = { name: user, role };
  DB.save();
  renderApp();
}

function doLogout() {
  DB.data.currentUser = null;
  DB.save();
  renderLogin();
}

/* ---------- 主框架 ---------- */
function renderApp() {
  const me = DB.data.currentUser;
  if (!me) return renderLogin();

  const app = document.getElementById('app');
  app.innerHTML = `
  <div class="app">
    <aside class="sidebar">
      <div class="brand"><span class="dot"></span> 火情预警平台</div>
      <nav class="menu" id="menu"></nav>
    </aside>
    <div class="main">
      <header class="header">
        <span class="crumb" id="crumb"></span>
        <span class="spacer"></span>
        <span class="todo-badge" id="todoBadge">
          待办 <span class="num" id="todoNum">0</span>
        </span>
        <span class="user" id="userBox">
          <span class="avatar">${escapeHtml(me.name.slice(0, 1).toUpperCase())}</span>
          <span>${escapeHtml(me.name)}（${escapeHtml(me.role)}）</span>
        </span>
        <button class="btn btn-sm" id="logoutBtn">退出</button>
        <button class="btn btn-sm" id="resetBtn" title="清空本地数据并恢复演示数据">重置数据</button>
      </header>
      <main class="content" id="content"></main>
    </div>
  </div>`;

  renderMenu();
  document.getElementById('logoutBtn').addEventListener('click', doLogout);
  document.getElementById('resetBtn').addEventListener('click', () => {
    confirmBox('确定要重置为初始演示数据吗？所有修改将丢失。', () => {
      DB.reset();
      toast('数据已重置');
      renderApp();
    });
  });
  document.getElementById('userBox').addEventListener('click', () => {
    toast(`当前角色：${me.role}`, 'info');
  });
  document.getElementById('todoBadge').addEventListener('click', () => {
    navigate('myWo');
  });

  updateBadges();
  navigate(currentRoute);
}

function renderMenu() {
  const nav = document.getElementById('menu');
  nav.innerHTML = MENU.map((g, gi) => `
    <div class="menu-group ${gi === 0 ? 'open' : ''}" data-g="${gi}">
      <div class="grp"><span>${escapeHtml(g.group)}</span><span class="arrow">▶</span></div>
      <div class="items">
        ${g.items.map(it => `<div class="menu-item" data-route="${it.id}">${escapeHtml(it.name)}</div>`).join('')}
      </div>
    </div>`).join('');

  nav.querySelectorAll('.grp').forEach(el => {
    el.addEventListener('click', () => el.parentElement.classList.toggle('open'));
  });
  nav.querySelectorAll('.menu-item').forEach(el => {
    el.addEventListener('click', () => navigate(el.dataset.route));
  });
}

function updateBadges() {
  const me = DB.data.currentUser;
  const pending = DB.all('alarms').filter(a => a.status === '待确认').length;
  const mine = DB.all('workOrders').filter(w =>
    ['待处置', '处理中', '待复核'].includes(w.status) &&
    (!w.assignee || w.assignee === me.name || me.role === '管理员')).length;
  const num = pending + mine;
  const el = document.getElementById('todoNum');
  if (el) {
    el.textContent = num;
    if (el.parentElement && el.parentElement.style) {
      el.parentElement.style.display = num ? 'flex' : 'none';
    }
  }
}

function navigate(route, params) {
  currentRoute = route;
  document.querySelectorAll('.menu-item').forEach(el => {
    el.classList.toggle('active', el.dataset.route === route);
  });
  // 展开当前菜单所属分组
  document.querySelectorAll('.menu-group').forEach(g => {
    if (g.querySelector(`.menu-item[data-route="${route}"]`)) g.classList.add('open');
  });

  const page = ROUTES[route];
  const content = document.getElementById('content');
  const crumb = document.getElementById('crumb');
  if (!page) {
    content.innerHTML = `<div class="empty"><div class="icon">◻</div>页面「${escapeHtml(route)}」尚未实现</div>`;
    return;
  }
  const prefix = (typeof CRUMB_PREFIX !== 'undefined' && CRUMB_PREFIX[route]) || '导航';
  crumb.innerHTML = `${prefix} / <b>${escapeHtml(page.title)}</b>`;
  content.innerHTML = '';
  page.render(content, params);
  updateBadges();
}

/* ---------- 启动 ---------- */
window.addEventListener('DOMContentLoaded', () => {
  DB.load();
  if (DB.data.currentUser) {
    renderApp();
  } else {
    renderLogin();
  }
});
