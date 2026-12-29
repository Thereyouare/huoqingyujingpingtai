// 目标架构图渲染脚本：将 应用结构优化/html/ 下的 HTML 渲染为 2 倍高清 PNG
// 用法：node .doc/render-arch-opt.js
const path = require('path');
const fs = require('fs');
const { chromium } = require('D:/node/node_global/node_modules/@playwright/test/node_modules/playwright');

const BASE = __dirname;
const HTML_DIR = path.join(BASE, '项目信息', '项目架构信息', '应用结构优化', 'html');
const OUT_DIR = path.join(BASE, '项目信息', '项目架构信息', '应用结构优化');

const PAGES = [
  { html: '01-目标业务架构图.html', out: '01-目标业务架构图.png' },
  { html: '02-目标数据架构图.html', out: '02-目标数据架构图.png' },
  { html: '03-目标应用架构图.html', out: '03-目标应用架构图.png' },
  { html: '04-目标技术架构图.html', out: '04-目标技术架构图.png' }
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
    await page.waitForTimeout(400);
    await page.screenshot({ path: dst, fullPage: true, type: 'png' });
    await page.close();
    console.log(`[OK] ${p.out}  ${(fs.statSync(dst).size / 1024).toFixed(0)} KB`);
  }

  await browser.close();
  console.log('目标架构图渲染完成');
})().catch((e) => {
  console.error('渲染失败:', e);
  process.exit(1);
});
