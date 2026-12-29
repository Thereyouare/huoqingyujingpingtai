/* 原型行为测试：验证 m01509 五项修改的实际业务效果
 * 不依赖浏览器，用 VM 沙箱加载页面脚本后直接调用 DB 与路由
 */
const fs = require('fs');
const path = require('path');
const vm = require('vm');

const DIR = __dirname + '/assets';
let pass = 0, fail = 0;
function ok(name, cond, extra) {
  if (cond) { pass++; console.log('  ✓ ' + name); }
  else { fail++; console.log('  ✕ ' + name + (extra ? '  →  ' + extra : '')); }
}

/* ---------- 最小 DOM 桩 ---------- */
function makeEl(tag) {
  const el = {
    tagName: tag, children: [], style: {}, dataset: {}, className: '',
    _html: '', value: '', type: '', checked: false, disabled: false,
    get innerHTML() { return this._html; },
    set innerHTML(v) { this._html = String(v); },
    textContent: '',
    classList: { add() {}, remove() {}, contains() { return false; } },
    appendChild(c) { this.children.push(c); return c; },
    removeChild(c) { this.children = this.children.filter(x => x !== c); },
    remove() {},
    addEventListener() {},
    setAttribute() {}, getAttribute() { return null; },
    querySelector() { return makeEl('div'); },
    querySelectorAll() { return []; },
    focus() {}, click() {},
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
  console,
  document: documentStub,
  localStorage: localStorageStub,
  setTimeout: () => 0,
  clearTimeout: () => {},
  Date, Math, JSON, Number, String, Array, Object, parseInt, parseFloat, isNaN,
  encodeURIComponent, decodeURIComponent, RegExp, Error,
};
ctx.window = ctx;
ctx.globalThis = ctx;
ctx.addEventListener = () => {};
ctx.removeEventListener = () => {};
vm.createContext(ctx);

const FILES = ['registry.js', 'db.js', 'ui.js', 'menu.js', 'page-new.js', 'page-alarm.js',
               'page-extra.js', 'app.js'];
for (const f of FILES) {
  const code = fs.readFileSync(path.join(DIR, f), 'utf8');
  vm.runInContext(code, ctx, { filename: f });
}

/* app.js 会定义 navigate 等，但不影响 DB / ROUTES 的使用。const 声明在 VM 里不挂到 sandbox 上，
 * 统一通过一次 runInContext 取值 */
const B = vm.runInContext('({ DB, ROUTES, MENU, TITLES })', ctx);
const DB = B.DB;
const ROUTES = B.ROUTES;

console.log('\n=== 1. 画面窗口单帧 ===');
DB.load();
const a1 = DB.find('alarms', 'AL20261119001');
ok('告警不再携带多帧数组 frames', a1.frames === undefined, 'frames=' + a1.frames);
ok('告警携带命中帧编号 frameNo', !!a1.frameNo, a1.frameNo);
ok('告警携带单帧存储路径 framePath', /\.jpg$/.test(a1.framePath || ''), a1.framePath);
ok('告警携带识别框位置 bbox', !!a1.bbox);

console.log('\n=== 2. 分组负责人四字段 ===');
const g1 = DB.find('groups', 'G001');
ok('分组有负责人姓名 owner', !!g1.owner, g1.owner);
ok('分组有负责人账号 ownerAccount', !!g1.ownerAccount, g1.ownerAccount);
ok('分组有负责人用户ID ownerUserIds', Array.isArray(g1.ownerUserIds) && g1.ownerUserIds.length > 0);
ok('分组有负责人电话 ownerPhone', !!g1.ownerPhone, g1.ownerPhone);
ok('DB.deviceGroup 可按设备反查分组', DB.deviceGroup('D001') && DB.deviceGroup('D001').id === 'G001');
ok('DB.deviceOwner 返回负责人', DB.deviceOwner('D001').name === '张伟', DB.deviceOwner('D001').name);
ok('DB.deviceGroups 返回分组名', DB.deviceGroups('D004') === '白桦林场全域', DB.deviceGroups('D004'));

console.log('\n=== 3. 告警规则字段精简 ===');
const r1 = DB.find('alarmRules', 'R001');
ok('规则已删除 scopeArea 生效区域', r1.scopeArea === undefined);
ok('规则已删除 upgradeCount 升级命中次数', r1.upgradeCount === undefined);
ok('规则已删除 gradeDim 分级维度', r1.gradeDim === undefined);
ok('规则已删除 areaMap 区域等级映射', r1.areaMap === undefined);
ok('规则已删除 mergeLimit 合并展示上限', r1.mergeLimit === undefined);
ok('规则已删除 keepRaw 合并后保留原始记录', r1.keepRaw === undefined);
ok('规则已删除 status 启用状态', r1.status === undefined);
ok('规则已删除 scopeGroup 设备分组（改由抽帧策略组合）', r1.scopeGroup === undefined);
ok('规则保留 alarmType/level/confidence/hitCount/window/dedup',
   r1.alarmType && r1.level && r1.confidence != null && r1.hitCount != null && r1.window != null && r1.dedup != null);
ok('规则已删除 notifyRange 通知范围', r1.notifyRange === undefined);
ok('规则保留 notifyWays 触达方式且为数组', Array.isArray(r1.notifyWays));

console.log('\n=== 4. 菜单拆成两个二级模块 ===');
const alarmGroup = B.MENU.find(g => g.group === '火情告警');
ok('火情告警下有 4 个二级模块', alarmGroup.items.length === 4, JSON.stringify(alarmGroup.items.map(i => i.name)));
ok('存在「告警统计」菜单且已注册路由',
   alarmGroup.items.some(i => i.id === 'alarmStat') && !!ROUTES.alarmStat);
ok('存在「告警归档」菜单且已注册路由',
   alarmGroup.items.some(i => i.id === 'alarmArchive') && !!ROUTES.alarmArchive);

console.log('\n=== 5. 统计按分组维度 ===');
const statSrc = fs.readFileSync(path.join(DIR, 'page-extra.js'), 'utf8');
const statBlock = statSrc.slice(statSrc.indexOf('ROUTES.alarmStat'), statSrc.indexOf('ROUTES.alarmArchive'));
ok('告警统计按「设备分组」统计', statBlock.indexOf('按设备分组统计') >= 0);
ok('告警统计不再按区域统计', statBlock.indexOf('按区域统计') < 0);
ok('闭环率分母为已复核（不含待确认）', statBlock.indexOf('已复核') >= 0);

console.log('\n=== 6. 确认告警表单 ===');
const newSrc = fs.readFileSync(path.join(DIR, 'page-new.js'), 'utf8');
const confirmBlock = newSrc.slice(newSrc.indexOf('function openConfirm'), newSrc.indexOf('function openMisreport'));
ok('确认表单不含「确认结论」', confirmBlock.indexOf('确认结论') < 0);
ok('确认表单不含「上报对象」', confirmBlock.indexOf('上报对象') < 0);
ok('确认表单只保留「确认意见」', confirmBlock.indexOf('确认意见') >= 0);
ok('确认后按分组负责人派发（assignee = group.owner）',
   /assignee:\s*group\.owner/.test(confirmBlock));
ok('确认后工单状态为「待接单」', confirmBlock.indexOf("status: '待接单'") >= 0);
ok('生成工单带自动派发留痕', confirmBlock.indexOf('自动派发给') >= 0);

console.log('\n=== 7. 告警记录列表排除已归档 ===');
ok('列表只含待确认/已派发', /a\.status === '待确认' \|\| a\.status === '已派发'/.test(newSrc));

console.log('\n=== 8. 端到端：确认 → 建单 → 派发给负责人 ===');
/* 直接复刻 openConfirm 的落库逻辑，验证数据结果 */
const alarm = DB.find('alarms', 'AL20261119002');
const grp = DB.deviceGroup(alarm.deviceId);
ok('目标告警所属分组可解析', !!grp, alarm.deviceId);
ok('分组已配置负责人', (grp.ownerUserIds || []).length > 0);

const woBefore = DB.all('workOrders').length;
const newWo = {
  id: DB.nextWoId(), type: '火情处置', level: alarm.level, source: '告警', sourceId: alarm.id,
  assignee: grp.owner, assigneeAccount: grp.ownerAccount,
  dispatcher: '系统自动派发', status: '待接单',
};
DB.add('workOrders', newWo);
DB.update('alarms', alarm.id, { status: '已派发', workOrderId: newWo.id });

const woAfter = DB.all('workOrders').length;
const updated = DB.find('alarms', 'AL20261119002');
ok('生成了一条工单', woAfter === woBefore + 1, woBefore + ' → ' + woAfter);
ok('工单负责人 = 分组负责人', newWo.assignee === grp.owner, newWo.assignee);
ok('工单状态为待接单', newWo.status === '待接单');
ok('告警状态变为已派发', updated.status === '已派发', updated.status);
ok('告警回填了工单号', updated.workOrderId === newWo.id);

console.log('\n=== 9. 持久化 ===');
const saved = JSON.parse(localStorageStub.getItem('fire_proto_db_v3'));
ok('数据写入新版本 key fire_proto_db_v3', !!saved);
ok('持久化后工单数增加', saved.workOrders.length === woAfter);

console.log('\n=== 10. 端到端：误报归档 ===');
DB.update('alarms', 'AL20261119001', { status: '误报', misReportReason: '光影' });
const mis = DB.find('alarms', 'AL20261119001');
ok('误报状态已写入', mis.status === '误报');
ok('误报原因已写入', mis.misReportReason === '光影');

/* 归档页只应收录终态 */
const archived = DB.all('alarms').filter(x => x.status === '已闭环' || x.status === '误报');
const listed = DB.all('alarms').filter(x => x.status === '待确认' || x.status === '已派发');
ok('归档集合与记录列表集合互斥', archived.every(x => listed.indexOf(x) < 0));

console.log('\n=== 11. 告警规则：先选算法，告警类型跟算法联动 ===');
ok('算法结果数据已集中到 DB.aiResults', DB.all('aiResults').length === 6, DB.all('aiResults').length + ' 条');
ok('DB.enabledAlgos 只返回启用算法', DB.enabledAlgos().every(a => a.status === '启用')
   && DB.enabledAlgos().length === 3, DB.enabledAlgos().map(a => a.name).join(','));
const v2Results = DB.resultsOfAlgo('烟火识别-v2');
ok('resultsOfAlgo 按算法过滤', v2Results.length === 3, v2Results.map(r => r.code).join(','));
ok('resultsOfAlgo 默认排除停用结果',
   DB.resultsOfAlgo('车辆识别人工复核').length === 0
   && DB.resultsOfAlgo('车辆识别人工复核', true).length === 1);
ok('DB.resultName 把编码翻译成中文', DB.resultName('烟火识别-v2', 'fire') === '有火',
   DB.resultName('烟火识别-v2', 'fire'));
ok('DB.resultName 遇到未知编码原样返回', DB.resultName('烟火识别-v2', 'zzz') === 'zzz');
const rule1 = DB.find('alarmRules', 'R001');
const rule2 = DB.find('alarmRules', 'R002');
ok('R001 携带识别算法', rule1.algo === '烟火识别-v2', rule1.algo);
ok('R001 告警类型是算法结果编码 fire', rule1.alarmType === 'fire', rule1.alarmType);
ok('R001 告警类型属于该算法的结果集',
   DB.resultsOfAlgo(rule1.algo, true).some(x => x.code === rule1.alarmType));
ok('R002 用另一算法与结果（烟雾识别-v1/smoke_high）',
   rule2.algo === '烟雾识别-v1' && rule2.alarmType === 'smoke_high');
const alarmRuleSrc = fs.readFileSync(path.join(DIR, 'page-alarm.js'), 'utf8');
const ruleForm = alarmRuleSrc.slice(alarmRuleSrc.indexOf('function openForm'));
ok('表单里「识别算法」排在「告警类型」之前',
   ruleForm.indexOf("field: 'algo'") >= 0
   && ruleForm.indexOf("field: 'algo'") < ruleForm.indexOf("field: 'alarmType'"));
ok('切换算法会联动刷新告警类型选项',
   /algoSel\.addEventListener\('change'/.test(ruleForm)
   && ruleForm.indexOf('typeSel.innerHTML') >= 0);
ok('提交时校验告警类型必须属于所选算法',
   ruleForm.indexOf('告警类型不属于所选算法') >= 0);
ok('表格列含识别算法与告警类型',
   alarmRuleSrc.indexOf('<th class="center">识别算法</th>') >= 0
   && alarmRuleSrc.indexOf('<th class="center">告警类型</th>') >= 0);
ok('算法结果页不再重复定义 RESULTS', newSrc.indexOf('const RESULTS = [') < 0);

console.log('\n=== 12. 告警规则不再绑定设备分组 ===');
ok('两条规则都不带 scopeGroup',
   DB.all('alarmRules').every(r => r.scopeGroup === undefined));
ok('规则表单已无「设备分组」表单项',
   ruleForm.indexOf("label: '设备分组'") < 0);
ok('规则表单不再读取 groups 作为选项',
   ruleForm.indexOf("all('groups')") < 0);
ok('提交时不再校验设备分组',
   ruleForm.indexOf('请至少选择一个设备分组') < 0);
ok('列表已无「设备分组」列',
   alarmRuleSrc.indexOf('>设备分组<') < 0);
ok('列表空行 colspan 同步为 9',
   alarmRuleSrc.indexOf('colspan="9">暂无规则') >= 0);

console.log('\n=== 13. 识别结果与告警规则一对一（唯一占用） ===');
/* 现有种子：R001 占用 烟火识别-v2/fire，R002 占用 烟雾识别-v1/smoke_high */
ok('DB.ruleOfResult 能定位占用者',
   (DB.ruleOfResult('烟火识别-v2', 'fire') || {}).id === 'R001',
   JSON.stringify(DB.ruleOfResult('烟火识别-v2', 'fire')));
ok('DB.isResultTaken 对已占用结果返回 true', DB.isResultTaken('烟火识别-v2', 'fire'));
ok('DB.isResultTaken 对空闲结果返回 false', !DB.isResultTaken('烟火识别-v2', 'smoke'));
ok('DB.takenByRuleName 返回占用规则名',
   DB.takenByRuleName('烟火识别-v2', 'fire') === '青松林场火情规则');
ok('编辑时代入自身 id 不算占用',
   !DB.isResultTaken('烟火识别-v2', 'fire', 'R001'));
ok('烟火识别-v1 的 fire 未被占用（编码同名但算法不同）',
   DB.isResultTaken('烟火识别-v1', 'fire') === false);

/* 可用结果列表：烟火识别-v2 的 fire 已被 R001 占用，应从可选中排除 */
const availV2 = DB.availableResults('烟火识别-v2').map(r => r.code);
ok('availableResults 排除已被占用的结果',
   availV2.indexOf('fire') < 0, availV2.join(','));
ok('availableResults 保留空闲结果', availV2.indexOf('smoke') >= 0, availV2.join(','));

/* 全部结果被占满时 hasAvailableResults 为 false —— 用一个只有一条结果的算法验证 */
DB.add('algos', { name: 'TestAlgo', version: 'v1', scene: '测试', timeout: 10, status: '启用' });
DB.add('aiResults', { id: 'ART01', algo: 'TestAlgo', code: 'only', name: '唯一结果',
  type: '其他', desc: '测试用', rules: 0, status: '启用' });
ok('未占用时有可选结果', DB.hasAvailableResults('TestAlgo'));
DB.add('alarmRules', { id: 'RT01', name: '测试规则', algo: 'TestAlgo', alarmType: 'only',
  confidence: 0.5, hitCount: 1, window: 5, level: '一般', notifyWays: ['站内消息'], dedup: 5 });
ok('被占用后无可选结果', !DB.hasAvailableResults('TestAlgo'));
ok('被占用后 availableResults 为空', DB.availableResults('TestAlgo').length === 0);
ok('占用者能被正确定位', (DB.ruleOfResult('TestAlgo', 'only') || {}).id === 'RT01');

/* 源码断言：表单与提交都做了唯一性处理 */
ok('表单可选结果走 availableResults（过滤已占用）',
   ruleForm.indexOf('DB.availableResults(algo') >= 0);
ok('切换算法时同样过滤已占用结果',
   ruleForm.indexOf('DB.availableResults(algoSel.value') >= 0);
ok('提交时做唯一占用兜底校验',
   ruleForm.indexOf('DB.ruleOfResult(f.algo, f.alarmType') >= 0);
ok('占用冲突有明确提示文案',
   ruleForm.indexOf('一个识别结果只能配一条规则') >= 0);
ok('页面顶部有唯一约束说明', alarmRuleSrc.indexOf('唯一约束') >= 0);

console.log('\n----------------------------------------');
console.log('行为测试：' + pass + ' 通过，' + fail + ' 失败');
if (fail > 0) process.exit(1);
