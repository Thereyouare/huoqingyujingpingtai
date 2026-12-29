// 登录页单独截图（需无登录态）
const pw = require('D:/node/node_global/node_modules/@playwright/test/node_modules/playwright')
const path = require('path')

const BASE = process.env.SHOT_BASE || 'http://127.0.0.1:81'
const OUT = path.join(__dirname, '项目静态文件或者截图')

;(async () => {
  const browser = await pw.chromium.launch({
    headless: true,
    channel: 'chrome',
    args: ['--no-sandbox', '--disable-dev-shm-usage']
  })
  // 独立 context：不注入 token，保持未登录状态
  const context = await browser.newContext({
    viewport: { width: 1920, height: 1080 },
    locale: 'zh-CN',
    timezoneId: 'Asia/Shanghai'
  })
  const page = await context.newPage()
  await page.goto(BASE + '/login', { waitUntil: 'networkidle', timeout: 45000 })
  await page.waitForTimeout(3000)
  await page.screenshot({ path: path.join(OUT, '01-登录页.png') })
  console.log('登录页截图完成, url =', page.url())
  await browser.close()
})().catch((e) => {
  console.error('ERR', e.message)
  process.exit(1)
})
