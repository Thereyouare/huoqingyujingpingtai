/* 通知与触达原型页面的数据结构一致性测试（临时脚本）
 * 目标：确认 notifyChannel / notifyRecord 两个新页读取的种子字段、缺参判定、导出禁用逻辑与后端口径一致
 */
const fs = require('fs');
const vm = require('vm');
const DIR = __dirname + '/assets';

let pass = 0, fail = 0;
function ok(name, cond, extra) {
  if (cond) { pass++; console.log('  ✓ ' + name); }
  else { fail++; console.log('  ✕ ' + name + (extra ? '  →  ' + extra : '')); }
}

/* 最小 DOM 桩：innerHTML 只保存字符串，便于对渲染结果做文本断言 */
function makeEl(tag) {
  const el = {
    tagName: tag, children: [], style: {}, dataset: {}, className: '', value: '', type: '',
    _html: '',
    get innerHTML() { return this._html; },
    set innerHTML(v) { this._html = String(v); },
    textContent: '',
    appendChild(c) { this.children.push(c); return c; },
    remove() {},
    addEventListener() {},
    querySelector() { return makeEl('div'); },
    querySelectorAll() { return []; },
  };
  return el;
}
const documentStub = {
  body: makeEl('body'),
  createElement: makeEl,
  getElementById: () => makeEl('div'),
  querySelector: () => makeEl('div'),
  querySelectorAll: () => [],
};
const store = {};
const localStorageStub = {
  getItem: k => (k in store ? store[k] : null),
  setItem: (k, v) => { store[k] = String(v); },
  removeItem: k => { delete store[k]; },
};
const ctx = {
  console, document: documentStub, localStorage: localStorageStub,
  setTimeout: () => 0, clearTimeout: () => {}, alert: () => {},
  Date, Math, JSON, Number, String, Array, Object, parseInt, parseFloat, isNaN,
  encodeURIComponent, decodeURIComponent, RegExp, Error,
};
ctx.window = ctx;
vm.createContext(ctx);

['registry.js', 'db.js', 'ui.js', 'page-alarm2.js'].forEach(function (f) {
  vm.runInContext(fs.readFileSync(DIR + '/' + f, 'utf8'), ctx, { filename: f });
});

// 顶层 const 只进全局词法环境、不挂到 globalThis，必须在上下文内取值
vm.runInContext('globalThis.__X = { DB: DB, ROUTES: ROUTES, notifyMissing: notifyMissing };', ctx);
const DB = ctx.__X.DB, ROUTES = ctx.__X.ROUTES, notifyMissing = ctx.__X.notifyMissing;
DB.reset();  // 用种子数据（与自检脚本一致）

console.log('\n=== 种子数据 ===');
ok('notifyChannels 5 条（5 种类型各一行）', DB.all('notifyChannels').length === 5, DB.all('notifyChannels').length);
ok('渠道类型互不重复', new Set(DB.all('notifyChannels').map(c => c.type)).size === 5);
ok('notices 6 条', DB.all('notices').length === 6, DB.all('notices').length);
ok('旧键 noticeRules 已不存在', !DB.all('noticeRules') || DB.all('noticeRules').length === 0);
const types = DB.all('notices').map(n => n.eventType);
ok('通知记录事件类型覆盖 火情告警/工单/节点过载',
  types.includes('火情告警') && types.includes('工单') && types.includes('节点过载'), types.join(','));
const statuses = DB.all('notices').map(n => n.status);
ok('通知状态覆盖 已送达/已发送/失败/重发中',
  ['已送达', '已发送', '失败', '重发中'].every(s => statuses.includes(s)), statuses.join(','));

console.log('\n=== 缺参判定（与后端 requiredConfigKeys 对齐） ===');
const byType = {};
DB.all('notifyChannels').forEach(c => { byType[c.type] = c; });
ok('in_site 无需参数 → 齐全', notifyMissing(byType.in_site) === '', notifyMissing(byType.in_site));
ok('sms 有 3 参数 + 凭证 → 齐全', notifyMissing(byType.sms) === '', notifyMissing(byType.sms));
ok('voice 参数齐但缺凭证 → 点名凭证',
  notifyMissing(byType.voice) === '缺少参数：凭证(appKey)', notifyMissing(byType.voice));
