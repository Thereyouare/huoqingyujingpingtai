// 架构图渲染脚本：将 html/ 下的架构图 HTML 渲染为 2 倍高清 PNG
// 用法：node .doc/render-arch.js
const path = require('path');
const fs = require('fs');
const { chromium } = require('D:/node/node_global/node_modules/@playwright/test/node_modules/playwright');

const BASE = __dirname;
const HTML_DIR = path.join(BASE, '项目信息', '项目架构信息', 'html');
const OUT_DIR = path.join(BASE, '项目信息', '项目架构信息');

const PAGES = [
  { html: '01-业务架构图.html', out: '01-业务架构图.png' },
  { html: '02-数据架构图.html', out: '02-数据架构图.png' },
  { html: '03-应用架构图.html', out: '03-应用架构图.png' },
  { html: '04-技术架构图.html', out: '04-技术架构图.png' }
];

(async () => {
  const browser = await chromium.launch({
    channel: 'chrome',
    args: ['--no-sandbox', '--disable-dev-shm-usage', '--font-render-hinting=none']
  });
  const ctx = await browser.newContext({
    viewport: { width: 1600, height: 600 },
    deviceScaleFactor: 2
  });

  for (const p of PAGES) {
    const page = await ctx.newPage();
    const src = path.join(HTML_DIR, p.html);
    const dst = path.join(OUT_DIR, p.out);
    await page.goto('file:///' + src.replace(/\\/g, '/'), { waitUntil: 'networkidle' });
    await page.waitForTimeout(500);
    await page.screenshot({ path: dst, fullPage: true, type: 'png' });
    await page.close();

    const size = fs.statSync(dst).size;
    console.log(`[OK] ${p.out}  ${(size / 1024).toFixed(0)} KB`);
  }

  await browser.close();
  console.log('全部架构图渲染完成');
})().catch((e) => {
  console.error('渲染失败:', e);
  process.exit(1);
});
