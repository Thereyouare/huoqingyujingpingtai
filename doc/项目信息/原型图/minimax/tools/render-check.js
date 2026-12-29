// 原型图渲染校验：截图四个视图 + 收集控制台报错 + 交互冒烟
// 用法：node render-check.js
const path = require('path');
const fs = require('fs');
const { chromium } = require('D:/node/node_global/node_modules/@playwright/test/node_modules/playwright');

const BASE = __dirname;
const HTML = path.join(BASE, '..', '功能模块原型图.html');
const OUT = path.join(BASE, '..', 'preview');
if (!fs.existsSync(OUT)) fs.mkdirSync(OUT, { recursive: true });

(async () => {
  const browser = await chromium.launch({
    channel: 'chrome',
    args: ['--no-sandbox', '--disable-dev-shm-usage', '--font-render-hinting=none']
  });
  const ctx = await browser.newContext({
    viewport: { width: 1500, height: 1000 },
    deviceScaleFactor: 2
  });
  const page = await ctx.newPage();
  const errors = [];
  page.on('console', m => { if (m.type() === 'error') errors.push('console: ' + m.text()); });
  page.on('pageerror', e => errors.push('pageerror: ' + e.message));

  await page.goto('file:///' + path.resolve(HTML).replace(/\\/g, '/'), { waitUntil: 'load', timeout: 60000 });
  await page.waitForTimeout(1200);

  const views = [
    ['v-map', '01-功能地图'],
    ['v-flow', '02-端到端流程'],
    ['v-rules', '03-规则总览'],
    ['v-stat', '04-状态分布']
  ];
  for (const [id, name] of views) {
    await page.evaluate(v => {
      document.querySelectorAll('nav.tabs button').forEach(b => b.classList.toggle('on', b.dataset.v === v));
      document.querySelectorAll('section.view').forEach(s => s.classList.toggle('on', s.id === 'v-' + v));
      window.scrollTo(0, 0);
    }, id.replace('v-', ''));
    await page.waitForTimeout(350);
    const dst = path.join(OUT, name + '.png');
    await page.screenshot({ path: dst, fullPage: true, type: 'png' });
    console.log(`[OK] ${name}.png  ${(fs.statSync(dst).size / 1024).toFixed(0)} KB`);
  }

  // 交互冒烟：回到功能地图，点击一个待建设功能，校验详情面板
  await page.evaluate(() => {
    document.querySelectorAll('nav.tabs button').forEach(b => b.classList.toggle('on', b.dataset.v === 'map'));
    document.querySelectorAll('section.view').forEach(s => s.classList.toggle('on', s.id === 'v-map'));
  });
  const clicked = await page.evaluate(() => {
    const btns = [...document.querySelectorAll('.l2')];
    const hit = btns.find(b => b.textContent.includes('节点管理')) || btns[3];
    if (!hit) return null;
    hit.click();
    return hit.textContent.trim();
  });
  await page.waitForTimeout(400);
  const detailLen = await page.evaluate(() => document.getElementById('detail').innerText.length);
  console.log(`[交互] 点击「${clicked}」→ 详情面板 ${detailLen} 字符`);
  await page.screenshot({ path: path.join(OUT, '05-功能详情.png'), fullPage: false, type: 'png' });

  // 需求依据区块（清单新增四列的摘要）必须在详情面板中渲染
  const req = await page.evaluate(() => {
    const h = [...document.querySelectorAll('#detail .blk h4')].find(x => x.textContent.includes('需求依据'));
    if (!h) return null;
    const blk = h.closest('.blk');
    const kvs = [...blk.querySelectorAll('.kv')].map(k => k.querySelector('span').textContent);
    blk.scrollIntoView({ block: 'center' });
    return { rows: kvs.length, labels: kvs };
  });
  if (!req) {
    errors.push('detail: 未找到「需求依据」区块');
    console.log('[需求依据] [FAIL] 详情面板缺少「需求依据」区块');
  } else {
    console.log(`[需求依据] 区块已渲染，共 ${req.rows} 行（${req.labels.join(' / ')}）`);
    await page.waitForTimeout(300);
    await page.screenshot({ path: path.join(OUT, '06-需求依据.png'), fullPage: false, type: 'png' });
    console.log('[OK] 06-需求依据.png');
  }

  console.log(errors.length ? '[JS 报错] ' + errors.join(' | ') : '[JS] 无控制台报错');
  await browser.close();
})().catch((e) => { console.error('渲染失败:', e); process.exit(1); });
