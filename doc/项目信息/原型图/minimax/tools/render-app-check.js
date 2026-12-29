// 系统原型渲染校验：按菜单逐个点开代表性界面截图 + 收集报错 + 交互冒烟
// 用法：node render-app-check.js
const path = require('path');
const fs = require('fs');
const { chromium } = require('D:/node/node_global/node_modules/@playwright/test/node_modules/playwright');

const BASE = __dirname;
const HTML = path.join(BASE, '..', '火情预警平台原型.html');
const OUT = path.join(BASE, '..', 'preview-app');
if (!fs.existsSync(OUT)) fs.mkdirSync(OUT, { recursive: true });

// [菜单名, 输出名]
const TARGETS = [
  ['态势总览', '01-工作台'],
  ['设备列表', '02-列表页'],
  ['抽帧策略配置', '03-策略列表'],
  ['告警记录', '04-告警列表'],
  ['算法结果', '05-结果列表'],
  ['抽帧策略总览', '06-矩阵总览'],
  ['告警归档与统计', '07-统计看板'],
  ['视频直播', '08-弹窗形态'],
  ['消费位点管理', '09-位点弹窗'],
  ['设备分组', '10-分组列表'],
  ['抽帧运行观测', '11-运行观测'],
  ['定时任务调度', '12-调度看板'],
  ['节点登记与启停', '13-节点列表'],
  ['消息明细查询', '14-消息明细'],
  ['规则集中查询', '15-规则表'],
  ['工单列表', '16-工单列表'],
  ['待审核工单', '17-审核工单'],
  ['系统参数配置', '18-参数弹窗']
];

const clickMenu = async (page, name) => page.evaluate(n => {
  const b = [...document.querySelectorAll('.mi')].find(x => x.querySelector('.t').textContent.trim() === n);
  if (b) { b.click(); return true; }
  return false;
}, name);

const clickTab = async (page, re) => page.evaluate(src => {
  const rx = new RegExp(src);
  const t = [...document.querySelectorAll('#ptabs button')].find(x => rx.test(x.textContent));
  if (t) { t.click(); return t.textContent.trim(); }
  return null;
}, re);

