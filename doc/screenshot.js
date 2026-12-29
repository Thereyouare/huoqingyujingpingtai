// 火情预警平台 - 页面截图脚本
// 用途：登录 mock 后端，逐页访问业务页面并输出 PNG 截图到 .doc/项目静态文件或者截图
// 运行：node .doc/screenshot.js

const pw = require('D:/node/node_global/node_modules/@playwright/test/node_modules/playwright')
const fs = require('fs')
const path = require('path')

const BASE = process.env.SHOT_BASE || 'http://127.0.0.1:81'
const OUT = path.join(__dirname, '项目静态文件或者截图')

/**
 * 待截图页面清单
 * 路径严格对齐 mock-server.js 中按真实 sys_menu 构造的路由
 */
const PAGES = [
  { file: '01-登录页.png', url: '/login', wait: 2500, full: false, name: '登录页', noAuth: true },
  { file: '02-首页工作台.png', url: '/index', wait: 3500, full: false, name: '首页工作台' },
  { file: '03-可视化大屏.png', url: '/screen', wait: 4000, full: false, name: '可视化大屏' },
  { file: '04-实时告警.png', url: '/fireManage/realtimeAlarm', wait: 3000, full: false, name: '实时告警' },
  { file: '05-告警规则配置.png', url: '/fireManage/alarmRule', wait: 3000, full: false, name: '告警规则配置' },
  { file: '06-工单列表.png', url: '/workOrder/list', wait: 3000, full: false, name: '工单列表' },
  { file: '07-工单处置.png', url: '/workOrder/dispose', wait: 3000, full: false, name: '工单处置' },
  { file: '08-设备列表.png', url: '/device/deviceInfo', wait: 3000, full: false, name: '设备列表' },
  { file: '09-视频监控.png', url: '/device/videoMonitor', wait: 3500, full: false, name: '视频监控' },
  { file: '10-设备分组.png', url: '/device/deviceGroup', wait: 3000, full: false, name: '设备分组' },
  { file: '11-值班区域.png', url: '/duty/dutyArea', wait: 3000, full: false, name: '值班区域' },
  { file: '12-排班管理.png', url: '/duty/dutySchedule', wait: 3000, full: false, name: '排班管理' },
  { file: '13-值班记录.png', url: '/duty/dutyRecord', wait: 3000, full: false, name: '值班记录' },
  { file: '14-AI识别配置.png', url: '/fireRecognize/aiConfig', wait: 3000, full: false, name: 'AI识别配置' },
  { file: '15-识别记录.png', url: '/fireRecognize/recognizeRecord', wait: 3000, full: false, name: '识别记录' },
  { file: '16-抽帧策略配置.png', url: '/fireRecognize/frameStrategy', wait: 3000, full: false, name: '抽帧策略配置' },
  { file: '17-抽帧调试.png', url: '/fireRecognize/frameGrab', wait: 3000, full: false, name: '抽帧调试' },
  { file: '18-运行监控.png', url: '/fireRecognize/frameMonitor', wait: 3500, full: false, name: '运行监控' },
  { file: '19-AI调用统计.png', url: '/fireRecognize/aiCallLog', wait: 3000, full: false, name: 'AI调用统计' },
  { file: '20-通知渠道配置.png', url: '/notify/notifyChannel', wait: 3000, full: false, name: '通知渠道配置' },
  { file: '21-通知规则配置.png', url: '/notify/notifyRule', wait: 3000, full: false, name: '通知规则配置' },
  { file: '22-通知发送记录.png', url: '/notify/notifyRecord', wait: 3000, full: false, name: '通知发送记录' },
  { file: '23-接口调用记录.png', url: '/integration/invokeLog', wait: 3000, full: false, name: '接口调用记录' },
  { file: '24-接口状态监控.png', url: '/integration/invokeStatus', wait: 3500, full: false, name: '接口状态监控' }
]

;(async () => {
  if (!fs.existsSync(OUT)) {
    fs.mkdirSync(OUT, { recursive: true })
  }

  const browser = await pw.chromium.launch({
    headless: true,
    channel: 'chrome',
    args: ['--no-sandbox', '--disable-dev-shm-usage', '--force-device-scale-factor=1']
  })

  const context = await browser.newContext({
    viewport: { width: 1920, height: 1080 },
    deviceScaleFactor: 1,
    locale: 'zh-CN',
    timezoneId: 'Asia/Shanghai'
  })

  // 注入登录态，跳过登录页交互
  await context.addInitScript(() => {
    localStorage.setItem('ryplus_uni:token', JSON.stringify({ data: 'mock-token-for-screenshot' }))
    localStorage.setItem('ryplus_uni:tenantId', JSON.stringify({ data: '000000' }))
  })

  const page = await context.newPage()
  const consoleErrors = []

  page.on('console', (msg) => {
    if (msg.type() === 'error') {
      consoleErrors.push(msg.text().slice(0, 200))
    }
  })

  const results = []

  for (const p of PAGES) {
    const target = BASE + p.url
    try {
      await page.goto(target, { waitUntil: 'networkidle', timeout: 45000 })
    } catch (e) {
      // networkidle 超时则退化为 domcontentloaded
      try {
        await page.goto(target, { waitUntil: 'domcontentloaded', timeout: 30000 })
      } catch (e2) {
        results.push({ name: p.name, file: p.file, status: '导航失败: ' + e2.message.split('\n')[0] })
        continue
      }
    }

    await page.waitForTimeout(p.wait)

    // 大屏页面需要额外等待图表动画
    if (p.url.includes('screen')) {
      await page.waitForTimeout(2500)
    }

    const filePath = path.join(OUT, p.file)
    await page.screenshot({ path: filePath, fullPage: p.full })

    // 检查是否停留在登录页（说明鉴权失败）
    const currentUrl = page.url()
    const title = await page.title()
    const isLogin = currentUrl.includes('/login')

    results.push({
      name: p.name,
      file: p.file,
      status: isLogin ? '⚠ 被重定向到登录页' : 'OK',
      url: currentUrl.replace(BASE, ''),
      title
    })
    console.log(`[截图] ${p.name} -> ${p.file} | ${isLogin ? '跳登录页' : 'OK'} | ${currentUrl.replace(BASE, '')}`)
  }

  await browser.close()
  console.log('\n===== 截图结果汇总 =====')
  results.forEach((r) => console.log(`${r.status === 'OK' ? '✓' : '✗'} ${r.name} (${r.file}) ${r.status}`))

  if (consoleErrors.length) {
    console.log(`\n控制台错误 ${consoleErrors.length} 条，前 10 条：`)
    consoleErrors.slice(0, 10).forEach((e) => console.log('  - ' + e))
  }

  fs.writeFileSync(path.join(OUT, '_截图清单.json'), JSON.stringify({ results, consoleErrors }, null, 2), 'utf8')
})().catch((e) => {
  console.error('截图脚本异常:', e)
  process.exit(1)
})
