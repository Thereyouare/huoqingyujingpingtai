// 架构图局部裁剪校验工具：按 SVG viewBox 坐标精确截取 PNG 区域
// 用法: node .doc/crop-arch.js <html名> <x> <y> <w> <h> <输出名>
const path = require('path');
const { chromium } = require('D:/node/node_global/node_modules/@playwright/test/node_modules/playwright');

const BASE = __dirname;
const HTML_DIR = path.join(BASE, '项目信息', '项目架构信息', '应用结构优化', 'html');
const OUT_DIR = path.join(BASE, '项目信息', '项目架构信息', '应用结构优化');

const [, , htmlName, x, y, w, h, outName] = process.argv;
if (!htmlName || !outName) {
  console.error('用法: node .doc/crop-arch.js <html名> <x> <y> <w> <h> <输出名>');
  process.exit(1);
}

(async () => {
  const browser = await chromium.launch({
    channel: 'chrome',
    args: ['--no-sandbox', '--disable-dev-shm-usage', '--font-render-hinting=none']
  });
  const ctx = await browser.newContext({ viewport: { width: 1600, height: 600 }, deviceScaleFactor: 2 });
  const page = await ctx.newPage();
  const src = path.join(HTML_DIR, htmlName);
  await page.goto('file:///' + src.replace(/\\/g, '/'), { waitUntil: 'networkidle' });
  await page.waitForTimeout(400);

  const box = await page.evaluate(() => {
    const svg = document.querySelector('.svg-wrap svg');
    const r = svg.getBoundingClientRect();
    const vb = svg.viewBox.baseVal;
    return {
      left: r.left + window.scrollX,
      top: r.top + window.scrollY,
      width: r.width,
      vbX: vb.x, vbY: vb.y, vbW: vb.width, vbH: vb.height
    };
  });

  const scale = box.width / box.vbW;
  const sx = Number(x), sy = Number(y), sw = Number(w), sh = Number(h);
  const clip = {
    x: box.left + (sx - box.vbX) * scale,
    y: box.top + (sy - box.vbY) * scale,
    width: sw * scale,
    height: sh * scale
  };

  const out = path.join(OUT_DIR, outName);
  await page.screenshot({ path: out, clip, fullPage: true, type: 'png' });
  console.log(`[OK] ${outName}  clip=${JSON.stringify(clip)}`);
  await browser.close();
})().catch((e) => {
  console.error('裁剪失败:', e);
  process.exit(1);
});
