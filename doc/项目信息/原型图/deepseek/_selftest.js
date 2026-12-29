// 原型自检：用一个轻量的模拟 DOM 让页面真正渲染一次，检查运行时报错
const fs = require('fs');
const vm = require('vm');

const files = [
  'assets/registry.js', 'assets/db.js', 'assets/ui.js', 'assets/menu.js',
  'assets/page-device.js', 'assets/page-strategy.js', 'assets/page-alarm.js',
  'assets/page-workorder.js', 
  'assets/page-live.js',
  'assets/page-alarm2.js', 'assets/page-split1.js', 'assets/page-split2.js', 'assets/page-split3.js', 'assets/page-device2.js', 'assets/page-message.js', 'assets/page-new.js', 'assets/page-order-new.js', 'assets/page-extra.js',
  'assets/app.js',
];

/* ---------- 极简 DOM ---------- */
class El {
  constructor(tag) {
    this.tag = tag || 'div';
    this.children = [];
    this.parent = null;
    this.dataset = {};
    this.style = {};
    this._html = '';
    this.value = '';
    this.textContent = '';
    this.className = '';
    this.classList = {
      add: () => {}, remove: () => {}, toggle: () => {}, contains: () => false,
    };
  }
  set innerHTML(v) { this._html = String(v); }
  get innerHTML() { return this._html; }
  appendChild(c) { c.parent = this; this.children.push(c); return c; }
  remove() { if (this.parent) this.parent.children = this.parent.children.filter(x => x !== this); }
  addEventListener() {}
  removeEventListener() {}
  querySelector() { return new El(); }
  querySelectorAll() { return []; }
  getBoundingClientRect() { return { top: 0, left: 0, width: 100, height: 100 }; }
  focus() {}
  reset() {}
}

const byId = {};
function reg(id) { const e = new El(); e.id = id; byId[id] = e; return e; }

const body = new El('body');
['app', 'menu', 'content', 'crumb', 'todoNum', 'todoBadge', 'userBox',
 'loginUser', 'loginPwd', 'loginRole', 'loginBtn', 'groupList', 'groupTitle',
 'groupDetail', 'devTable', 'devPager', 'devCount', 'strTable', 'strCount',
 'scopeFilter', 'taskTable', 'stFilter', 'detailBox', 'alarmTable', 'alarmPager',
 'alarmCount', 'ruleTable', 'woTable', 'allWoTable', 'woStats', 'nodeBody',
 'mqBody', 'aiBody', 'ntBody', 'rlBody', 'usBody', 'dtBody', 'lgBody', 'lg2Body',
 'dpBody', 'plBody', 'daBody', 'rbBody', 'flBody', 'liveList'].forEach(reg);

const store = {};
const document = {
  querySelector: () => null,
  querySelectorAll: () => [],
  createElement: t => new El(t),
  getElementById: id => byId[id] || null,
  body,
  addEventListener() {},
  head: new El('head'),
};

const ctx = {
  console,
  localStorage: {
    getItem: k => (k in store ? store[k] : null),
    setItem: (k, v) => { store[k] = String(v); },
    removeItem: k => { delete store[k]; },
  },
  document,
  window: { addEventListener() {} },
  setTimeout: () => 0, clearTimeout: () => {},
  Date, Math, JSON, Number, String, Object, Array, Set, Map, isNaN, parseInt, parseFloat,
  RegExp, Error, TypeError,
};
vm.createContext(ctx);

let loaded = 0;
for (const f of files) {
  try {
    vm.runInContext(fs.readFileSync(f, 'utf8'), ctx, { filename: f });
    loaded++;
  } catch (e) {
    console.log('加载失败', f, ':', e.message);
    process.exit(1);
  }
}
console.log('脚本加载: ' + loaded + '/' + files.length + ' 成功');

const result = vm.runInContext(`
(function () {
  DB.load();
  DB.data.currentUser = { name: 'admin', role: '管理员' };
  DB.save();

  const out = { routes: [], renderErrors: [], crumbErrors: [] };
  out.routes = Object.keys(ROUTES).sort();

  // 逐个渲染，捕获运行时异常
  out.routes.forEach(function (r) {
    const stub = function () {
      return {
        addEventListener: function () {}, style: {}, value: '', innerHTML: '', textContent: '',
        querySelector: stub, querySelectorAll: function () { return []; },
      };
    };
    const fake = {
      innerHTML: '', style: {}, dataset: {}, textContent: '',
      querySelector: stub, querySelectorAll: function () { return []; },
      addEventListener: function () {},
    };
    try {
      ROUTES[r].render(fake, {});
    } catch (e) {
      out.renderErrors.push(r + ': ' + e.message);
    }
    try {
      navigate(r);
    } catch (e) {
      out.crumbErrors.push(r + ': ' + e.message);
    }
  });

  const menuRoutes = MENU.reduce(function (a, g) { return a.concat(g.items.map(function (i) { return i.id; })); }, []);
  out.menuNotRouted = menuRoutes.filter(function (x) { return out.routes.indexOf(x) < 0; });
  out.dataCounts = {};
  ['devices','groups','strategies','alarms','workOrders','alarmRules','nodes',
   'topics','queues','pipes','algos','aiLogs','notices','notifyChannels','opsLogs',
   'users','roles','dicts','frames','failures'].forEach(function (k) {
     out.dataCounts[k] = DB.all(k).length;
   });
  return out;
})()
`, ctx);

console.log('\n=== 路由 ===');
console.log('已注册: ' + result.routes.length + ' 个');
console.log('菜单有但无路由: ' + (result.menuNotRouted.length ? result.menuNotRouted.join(', ') : '无 ✓'));

console.log('\n=== 页面渲染（直接 render） ===');
console.log(result.renderErrors.length
  ? '出错:\n  ' + result.renderErrors.join('\n  ')
  : '全部 ' + result.routes.length + ' 个页面渲染无异常 ✓');

console.log('\n=== 路由跳转（navigate） ===');
console.log(result.crumbErrors.length
  ? '出错:\n  ' + result.crumbErrors.join('\n  ')
  : '全部路由跳转无异常 ✓');

console.log('\n=== 数据 ===');
Object.entries(result.dataCounts).forEach(([k, v]) => console.log('  ' + k + ': ' + v));

const ok = result.menuNotRouted.length === 0 && result.renderErrors.length === 0 && result.crumbErrors.length === 0;
console.log('\n自检结果: ' + (ok ? '通过 ✓' : '存在问题 ✗'));
process.exitCode = ok ? 0 : 1;