ok('intercom 缺 apiUrl/channelCode → 点名两项',
  notifyMissing(byType.intercom).indexOf('apiUrl') > -1
  && notifyMissing(byType.intercom).indexOf('channelCode') > -1, notifyMissing(byType.intercom));
ok('push 缺参数 + 缺凭证', notifyMissing(byType.push).indexOf('appId') > -1
  && notifyMissing(byType.push).indexOf('凭证') > -1, notifyMissing(byType.push));

console.log('\n=== 渠道页渲染 ===');
const el1 = makeEl('div');
ROUTES.notifyChannel.render(el1, {});
const h1 = el1.innerHTML;
ok('路由已注册', !!ROUTES.notifyChannel);
ok('渲染包含 5 个渠道名称', ['站内消息', '火情短信', '值班外呼', '林场对讲', 'APP推送'].every(n => h1.indexOf(n) > -1));
ok('渲染包含「降级顺序」列', h1.indexOf('降级顺序') > -1);
ok('渲染包含「参数齐全」列', h1.indexOf('参数齐全') > -1);
ok('缺参渠道出现「缺失」标记', h1.indexOf('缺失') > -1);
ok('停用渠道出现「停用」标记', h1.indexOf('停用') > -1);
ok('渲染含「一种渠道类型只能配一行」口径', h1.indexOf('一种渠道类型只能配一行') > -1);
ok('渲染含「成功即停」派发口径', h1.indexOf('成功即停') > -1);
ok('渲染不含旧「通知规则」字样', h1.indexOf('通知规则') < 0);

console.log('\n=== 记录页渲染 ===');
const el2 = makeEl('div');
ROUTES.notifyRecord.render(el2, {});
const h2 = el2.innerHTML;
ok('渲染包含「导出只覆盖火情告警」口径', h2.indexOf('只覆盖火情告警') > -1);
ok('默认未选事件类型 → 导出按钮未禁用', h2.indexOf('data-act="export" disabled') < 0);
ok('表格含 9 个关键列名',
  ['编号', '事件类型', '业务编号', '通知方式', '接收人', '失败原因', '次数', '发送时间', '送达时间']
    .every(x => h2.indexOf(x) > -1));
ok('记录行数 = 6', (h2.match(/data-view=/g) || []).length === 6, (h2.match(/data-view=/g) || []).length);
ok('失败记录(M0003)可重发、已送达记录不可重发',
  h2.indexOf('data-resend="M0003"') > -1
  && /data-resend="M0001" disabled/.test(h2)
  && /data-resend="M0006" disabled/.test(h2) === false, 'M0006 为重发中应可点');
ok('渲染不含旧「通知规则」字样', h2.indexOf('通知规则') < 0);

console.log('\n=== 菜单与入口 ===');
const html = fs.readFileSync(__dirname + '/index.html', 'utf8');
ok('index.html 加载 page-alarm2.js', html.indexOf('page-alarm2.js') > -1);
const menu = fs.readFileSync(DIR + '/menu.js', 'utf8');
ok('菜单项改为 notifyChannel / 通知渠道配置',
  menu.indexOf("id: 'notifyChannel'") > -1 && menu.indexOf('通知渠道配置') > -1);
ok('菜单不含旧 notifyRule', menu.indexOf('notifyRule') < 0);
const split = fs.readFileSync(DIR + '/page-split2.js', 'utf8');
ok('二级模块清单 route 已改 notifyChannel', split.indexOf("route: 'notifyChannel'") > -1
  && split.indexOf('notifyRule') < 0);

console.log('\n=== 结果 ===');
console.log(pass + ' 通过 / ' + fail + ' 失败');
process.exitCode = fail ? 1 : 0;