(async () => {
  const browser = await chromium.launch({
    channel: 'chrome',
    args: ['--no-sandbox', '--disable-dev-shm-usage', '--font-render-hinting=none']
  });
  const ctx = await browser.newContext({ viewport: { width: 1500, height: 950 }, deviceScaleFactor: 2 });
  const page = await ctx.newPage();
  const errors = [];
  page.on('console', m => { if (m.type() === 'error') errors.push('console: ' + m.text()); });
  page.on('pageerror', e => errors.push('pageerror: ' + e.message));

  await page.goto('file:///' + path.resolve(HTML).replace(/\\/g, '/'), { waitUntil: 'load', timeout: 60000 });
  await page.waitForTimeout(900);

  for (const [name, out] of TARGETS) {
    const ok = await clickMenu(page, name);
    if (!ok) { console.log(`[MISS] 菜单项未找到：${name}`); continue; }
    await page.waitForTimeout(300);
    const dst = path.join(OUT, out + '.png');
    await page.screenshot({ path: dst, type: 'png' });
    console.log(`[OK] ${out}.png  ${(fs.statSync(dst).size / 1024).toFixed(0)} KB`);
  }

  // 交互冒烟：列表行点击 → 抽屉
  await clickMenu(page, '设备列表');
  await page.waitForTimeout(300);
  await page.evaluate(() => { const r = document.querySelector('tbody tr[data-row]'); if (r) r.click(); });
  await page.waitForTimeout(400);
  const drawerOn = await page.evaluate(() => document.getElementById('drawer').classList.contains('on'));
  console.log('[交互] 列表行点击 → 抽屉打开：' + (drawerOn ? '成功' : '失败'));
  await page.screenshot({ path: path.join(OUT, '19-行点击抽屉.png'), type: 'png' });

  // 表单分组视图：切到「抽帧策略配置」的编辑表单页签
  await clickMenu(page, '抽帧策略配置');
  await page.waitForTimeout(300);
  const formTab = await clickTab(page, '编辑表单|配置表单');
  await page.waitForTimeout(300);
  const groupInfo = await page.evaluate(() => {
    const gs = [...document.querySelectorAll('#view .fgroup h4')].map(x => x.textContent.trim());
    return { n: gs.length, gs };
  });
  console.log('[表单分组] ' + groupInfo.n + ' 组：' + groupInfo.gs.join(' / '));
  await page.screenshot({ path: path.join(OUT, '20-编辑表单.png'), type: 'png' });
  console.log('[OK] 20-编辑表单.png' + (formTab ? '（页签：' + formTab + '）' : '（未找到表单页签）'));

  // 绑定提示条：切到「告警规则配置」的编辑表单（「生效范围」字段挂 R-07）
  await clickMenu(page, '告警规则配置');
  await page.waitForTimeout(300);
  await clickTab(page, '编辑表单|配置表单');
  await page.waitForTimeout(300);
  const tipInfo = await page.evaluate(() => {
    const tips = [...document.querySelectorAll('.bind-tip')];
    return {
      n: tips.length,
      text: tips.length ? tips[0].textContent.replace(/\s+/g, ' ').trim().slice(0, 70) : ''
    };
  });
  console.log('[绑定提示] 表单字段绑定提示条 ' + tipInfo.n + ' 处' +
    (tipInfo.text ? '（' + tipInfo.text + '…）' : ''));
  await page.screenshot({ path: path.join(OUT, '21-绑定提示.png'), type: 'png' });
  console.log('[OK] 21-绑定提示.png');

  // 需求依据区块：切到「设备列表」，滚到「需求依据」卡片截图
  await clickMenu(page, '设备列表');
  await page.waitForTimeout(320);
  const reqInfo = await page.evaluate(() => {
    const cards = [...document.querySelectorAll('#view .card')];
    const card = cards.find(c => {
      const h = c.querySelector('.card-h h3');
      return h && h.textContent.trim() === '需求依据';
    });
    if (card) card.scrollIntoView({ block: 'center' });
    const rows = card ? card.querySelectorAll('.req-row') : [];
    return {
      found: !!card, rows: rows.length,
      first: rows.length ? rows[0].textContent.replace(/\s+/g, ' ').trim().slice(0, 80) : ''
    };
  });
  await page.waitForTimeout(260);
  await page.screenshot({ path: path.join(OUT, '22-需求依据.png'), type: 'png' });
  console.log('[需求依据] 区块' + (reqInfo.found ? '已渲染' : '未渲染') +
    '，共 ' + reqInfo.rows + ' 行' + (reqInfo.first ? '（首行：' + reqInfo.first + '…）' : ''));
  console.log('[OK] 22-需求依据.png');

  // 关联关系 + 控件化：切到「设备列表」，展开全部关系卡片
  await clickMenu(page, '设备列表');
  await page.waitForTimeout(320);
  const bindInfo = await page.evaluate(() => {
    const cards = [...document.querySelectorAll('#view .card')];
    const card = cards.find(c => {
      const h = c.querySelector('.card-h h3');
      return h && h.textContent.trim() === '关联关系';
    });
    document.querySelectorAll('#view details.bw').forEach(d => { d.open = true; });
    const h = [...document.querySelectorAll('#view h4')].find(x => /界面体现/.test(x.textContent));
    if (h) h.scrollIntoView({ block: 'start' });
    const q = s => document.querySelectorAll('#view ' + s).length;
    return {
      hasHead: !!card,
      cards: q('details.bw'), items: q('.bwitem'),
      transfer: q('.transfer'), tree: q('.treemulti'), player: q('.player'),
      trace: q('.trace'), mini: q('table.mini'),
      caps: [...document.querySelectorAll('#view .bwcap b')].map(x => x.textContent.trim())
    };
  });
  await page.waitForTimeout(400);
  await page.screenshot({ path: path.join(OUT, '23-关系控件化.png'), type: 'png' });
  console.log('[关联关系] 关系卡 ' + bindInfo.cards + ' 张 / 控件 ' + bindInfo.items + ' 处' +
    '（穿梭框 ' + bindInfo.transfer + '，树多选 ' + bindInfo.tree + '，播放器 ' + bindInfo.player +
    '，追溯链路 ' + bindInfo.trace + '，迷你表 ' + bindInfo.mini + '）');
  console.log('[关系控件化] 控件类型：' + [...new Set(bindInfo.caps)].join(' / '));
  console.log('[OK] 23-关系控件化.png');

  // 全量扫描：遍历全部界面，统计 27 条实体关系「界面体现」的控件化覆盖率
  const sweep = await page.evaluate(() => {
    const types = {};
    const misses = [];
    const relNos = new Set();
    let rels = 0, widgeted = 0, items = 0, pages = 0, withFlow = 0, withReq = 0;
    APP.apps.forEach(a => {
      selectApp(a.no);
      const cards = [...document.querySelectorAll('#view details.bw')];
      if (cards.length) pages++;
      if (a.flow && a.flow !== '—') withFlow++;
      if (a.req && a.req.goal) withReq++;
      rels += cards.length;
      cards.forEach(d => {
        const n = d.querySelectorAll('.bwitem').length;
        items += n;
        if (n) widgeted++;
        else misses.push(d.querySelector('.bwno').textContent.trim());
        const no = d.querySelector('.bwno');
        if (no) relNos.add(no.textContent.trim());
        d.querySelectorAll('.bwcap b').forEach(b => {
          const k = b.textContent.trim();
          types[k] = (types[k] || 0) + 1;
        });
      });
    });
    return { rels, widgeted, items, types, misses, pages, uniqRels: relNos.size, withFlow, withReq };
  });
  console.log('[全量扫描] 关系 ' + sweep.rels + ' 条 → 控件化 ' + sweep.widgeted +
    ' 条（' + (sweep.rels ? Math.round(sweep.widgeted / sweep.rels * 100) : 0) + '%），控件 ' + sweep.items + ' 处');
  console.log('[全量扫描] 覆盖 ' + sweep.pages + ' 个功能页 / 清单 ' + sweep.uniqRels + ' 条关系');
  console.log('[全量扫描] 带状态流转的功能 ' + sweep.withFlow + ' 个 / 带需求依据的功能 ' + sweep.withReq + ' 个');
  console.log('[全量扫描] 控件类型分布：' + Object.keys(sweep.types).map(k => k + ' ' + sweep.types[k] + ' 处').join(' / '));
  if (sweep.misses.length) console.log('[全量扫描] 未控件化的关系：' + sweep.misses.join(', '));
  else console.log('[全量扫描] 全部关系均已控件化');

  // ================= Slice 2：状态流转可操作 =================
  const flowRes = await page.evaluate(() => {
    let target = null;
    for (const a of APP.apps) {
      const ti = a.tabs.findIndex(t => t.kind === 'detail');
      if (ti >= 0 && a.flow && a.flow !== '—') { target = { no: a.no, l2: a.l2, tab: ti, flow: a.flow }; break; }
    }
    if (!target) return { found: false };
    selectApp(target.no); S.tab = target.tab; renderTabs(); renderView();
    const snap = () => ({
      done: document.querySelectorAll('#view .tl li.done').length,
      cur: document.querySelectorAll('#view .tl li.cur').length,
      todo: document.querySelectorAll('#view .tl li.todo').length,
      label: (document.querySelector('#view .flowbar .cur b') || {}).textContent || ''
    });
    const before = snap();
    const btn = [...document.querySelectorAll('#view .flowbar button')].find(b => /推进/.test(b.textContent));
    if (btn) btn.click();
    const after = snap();
    return { found: true, l2: target.l2, flow: target.flow, before, after, clicked: !!btn };
  });
  if (flowRes.found) {
    console.log('[状态流转] ' + flowRes.l2 + '｜清单状态流转：' + flowRes.flow);
    console.log('[状态流转] 推进前 done/cur/todo = ' + flowRes.before.done + '/' + flowRes.before.cur + '/' +
      flowRes.before.todo + '，当前「' + flowRes.before.label + '」');
    console.log('[状态流转] 推进后 done/cur/todo = ' + flowRes.after.done + '/' + flowRes.after.cur + '/' +
      flowRes.after.todo + '，当前「' + flowRes.after.label + '」→ ' +
      (flowRes.after.done > flowRes.before.done && flowRes.after.label !== flowRes.before.label ? '流转生效' : '未生效'));
    await page.screenshot({ path: path.join(OUT, '24-状态流转推进.png'), type: 'png' });
    console.log('[OK] 24-状态流转推进.png');
  } else {
    console.log('[状态流转] 未找到带状态流转的详情界面（清单「状态流转」列为空）');
  }

  // ================= Slice 3：表单真实校验 =================
  const formRes = await page.evaluate(() => {
    const fill = el => {
      if (!el) return;
      if (el.tagName === 'SELECT') {
        const opt = [...el.options].find(o => o.value);
        el.value = opt ? opt.value : '';
      } else el.value = '演示值';
      el.dispatchEvent(new Event('input', { bubbles: true }));
      el.dispatchEvent(new Event('change', { bubbles: true }));
    };
    let target = null, reqs = [];
    for (const a of APP.apps) {
      const ti = a.tabs.findIndex(t => t.kind === 'form');
      if (ti < 0) continue;
      selectApp(a.no); S.tab = ti; renderTabs(); renderView();
      const rs = [...document.querySelectorAll('#view .field[data-req="1"]')];
      if (rs.length) { target = { l2: a.l2, tab: ti }; reqs = rs; break; }
    }
    if (!target) return { found: false };
    // 1) 全部填满 → 应通过
    reqs.forEach(f => fill(f.querySelector('input,select,textarea')));
    submitForm();
    const okBar = !!document.querySelector('#view .valbar.ok');
    // 2) 清空第一个必填 → 应失败
    const first = reqs[0].querySelector('input,select,textarea');
    first.value = ''; first.dispatchEvent(new Event('input', { bubbles: true }));
    submitForm();
    const errBar = !!document.querySelector('#view .valbar.err');
    const errFields = document.querySelectorAll('#view .field.err').length;
    const msg = ((document.querySelector('#view .valbar.err') || {}).textContent || '').replace(/\s+/g, ' ').trim();
    return { found: true, l2: target.l2, reqCount: reqs.length, okBar, errBar, errFields, msg: msg.slice(0, 110) };
  });
  if (formRes.found) {
    console.log('[表单校验] ' + formRes.l2 + '：必填 ' + formRes.reqCount + ' 项');
    console.log('[表单校验] 填满后提交 → ' + (formRes.okBar ? '通过（显示校验通过条）' : '未显示通过条'));
    console.log('[表单校验] 清空 1 项后提交 → ' + (formRes.errBar ? '拦截，高亮 ' + formRes.errFields + ' 个字段' : '未拦截'));
    if (formRes.msg) console.log('[表单校验] 提示：' + formRes.msg + '…');
    await page.screenshot({ path: path.join(OUT, '25-表单校验拦截.png'), type: 'png' });
    console.log('[OK] 25-表单校验拦截.png');
  } else {
    console.log('[表单校验] 未找到带必填项的表单界面');
  }

  // ================= 条件必填专项（清单「通道级必填」类写法） =================
  const condRes = await page.evaluate(() => {
    let hit = null;
    for (const a of APP.apps) {
      const ti = a.tabs.findIndex(t => t.kind === 'form');
      if (ti < 0) continue;
      selectApp(a.no); S.tab = ti; renderTabs(); renderView();
      const c = document.querySelector('#view .field[data-req-cond]');
      if (c) {
        const dep = c.getAttribute('data-req-cond').split('|');
        const depEl = [...document.querySelectorAll('#view .field')].find(x => {
          const lb = x.querySelector('label');
          return lb && lb.textContent.replace('*', '').trim() === dep[0];
        });
        const depCtl = depEl ? depEl.querySelector('input,select,textarea') : null;
        // 条件未命中时不应拦截
        const ctl = c.querySelector('input,select,textarea');
        if (ctl) ctl.value = '';
        if (depCtl) depCtl.value = (depCtl.tagName === 'SELECT')
          ? ([...depCtl.options].find(o => o.value !== dep[1]) || { value: '' }).value : '';
        submitForm();
        const notBlocked = !document.querySelector('#view .field.err[data-req-cond]');
        // 条件命中时应拦截
        if (depCtl) {
          if (depCtl.tagName === 'SELECT') {
            const o = [...depCtl.options].find(x => x.value === dep[1]);
            if (o) depCtl.value = o.value;
          } else depCtl.value = dep[1];
        }
        submitForm();
        const blocked = !!document.querySelector('#view .field.err[data-req-cond]');
        hit = { l2: a.l2, cond: c.getAttribute('data-req-cond'), name: c.querySelector('label').textContent.replace('*', '').trim(), notBlocked, blocked };
        break;
      }
    }
    return hit;
  });
  if (condRes) {
    console.log('[条件必填] ' + condRes.l2 + '：' + condRes.name + '（' + condRes.cond + '）');
    console.log('[条件必填] 条件未命中 → ' + (condRes.notBlocked ? '不拦截' : '误拦截') +
      '；条件命中 → ' + (condRes.blocked ? '拦截并高亮' : '未拦截'));
  } else {
    console.log('[条件必填] 当前清单未出现「XX必填」类条件必填字段');
  }

  // ================= Slice 4：列表真实交互 =================
  await clickMenu(page, '设备列表');
  await page.waitForTimeout(320);
  const listPick = await page.evaluate(() => {
    let best = null;
    for (const a of APP.apps) {
      a.tabs.forEach((t, i) => {
        if (t.kind === 'list' && (t.rows || []).length) {
          if (!best || t.rows.length > best.n) best = { no: a.no, l2: a.l2, tab: i, n: t.rows.length };
        }
      });
    }
    return best;
  });
  if (listPick) {
    await page.evaluate(p => { selectApp(p.no); S.tab = p.tab; renderTabs(); renderView(); }, listPick);
    await page.waitForTimeout(260);
    const total0 = await page.evaluate(() => document.querySelector('#lpager').textContent.replace(/\s+/g, ' ').trim());
    const rows0 = await page.evaluate(() => document.querySelectorAll('#ltbody tr[data-row]').length);
    console.log('[列表交互] ' + listPick.l2 + '：原始 ' + listPick.n + ' 条 / 首页显示 ' + rows0 + ' 行｜分页文案「' + total0 + '」');

    // 1) 关键字搜索 —— 不存在的关键字 → 空状态
    await page.evaluate(() => {
      const q = document.getElementById('lq');
      q.value = 'zzz-不存在-zzz';
      q.dispatchEvent(new Event('input', { bubbles: true }));
    });
    await page.waitForTimeout(220);
    const emptyState = await page.evaluate(() => ({
      has: !!document.querySelector('#ltbody .empty-state'),
      txt: ((document.querySelector('#ltbody .empty-state .t') || {}).textContent || '').trim(),
      pager: (document.querySelector('#lpager') || {}).textContent.replace(/\s+/g, ' ').trim()
    }));
    console.log('[列表交互] 搜索无命中 → ' + (emptyState.has ? '显示空状态「' + emptyState.txt + '」' : '未显示空状态') +
      '，分页「' + emptyState.pager + '」');
    await page.screenshot({ path: path.join(OUT, '26-列表搜索空状态.png'), type: 'png' });
    console.log('[OK] 26-列表搜索空状态.png');

    // 2) 重置 → 恢复
    await page.evaluate(() => listReset());
    await page.waitForTimeout(220);
    const afterReset = await page.evaluate(() => document.querySelectorAll('#ltbody tr[data-row]').length);
    console.log('[列表交互] 重置后恢复 ' + afterReset + ' 行（应为 ' + rows0 + '）');

    // 3) 关键字命中 —— 取筛选项实际取值做关键字
    const hitKw = await page.evaluate(() => {
      const sel = document.querySelector('#view .filter select[data-fcol]');
      const opt = sel ? [...sel.options].find(o => o.value) : null;
      return opt ? opt.value : '';
    });
    if (hitKw) {
      await page.evaluate(v => {
        const q = document.getElementById('lq');
        q.value = v; q.dispatchEvent(new Event('input', { bubbles: true }));
      }, hitKw);
      await page.waitForTimeout(220);
      const hitRows = await page.evaluate(() => document.querySelectorAll('#ltbody tr[data-row]').length);
      console.log('[列表交互] 关键字「' + hitKw + '」→ 命中 ' + hitRows + ' 行');
    }

    // 4) 筛选联动 —— 选一个非空筛选项
    const filtRes = await page.evaluate(() => {
      const sel = document.querySelector('#view .filter select[data-fcol]');
      if (!sel) return { none: true };
      const opt = [...sel.options].find(o => o.value);
      if (!opt) return { none: true };
      sel.value = opt.value; sel.dispatchEvent(new Event('change', { bubbles: true }));
      return { col: sel.dataset.fcol, val: opt.value };
    });
    await page.waitForTimeout(220);
    const filtRows = await page.evaluate(() => document.querySelectorAll('#ltbody tr[data-row]').length);
    console.log('[列表交互] 筛选 ' + filtRes.col + ' = ' + filtRes.val + ' → 命中 ' + filtRows + ' 行');

    // 5) 行选中 → 批量条
    await page.evaluate(() => { listReset(); });
    await page.waitForTimeout(200);
    await page.evaluate(() => {
      const cb = document.querySelector('#ltbody tr[data-row] .cell-chk input');
      if (cb) { cb.checked = true; cb.dispatchEvent(new Event('change', { bubbles: true })); }
    });
    await page.waitForTimeout(200);
    const selInfo = await page.evaluate(() => ({
      on: document.getElementById('batchbar').classList.contains('on'),
      n: (document.getElementById('batchn') || {}).textContent,
      selRows: document.querySelectorAll('#ltbody tr.sel-row').length
    }));
    console.log('[列表交互] 勾选 1 行 → 批量条' + (selInfo.on ? '出现' : '未出现') +
      '，已选 ' + selInfo.n + ' 项，高亮行 ' + selInfo.selRows);
    await page.screenshot({ path: path.join(OUT, '27-列表批量选择.png'), type: 'png' });
    console.log('[OK] 27-列表批量选择.png');

    // 6) 全选当前页
    await page.evaluate(() => { const c = document.getElementById('chkall'); c.checked = true; c.dispatchEvent(new Event('change', { bubbles: true })); });
    await page.waitForTimeout(200);
    const allInfo = await page.evaluate(() => ({
      n: (document.getElementById('batchn') || {}).textContent,
      rows: document.querySelectorAll('#ltbody tr[data-row]').length
    }));
    console.log('[列表交互] 全选当前页 → 已选 ' + allInfo.n + ' 项（当前页 ' + allInfo.rows + ' 行）');

    // 7) 分页切到第 2 页
    const pg2 = await page.evaluate(() => {
      const btns = [...document.querySelectorAll('#lpager .pg span')].filter(x => x.textContent.trim() === '2');
      if (!btns.length) return { has: false };
      btns[0].click();
      return { has: true };
    });
    await page.waitForTimeout(220);
    const pgInfo = await page.evaluate(() => ({
      on: (document.querySelector('#lpager .pg span.on') || {}).textContent || '',
      rows: document.querySelectorAll('#ltbody tr[data-row]').length,
      first: (document.querySelector('#ltbody tr[data-row]') || {}).textContent || ''
    }));
    console.log('[列表交互] 点击第 2 页 → 激活页「' + pgInfo.on.trim() + '」，显示 ' + pgInfo.rows + ' 行');

    // 7.5 分页键盘可达：聚焦页码后按 Enter 应切页
    const pgKeyRes = await page.evaluate(() => {
      const el = [...document.querySelectorAll('#lpager .pg span')].find(x => x.textContent.trim() === '1');
      if (!el) return { ok: false };
      el.focus();
      el.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true }));
      return { ok: true, on: (document.querySelector('#lpager .pg span.on') || {}).textContent || '' };
    });
    await page.waitForTimeout(200);
    console.log('[列表交互] 分页按钮按 Enter → 激活页「' + pgKeyRes.on.trim() + '」' +
      (pgKeyRes.on.trim() === '1' ? '（键盘可达）' : '（未生效）'));

    // 8) 批量删除 → 选中清空
    await page.evaluate(() => batchAct('批量删除'));
    await page.waitForTimeout(200);
    const afterDel = await page.evaluate(() => document.getElementById('batchbar').classList.contains('on'));
    console.log('[列表交互] 批量删除后批量条' + (afterDel ? '仍显示' : '收起'));
  }

  // ================= Slice 5：可访问性与响应式 =================
  const a11y = await page.evaluate(() => {
    let focusVisible = false, reduced = false;
    for (const ss of document.styleSheets) {
      let rules; try { rules = ss.cssRules; } catch (e) { continue; }
      for (const r of rules) {
        if (r.selectorText && r.selectorText.indexOf(':focus-visible') >= 0) focusVisible = true;
        if (r.conditionText && /prefers-reduced-motion/.test(r.conditionText)) reduced = true;
      }
    }
    return {
      focusVisible, reduced,
      drawerRole: (document.getElementById('drawer').getAttribute('role') || ''),
      drawerModal: (document.getElementById('drawer').getAttribute('aria-modal') || ''),
      drawerLabel: (document.getElementById('drawer').getAttribute('aria-labelledby') || ''),
      menuLabel: (document.getElementById('menu').getAttribute('aria-label') || ''),
      toggleLabel: (document.getElementById('sidetoggle').getAttribute('aria-label') || '')
    };
  });
  console.log('[可访问性] :focus-visible 规则 ' + (a11y.focusVisible ? '已定义' : '缺失') +
    ' / prefers-reduced-motion ' + (a11y.reduced ? '已适配' : '缺失'));
  console.log('[可访问性] 抽屉 role=' + a11y.drawerRole + ' aria-modal=' + a11y.drawerModal +
    ' aria-labelledby=' + a11y.drawerLabel + '｜菜单 aria-label=' + a11y.menuLabel +
    '｜侧栏按钮 aria-label=' + a11y.toggleLabel);

  // Esc 关闭抽屉
  await clickMenu(page, '设备列表');
  await page.waitForTimeout(280);
  await page.evaluate(() => { const r = document.querySelector('tbody tr[data-row]'); if (r) r.click(); });
  await page.waitForTimeout(320);
  const escRes = await page.evaluate(() => {
    const before = document.getElementById('drawer').classList.contains('on');
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
    const after = document.getElementById('drawer').classList.contains('on');
    return { before, after };
  });
  console.log('[可访问性] Esc 关闭抽屉：打开=' + escRes.before + ' → Esc 后=' + escRes.after +
    (escRes.before && !escRes.after ? '（成功）' : '（未生效）'));

  // 窄屏响应式
  const mob = await ctx.newPage();
  await mob.setViewportSize({ width: 390, height: 844 });
  await mob.goto('file:///' + path.resolve(HTML).replace(/\\/g, '/'), { waitUntil: 'load', timeout: 60000 });
  await mob.waitForTimeout(800);
  const mobRes = await mob.evaluate(() => {
    // 切到列表页，验证表格在窄屏的横向滚动
    const li = APP.apps.find(a => a.tabs.some(t => t.kind === 'list' && (t.rows || []).length));
    if (li) {
      const ti = li.tabs.findIndex(t => t.kind === 'list' && (t.rows || []).length);
      selectApp(li.no); S.tab = ti; renderTabs(); renderView();
    }
    const side = document.getElementById('sidebar');
    const wrap = document.querySelector('.tblwrap');
    return {
      sideOpen: side.classList.contains('open'),
      sideTransform: getComputedStyle(side).transform,
      toggleVisible: getComputedStyle(document.getElementById('sidetoggle')).display !== 'none',
      hScroll: wrap ? wrap.scrollWidth > wrap.clientWidth : false,
      kpiCols: getComputedStyle(document.querySelector('.kpis') || document.body).gridTemplateColumns.split(' ').length
    };
  });
  await mob.click('#sidetoggle');
  await mob.waitForTimeout(320);
  const mobOpen = await mob.evaluate(() => document.getElementById('sidebar').classList.contains('open'));
  await mob.keyboard.press('Escape');
  await mob.waitForTimeout(320);
  const mobClosed = await mob.evaluate(() => !document.getElementById('sidebar').classList.contains('open'));
  console.log('[响应式] 390px：侧栏默认收起=' + (!mobRes.sideOpen) + '，折叠按钮可见=' + mobRes.toggleVisible +
    '，表格横滚=' + mobRes.hScroll);
  console.log('[响应式] 点击折叠按钮 → 展开=' + mobOpen + '；Esc → 收起=' + mobClosed);
  await mob.screenshot({ path: path.join(OUT, '28-窄屏响应式.png'), type: 'png' });
  console.log('[OK] 28-窄屏响应式.png');

  // prefers-reduced-motion 实测
  await mob.emulateMedia({ reducedMotion: 'reduce' });
  await mob.waitForTimeout(200);
  const rmDur = await mob.evaluate(() => {
    const b = document.querySelector('.btn');
    return b ? getComputedStyle(b).transitionDuration : '';
  });
  console.log('[可访问性] reduced-motion 下按钮 transition-duration = ' + rmDur);
  await mob.close();

  // 统计：菜单项数 / 分组数
  const stat = await page.evaluate(() => ({
    menus: document.querySelectorAll('.mi').length,
    groups: document.querySelectorAll('.mgroup').length
  }));
  console.log('[统计] 菜单项 ' + stat.menus + ' 个 / 分组 ' + stat.groups + ' 个');

  console.log(errors.length ? '[JS 报错] ' + errors.join(' | ') : '[JS] 无控制台报错');
  await browser.close();
})().catch(e => { console.error('渲染失败:', e); process.exit(1); });
