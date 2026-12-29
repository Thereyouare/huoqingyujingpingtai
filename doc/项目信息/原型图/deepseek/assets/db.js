/* 火情预警平台原型 · 数据层（localStorage 持久化 + 演示数据） */

/* v3：告警规则去掉 scopeGroup（设备分组）、增加 algo（识别算法）；
 *     识别结果与规则改为一对一，「算法+结果编码」全局唯一
 * 升版本号是为了让浏览器丢弃 v2 的旧结构数据，否则旧规则缺 algo 会渲染异常 */
const DB_KEY = 'fire_proto_db_v3';

/* ---------- 工具 ---------- */
function uid(prefix) {
  return (prefix || 'ID') + Date.now().toString(36).toUpperCase() + Math.random().toString(36).slice(2, 6).toUpperCase();
}
function now() {
  const d = new Date();
  const p = n => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`;
}
function today() {
  return now().slice(0, 10);
}
function minutesAgo(m) {
  const d = new Date(Date.now() - m * 60000);
  const p = n => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`;
}

/* ---------- 初始数据 ---------- */
function seed() {
  const AREAS = [
    { id: 'AR01', name: '青松林场' },
    { id: 'AR02', name: '白桦林场' },
    { id: 'AR03', name: '红石林场' },
  ];

  // 设备与分组：多对一，一台设备只归属一个分组
  // 分组与巡检策略：一对多，一个分组只关联一条巡检策略
  // 分组为平铺结构，无层级
  // 分组负责人：告警确认后按「设备所属分组的负责人」自动派发工单
  const groups = [
    { id: 'G001', name: '青松林场东区', owner: '张伟', ownerAccount: 'zhangwei',
      ownerUserIds: ['U002'], ownerPhone: '13800000002', status: '启用',
      deviceIds: ['D001', 'D002'], policyId: 'P001', remark: '重点防火区' },
    { id: 'G002', name: '青松林场西区', owner: '李强', ownerAccount: 'liqiang',
      ownerUserIds: ['U003'], ownerPhone: '13800000003', status: '启用',
      deviceIds: ['D003'], policyId: 'P001', remark: '' },
    { id: 'G003', name: '白桦林场全域', owner: '王芳', ownerAccount: 'wangfang',
      ownerUserIds: ['U004'], ownerPhone: '13800000004', status: '启用',
      deviceIds: ['D004', 'D005'], policyId: 'P002', remark: '面积大、通道多' },
    { id: 'G004', name: '红石林场重点区', owner: '赵敏', ownerAccount: 'zhaomin',
      ownerUserIds: ['U005'], ownerPhone: '13800000005', status: '启用',
      deviceIds: ['D006'], policyId: 'P002', remark: '' },
  ];

  // 设备自动巡检策略（一条策略可被多个分组关联，一个分组只关联一条策略）
  const policies = [
    { id: 'P001', name: '常规离线巡检', judgeMode: '两者同时满足', failThreshold: 5, offlineMinutes: 30,
      startTime: '08:00', intervalMinutes: 60, inspectTimes: 3,
      suppressHours: 2, autoClose: '否', status: '启用',
      lastRun: minutesAgo(5) },
    { id: 'P002', name: '重点林区加强巡检', judgeMode: '连续失败次数', failThreshold: 3, offlineMinutes: 15,
      startTime: '07:00', intervalMinutes: 30, inspectTimes: 6,
      suppressHours: 1, autoClose: '否', status: '启用',
      lastRun: minutesAgo(5) },
  ];

  const devices = [
    { id: 'D001', code: '65282300031320000024', name: '青松东-01 瞭望塔', type: '瞭望塔',
      location: '青松林场东侧山脊', lng: 106.5123, lat: 25.3341, areaId: 'AR01', groupIds: ['G001'],
      url: 'http://120.70.98.176:5007/pss/xxx01.flv', online: '在线', enabled: '启用',
      lastGrab: minutesAgo(2), failCount: 0, remark: '' },
    { id: 'D002', code: '65282300031320000031', name: '青松东-02 球机', type: '球机',
      location: '青松林场东侧入口', lng: 106.5201, lat: 25.3322, areaId: 'AR01', groupIds: ['G001'],
      url: 'http://120.70.98.176:5007/pss/xxx02.flv', online: '在线', enabled: '启用',
      lastGrab: minutesAgo(3), failCount: 1, remark: '' },
    { id: 'D003', code: '65282300031320000048', name: '青松西-01 枪机', type: '枪机',
      location: '青松林场西侧瞭望点', lng: 106.4988, lat: 25.3401, areaId: 'AR01', groupIds: ['G002'],
      url: 'http://120.70.98.176:5007/pss/xxx03.flv', online: '异常', enabled: '启用',
      lastGrab: minutesAgo(65), failCount: 7, remark: '近一小时频繁失败' },
    { id: 'D004', code: '65310002031320069403', name: '白桦全域-01 枪机', type: '枪机',
      location: '白桦林场北坡', lng: 106.6211, lat: 25.4102, areaId: 'AR02', groupIds: ['G003'],
      url: 'http://120.71.149.157:5015/pss/xxx04.flv', online: '在线', enabled: '启用',
      lastGrab: minutesAgo(1), failCount: 0, remark: '' },
    { id: 'D005', code: '65310002031320069519', name: '白桦全域-02 球机', type: '球机',
      location: '白桦林场南坡', lng: 106.6333, lat: 25.4011, areaId: 'AR02', groupIds: ['G003'],
      url: 'http://120.71.149.157:5015/pss/xxx05.flv', online: '离线', enabled: '启用',
      lastGrab: minutesAgo(180), failCount: 12, remark: '设备已离线超过 3 小时' },
    { id: 'D006', code: '65402604801327011134', name: '红石重点-01 枪机', type: '枪机',
      location: '红石林场主峰', lng: 106.7002, lat: 25.4550, areaId: 'AR03', groupIds: ['G004'],
      url: 'http://120.71.149.157:5015/pss/xxx06.flv', online: '在线', enabled: '启用',
      lastGrab: minutesAgo(4), failCount: 0, remark: '' },
  ];

  // 抽帧策略：按「设备分组」配置，一条策略可覆盖多个分组（多选）
  // 不再有「全局默认 / 通道级」范围之分，也不再绑定单个设备
  // 识别算法可多选；绑定告警规则按所选算法过滤（规则本身已绑定算法 + 算法结果）
  const strategies = [
    { id: 'S001', groupIds: ['G001', 'G002'], groupNames: '青松林场东区、青松林场西区',
      interval: 30, grabCount: 2, streamType: 'flv', timeStart: '00:00',
      imgW: 1280, imgH: 720, quality: 85,
      algos: ['烟火识别-v2'], ruleIds: ['R001'],
      connectTimeout: 10000, readTimeout: 10000, retryCount: 1, retryBackoff: 10,
      aiMinInterval: 0, aiConcurrency: 0, aiBackoffThreshold: 5, aiBackoffSeconds: 60,
      reuseEnabled: '启用', reuseWindow: 5, reuseRange: '同设备分组',
      status: '已生效' },
    { id: 'S002', groupIds: ['G003'], groupNames: '白桦林场全域',
      interval: 45, grabCount: 1, streamType: 'flv', timeStart: '06:00',
      imgW: 1920, imgH: 1080, quality: 75,
      algos: ['烟雾识别-v1'], ruleIds: ['R002'],
      connectTimeout: 15000, readTimeout: 15000, retryCount: 0, retryBackoff: 10,
      aiMinInterval: 5, aiConcurrency: 4, aiBackoffThreshold: 3, aiBackoffSeconds: 120,
      reuseEnabled: '启用', reuseWindow: 10, reuseRange: '同设备分组',
      status: '已生效' },
    { id: 'S003', groupIds: ['G004'], groupNames: '红石林场重点区',
      interval: 60, grabCount: 1, streamType: 'flv', timeStart: '00:00',
      imgW: 1280, imgH: 720, quality: 80,
      algos: ['烟火识别-v2', '烟雾识别-v1'], ruleIds: ['R001', 'R002'],
      connectTimeout: 10000, readTimeout: 10000, retryCount: 0, retryBackoff: 10,
      aiMinInterval: 0, aiConcurrency: 0, aiBackoffThreshold: 5, aiBackoffSeconds: 60,
      reuseEnabled: '停用', reuseWindow: 5, reuseRange: '同设备分组',
      status: '已生效' },
  ];

  // 告警只携带「命中那一帧」的快照，不做多帧轮播（画面窗口是单帧）
  const alarms = [
    { id: 'AL20261119001', level: '紧急', deviceId: 'D001', areaId: 'AR01',
      time: minutesAgo(8), confidence: 0.92, judge: '确认火情', status: '待确认',
      handler: '', workOrderId: '', source: '算法识别',
      frameNo: 'FR20261119008', frameTime: minutesAgo(8),
      framePath: '/data/frames/20261119/frame_0008.jpg', bbox: '画面右上 1/4 (x:620,y:180,w:340,h:260)',
      basis: '连续命中 3 次，置信度 0.92 ≥ 阈值 0.65；火点区域：画面右上 1/4',
      confirmNote: '', misReportReason: '' },
    { id: 'AL20261119002', level: '重要', deviceId: 'D004', areaId: 'AR02',
      time: minutesAgo(25), confidence: 0.78, judge: '疑似火情', status: '待确认',
      handler: '', workOrderId: '', source: '算法识别',
      frameNo: 'FR20261119021', frameTime: minutesAgo(25),
      framePath: '/data/frames/20261119/frame_0021.jpg', bbox: '画面中部 (x:440,y:300,w:280,h:200)',
      basis: '连续命中 2 次，置信度 0.78 ≥ 阈值 0.75；火点区域：画面中部',
      confirmNote: '', misReportReason: '' },
    { id: 'AL20261119003', level: '一般', deviceId: 'D006', areaId: 'AR03',
      time: minutesAgo(95), confidence: 0.81, judge: '确认火情', status: '误报',
      handler: '', workOrderId: '', source: '算法识别',
      frameNo: 'FR20261119030', frameTime: minutesAgo(95),
      framePath: '/data/frames/20261119/frame_0030.jpg', bbox: '画面左下 (x:120,y:520,w:300,h:220)',
      basis: '连续命中 3 次，置信度 0.81 ≥ 阈值 0.65',
      confirmNote: '', misReportReason: '光影' },
    { id: 'AL20261118001', level: '重要', deviceId: 'D002', areaId: 'AR01',
      time: '2026-11-18 15:22:10', confidence: 0.73, judge: '确认火情', status: '已闭环',
      handler: '李强', workOrderId: 'WO20261118001', source: '算法识别',
      frameNo: 'FR20261118006', frameTime: '2026-11-18 15:22:10',
      framePath: '/data/frames/20261118/frame_0006.jpg', bbox: '画面中部 (x:500,y:340,w:260,h:190)',
      basis: '连续命中 3 次，置信度 0.73', confirmNote: '现场确认为烟点，已控制',
      misReportReason: '' },
  ];

  const workOrders = [
    { id: 'WO20261119001', type: '火情处置', level: '紧急', source: '告警',
      sourceId: 'AL20261119001', title: '青松东-01 瞭望塔 确认火情处置',
      unit: '青松林场', assignee: '张伟', dispatcher: '值班调度', status: '待派单',
      createdAt: minutesAgo(7), dispatchedAt: '', deadline: 120,
      transferReason: '', signIn: false, disposeNote: '', photos: 0,
      fireState: '', fireArea: '', measure: '', needSupport: false,
      reviewNote: '', reviewer: '', reviewedAt: '', traces: [
        { node: '生成', by: '系统', at: minutesAgo(7), content: '由告警 AL20261119001 确认后自动生成' }] },
    { id: 'WO20261118001', type: '火情处置', level: '重要', source: '告警',
      sourceId: 'AL20261118001', title: '青松东-02 球机 火情处置',
      unit: '青松林场', assignee: '李强', dispatcher: '值班调度', status: '已闭环',
      createdAt: '2026-11-18 15:25:00', dispatchedAt: '2026-11-18 15:26:00', deadline: 120,
      transferReason: '', signIn: true, disposeNote: '现场为烟点，已用灭火器处理并开挖隔离带',
      photos: 2, fireState: '已控制', fireArea: 0.05, measure: '灭火器扑救 + 开挖隔离带',
      needSupport: false, reviewNote: '处置到位，画面已恢复正常', reviewer: '王芳',
      reviewedAt: '2026-11-18 16:40:00', traces: [
        { node: '生成', by: '系统', at: '2026-11-18 15:25:00', content: '由告警 AL20261118001 自动生成' },
        { node: '派发', by: '值班调度', at: '2026-11-18 15:26:00', content: '派发给李强' },
        { node: '签到', by: '李强', at: '2026-11-18 15:48:00', content: '现场签到' },
        { node: '提交', by: '李强', at: '2026-11-18 16:20:00', content: '提交处置结果' },
        { node: '复核', by: '王芳', at: '2026-11-18 16:40:00', content: '复核通过，工单闭环' }] },
  ];

  // 告警规则只保留四组：基础信息 / 判定条件 / 通知设置 / 去重条件
  // 通知范围已取消：规则命中的告警全部通知，只由「触达方式」决定走哪些渠道
  // 设备分组已取消：规则只描述「哪个算法的哪个结果算火情」，分组与规则的组合放到「通道抽帧策略」里
  // 告警类型不再手填，必须先选「识别算法」，类型只能从该算法的识别结果里挑（algo + alarmType）
  const alarmRules = [
    { id: 'R001', name: '青松林场火情规则',
      algo: '烟火识别-v2', alarmType: 'fire',
      confidence: 0.65, hitCount: 2, window: 10, level: '紧急',
      notifyWays: ['站内消息', '短信'],
      dedup: 15 },
    { id: 'R002', name: '白桦林场烟情规则',
      algo: '烟雾识别-v1', alarmType: 'smoke_high',
      confidence: 0.75, hitCount: 2, window: 15, level: '重要',
      notifyWays: ['站内消息'],
      dedup: 20 },
  ];

  const schedules = [
    { id: uid('SC'), time: minutesAgo(1), shouldCount: 6, generated: 5, skipped: 1,
      skipReason: '通道异常暂停', delivered: 5, failed: 0, reuseHit: 2, cost: 128 },
  ];


  const nodes = [
    { id: 'N001', name: '采集节点-01', host: '192.168.100.61:8090', group: '采集组A',
      maxConcurrency: 48, running: 32, cpu: 62, mem: 58, status: '运行中' },
    { id: 'N002', name: '采集节点-02', host: '192.168.100.62:8090', group: '采集组A',
      maxConcurrency: 48, running: 45, cpu: 88, mem: 82, status: '运行中' },
    { id: 'N003', name: '采集节点-03', host: '192.168.100.63:8090', group: '采集组B',
      maxConcurrency: 32, running: 12, cpu: 34, mem: 41, status: '运行中' },
    { id: 'N004', name: '采集节点-04', host: '192.168.100.64:8090', group: '采集组B',
      maxConcurrency: 32, running: 0, cpu: 3, mem: 12, status: '已停用' },
  ];

  const topics = [
    { node: '采集节点-01', topic: 'fire-video-stream', group: 'fire-frame-extract-group',
      partitions: 48, offset: 1284, lag: 0, lastTime: minutesAgo(1) },
    { node: '采集节点-01', topic: 'fire-frame-image', group: 'fire-frame-ai-group',
      partitions: 48, offset: 8920, lag: 12, lastTime: minutesAgo(1) },
    { node: '采集节点-02', topic: 'fire-video-stream', group: 'fire-frame-extract-group',
      partitions: 48, offset: 1533, lag: 0, lastTime: minutesAgo(2) },
    { node: '采集节点-02', topic: 'fire-frame-image', group: 'fire-frame-ai-group',
      partitions: 48, offset: 9112, lag: 340, lastTime: minutesAgo(5) },
    { node: '采集节点-03', topic: 'fire-frame-image', group: 'fire-frame-ai-group',
      partitions: 48, offset: 7455, lag: 2100, lastTime: minutesAgo(22) },
  ];

  const queues = [
    { topic: 'fire-video-stream', group: 'fire-frame-extract-group', lag: 0, rate: 12, lagTime: '0 秒', offset: 1284 },
    { topic: 'fire-frame-image', group: 'fire-frame-ai-group', lag: 2452, rate: 8, lagTime: '5 分钟', offset: 8920 },
    { topic: 'fire-alarm-event', group: 'fire-alarm-group', lag: 0, rate: 1, lagTime: '0 秒', offset: 320 },
    { topic: 'fire-workorder-event', group: 'fire-workorder-group', lag: 18, rate: 0.5, lagTime: '36 秒', offset: 88 },
  ];

  const pipes = [
    { name: '抽帧任务管道', biz: '抽帧任务', topic: 'fire-video-stream',
      group: 'fire-frame-extract-group', retry: 0, dead: '人工处理', status: '启用' },
    { name: '图片识别管道', biz: '图片识别', topic: 'fire-frame-image',
      group: 'fire-frame-ai-group', retry: 3, dead: '人工处理', status: '启用' },
    { name: '告警通知管道', biz: '告警通知', topic: 'fire-alarm-event',
      group: 'fire-alarm-group', retry: 3, dead: '丢弃并告警', status: '启用' },
  ];

  // 算法目录：一条记录 = 一个「算法名称 + 版本」。
  // 除了列表用的 scene/timeout，还带接口登记信息（平台、接口地址、应用凭证、区域、设备 UUID、重试次数），
  // 这样「修改算法」打开时能回显完整表单，而不是一堆空白必填项。
  const algos = [
    { name: '烟火识别-v2', version: 'v2.1.0', scene: '白天 / 林区 / 草场', timeout: 30, retryTimes: 2,
      platform: 'tele', apiUrl: 'https://ai-xh.example.com/open/v1/fire', appId: 'APP-FIRE-0001',
      region: 'BJ', deviceUuid: 'UUID-FIRE-0102', status: '启用',
      remark: '白天可见光明火 + 烟雾联合识别，当前主力版本' },
    { name: '烟火识别-v1', version: 'v1.8.2', scene: '夜间 / 林区', timeout: 30, retryTimes: 2,
      platform: 'tele', apiUrl: 'https://ai-xh.example.com/open/v1/fire', appId: 'APP-FIRE-0002',
      region: 'BJ', deviceUuid: 'UUID-FIRE-0101', status: '启用',
      remark: '夜间红外画面使用，稳定但虚警略高' },
    { name: '烟雾识别-v1', version: 'v1.2.0', scene: '多烟雾场景', timeout: 25, retryTimes: 2,
      platform: 'tele', apiUrl: 'https://ai-xh.example.com/open/v1/smoke', appId: 'APP-SMOKE-0001',
      region: 'BJ', deviceUuid: 'UUID-SMOKE-0201', status: '启用',
      remark: '远距离烟雾先兆识别，配合烟火识别做早期预警' },
    { name: '车辆识别人工复核', version: 'v0.9.0', scene: '卡口', timeout: 20, retryTimes: 1,
      platform: 'deepseek', apiUrl: 'https://api.deepseek.example.com/v1/vision', appId: 'APP-VEHICLE-0001',
      region: 'BJ', deviceUuid: '', status: '停用',
      remark: '林区卡口车辆进出统计，误报较多，先停用' },
  ];

  const aiLogs = [
    { id: 'AI24001', device: '青松东-01 瞭望塔', algo: '烟火识别-v2', cost: 812,
      result: '有火 0.92', ok: true, time: minutesAgo(8) },
    { id: 'AI24002', device: '白桦全域-01 枪机', algo: '烟火识别-v2', cost: 745,
      result: '有火 0.78', ok: true, time: minutesAgo(25) },
    { id: 'AI24003', device: '红石重点-01 枪机', algo: '烟雾识别-v1', cost: 1024,
      result: '有烟 0.81', ok: true, time: minutesAgo(95) },
    { id: 'AI24004', device: '青松西-01 枪机', algo: '烟火识别-v2', cost: 30000,
      result: '超时', ok: false, time: minutesAgo(110) },
    { id: 'AI24005', device: '青松东-02 球机', algo: '烟火识别-v1', cost: 690,
      result: '无火 0.12', ok: true, time: minutesAgo(130) },
  ];

  /* ==================== 算法结果（算法目录录入，告警规则按算法取结果） ==================== */
  // 一种算法对应多条识别结果，告警规则的「告警类型」只能从所选算法的结果里挑
  // algo：所属算法名（与 algos.name 对应）；code：算法返回的结果编码；status：启用/停用
  const aiResults = [
    { id: 'AR001', algo: '烟火识别-v2', code: 'fire', name: '有火', type: '火情类',
      desc: '画面中检测到明火', rules: 2, status: '启用' },
    { id: 'AR002', algo: '烟火识别-v2', code: 'smoke', name: '有烟', type: '烟雾类',
      desc: '画面中检测到疑似烟雾', rules: 1, status: '启用' },
    { id: 'AR003', algo: '烟火识别-v2', code: 'none', name: '无火', type: '非火情类',
      desc: '未检测到火情特征', rules: 0, status: '启用' },
    { id: 'AR004', algo: '烟火识别-v1', code: 'fire', name: '有火', type: '火情类',
      desc: '老版本算法的有火结论', rules: 1, status: '启用' },
    { id: 'AR005', algo: '烟雾识别-v1', code: 'smoke_high', name: '高浓度烟', type: '烟雾类',
      desc: '烟雾浓度较高', rules: 1, status: '启用' },
    { id: 'AR006', algo: '车辆识别人工复核', code: 'vehicle', name: '车辆', type: '其他',
      desc: '检测到车辆进入林区', rules: 0, status: '停用' },
  ];

  // 通知记录：事件类型 + 业务编号定位（ticket_id 已废弃），四态发送状态
  const notices = [
    { id: 'M0001', eventType: '火情告警', bizNo: 'ALM20261124001', content: '【紧急】青松东-01 瞭望塔 确认火情',
      channel: '火情短信', channelType: '短信', receiver: '张伟 / 138****0002',
      status: '已送达', failReason: '', sendCount: 1,
      sendTime: minutesAgo(8), deliverTime: minutesAgo(8), resendTime: '', resendUser: '' },
    { id: 'M0002', eventType: '火情告警', bizNo: 'ALM20261124001', content: '【紧急】青松东-01 瞭望塔 确认火情',
      channel: '站内消息', channelType: '站内消息', receiver: '调度员 / 139****0006',
      status: '已送达', failReason: '', sendCount: 1,
      sendTime: minutesAgo(8), deliverTime: minutesAgo(8), resendTime: '', resendUser: '' },
    { id: 'M0003', eventType: '火情告警', bizNo: 'ALM20261124003', content: '【重要】白桦全域-01 疑似火情待确认',
      channel: '值班外呼', channelType: '语音外呼', receiver: '值班员 / 138****0002',
      status: '失败', failReason: '服务商返回：主叫号码未备案', sendCount: 2,
      sendTime: minutesAgo(25), deliverTime: '', resendTime: '', resendUser: '' },
    { id: 'M0004', eventType: '工单', bizNo: 'WO20261119001', content: '工单已派发，请及时处理',
      channel: '站内消息', channelType: '站内消息', receiver: '张伟 / 138****0002',
      status: '已送达', failReason: '', sendCount: 1,
      sendTime: minutesAgo(7), deliverTime: minutesAgo(7), resendTime: '', resendUser: '' },
    { id: 'M0005', eventType: '节点过载', bizNo: 'NODE-02', content: '采集节点-02 CPU 超过 85%，已进入过载保护',
      channel: '站内消息', channelType: '站内消息', receiver: '运维组 / admin',
      status: '已发送', failReason: '', sendCount: 1,
      sendTime: minutesAgo(12), deliverTime: '', resendTime: '', resendUser: '' },
    { id: 'M0006', eventType: '火情告警', bizNo: 'ALM20261124005', content: '【紧急】红石北-02 明火确认',
      channel: '火情短信', channelType: '短信', receiver: '李强 / 138****0003',
      status: '重发中', failReason: '上次失败：接口超时', sendCount: 2,
      sendTime: minutesAgo(3), deliverTime: '', resendTime: '', resendUser: '' },
  ];

  // 通知渠道：一种类型只允许一行，参数齐全才进「触达方式」下拉
  const notifyChannels = [
    { id: 'N001', type: 'in_site', typeName: '站内消息', name: '站内消息', enabled: true, degradeOrder: 1,
      complete: true, missing: '', appKeyMasked: '', testStatus: '通过', testTime: minutesAgo(30),
      testMessage: '测试成功：已向当前账号发送一条测试通知',
      config: {} },
    { id: 'N002', type: 'sms', typeName: '短信', name: '火情短信', enabled: true, degradeOrder: 2,
      complete: true, missing: '', appKeyMasked: '******', testStatus: '通过', testTime: minutesAgo(75),
      testMessage: '测试成功：短信通道返回成功',
      config: { apiUrl: 'https://sms.example.com/api/send', sign: '【火情预警平台】', templateId: 'SMS_2026_ALARM' } },
    { id: 'N003', type: 'voice', typeName: '语音外呼', name: '值班外呼', enabled: true, degradeOrder: 3,
      complete: false, missing: '缺少参数：凭证(appKey)', appKeyMasked: '', testStatus: '失败', testTime: minutesAgo(120),
      testMessage: '测试失败：缺少参数：凭证(appKey)',
      config: { apiUrl: 'https://voice.example.com/call', templateId: 'VOICE_ALARM', fromNumber: '0755-88886666' } },
    { id: 'N004', type: 'intercom', typeName: '对讲', name: '林场对讲', enabled: false, degradeOrder: 4,
      complete: false, missing: '缺少参数：apiUrl、channelCode', appKeyMasked: '', testStatus: '未测试', testTime: '',
      testMessage: '', config: {} },
    { id: 'N005', type: 'push', typeName: 'APP推送', name: 'APP推送', enabled: false, degradeOrder: 5,
      complete: false, missing: '缺少参数：apiUrl、appId、凭证(appKey)', appKeyMasked: '', testStatus: '未测试', testTime: '',
      testMessage: '', config: {} },
  ];

  const opsLogs = [
    { user: 'admin', action: '修改', target: '抽帧策略 S002', time: minutesAgo(15), result: '成功', ip: '192.168.100.20' },
    { user: '张伟', action: '派单', target: '工单 WO20261119001', time: minutesAgo(7), result: '成功', ip: '192.168.100.31' },
    { user: '李强', action: '提交处置', target: '工单 WO20261118001', time: '2026-11-18 16:20:00', result: '成功', ip: '192.168.100.42' },
    { user: 'admin', action: '策略变更', target: '告警规则 R001', time: '2026-11-18 09:12:00', result: '成功', ip: '192.168.100.20' },
    { user: 'unknown', action: '登录', target: '系统', time: '2026-11-18 03:20:00', result: '失败', ip: '10.0.0.88' },
  ];

  const users = [
    { id: 'U001', account: 'admin', name: '管理员', phone: '13800000001',
      dept: '平台管理部', area: '全部区域', status: '正常', roles: '管理员' },
    { id: 'U002', account: 'zhangwei', name: '张伟', phone: '13800000002',
      dept: '青松林场', area: '青松林场', status: '正常', roles: '值班员' },
    { id: 'U003', account: 'liqiang', name: '李强', phone: '13800000003',
      dept: '青松林场', area: '青松林场', status: '正常', roles: '处置人员' },
    { id: 'U004', account: 'wangfang', name: '王芳', phone: '13800000004',
      dept: '白桦林场', area: '白桦林场', status: '正常', roles: '复核人' },
    { id: 'U005', account: 'zhaomin', name: '赵敏', phone: '13800000005',
      dept: '红石林场', area: '红石林场', status: '停用', roles: '值班员' },
  ];

  const roles = [
    { name: '管理员', dataScope: '全部', menus: '全部菜单', status: '启用' },
    { name: '值班员', dataScope: '本区域', menus: '监测指挥, 设备管理', status: '启用' },
    { name: '调度员', dataScope: '本区域', menus: '工单处置', status: '启用' },
    { name: '处置人员', dataScope: '仅本人', menus: '我的工单', status: '启用' },
    { name: '复核人', dataScope: '本区域', menus: '工单处置', status: '启用' },
  ];

  const dicts = [
    { type: 'fire_alarm_level', label: '紧急', value: '1', sort: 1, status: '启用' },
    { type: 'fire_alarm_level', label: '重要', value: '2', sort: 2, status: '启用' },
    { type: 'fire_alarm_level', label: '一般', value: '3', sort: 3, status: '启用' },
    { type: 'fire_wo_type', label: '火情处置', value: 'FIRE', sort: 1, status: '启用' },
    { type: 'fire_wo_type', label: '设备异常', value: 'DEV_WARN', sort: 2, status: '启用' },
    { type: 'fire_wo_type', label: '节点异常', value: 'NODE_WARN', sort: 3, status: '启用' },
  ];

  const frames = [
    { id: 'FR0001', device: '青松东-01 瞭望塔', time: minutesAgo(2), size: '1920×1080',
      reuse: false, from: '', path: '/data/frames/20261119/frame_001.jpg' },
    { id: 'FR0002', device: '青松东-01 瞭望塔', time: minutesAgo(6), size: '1920×1080',
      reuse: true, from: 'FR0001', path: '/data/frames/20261119/frame_002.jpg' },
    { id: 'FR0003', device: '白桦全域-01 枪机', time: minutesAgo(3), size: '1280×720',
      reuse: false, from: '', path: '/data/frames/20261119/frame_003.jpg' },
    { id: 'FR0004', device: '红石重点-01 枪机', time: minutesAgo(9), size: '1920×1080',
      reuse: false, from: '', path: '/data/frames/20261119/frame_004.jpg' },
  ];

  const failures = [
    { device: '青松西-01 枪机', time: minutesAgo(8), reason: '网络不通', cost: 10002,
      continuous: 7, node: '采集节点-01' },
    { device: '白桦全域-02 球机', time: minutesAgo(65), reason: '设备离线', cost: 10001,
      continuous: 12, node: '采集节点-02' },
    { device: '青松西-01 枪机', time: minutesAgo(12), reason: '超时', cost: 15000,
      continuous: 6, node: '采集节点-01' },
    { device: '青松东-02 球机', time: minutesAgo(30), reason: '地址失效', cost: 3004,
      continuous: 1, node: '采集节点-02' },
  ];

  return {
    version: 3,
    currentUser: null,
    areas: AREAS,
    devices,
    groups,
    policies,
    strategies,
    alarms,
    workOrders,
    alarmRules,
    schedules,
    nodes, topics, queues, pipes, algos, aiResults, aiLogs,
    notices, notifyChannels, opsLogs, users, roles, dicts, frames, failures,
    seq: { alarm: 3, wo: 2, device: 6, group: 4 },
  };
}

/* ---------- 数据库 ---------- */
const DB = {
  data: null,

  load() {
    const raw = localStorage.getItem(DB_KEY);
    if (raw) {
      try {
        this.data = JSON.parse(raw);
        this.patchLegacy();
        return this.data;
      } catch (e) {
        console.warn('数据解析失败，重建演示数据', e);
      }
    }
    this.data = seed();
    this.save();
    return this.data;
  },

  save() {
    localStorage.setItem(DB_KEY, JSON.stringify(this.data));
  },

  /**
   * 兼容老版本缓存：早期算法只存了名称/版本/场景/超时，
   * 没有接口登记字段，直接打开「修改算法」会满屏必填红字。
   * 这里一次性补上演示默认值，让原型在任何浏览器缓存下都能正常演示。
   */
  patchLegacy() {
    (this.data.algos || []).forEach((a, i) => {
      if (!a.platform) a.platform = 'tele';
      if (!a.apiUrl) a.apiUrl = 'https://ai-xh.example.com/open/v1/algo';
      if (!a.region) a.region = 'BJ';
      if (a.retryTimes == null) a.retryTimes = 2;
      if (a.platform === 'tele' && !a.deviceUuid) a.deviceUuid = 'UUID-DEMO-' + String(i + 1).padStart(4, '0');
      if (!a.status) a.status = '停用';
    });
  },

  reset() {
    localStorage.removeItem(DB_KEY);
    this.data = seed();
    this.save();
  },

  /* 通用查询 */
  all(key) {
    return this.data[key] || [];
  },

  find(key, id) {
    return (this.data[key] || []).find(x => x.id === id);
  },

  add(key, obj) {
    this.data[key].unshift(obj);
    this.save();
    return obj;
  },

  update(key, id, patch) {
    const item = this.find(key, id);
    if (item) {
      Object.assign(item, patch);
      this.save();
    }
    return item;
  },

  remove(key, id) {
    this.data[key] = this.data[key].filter(x => x.id !== id);
    this.save();
  },

  nextAlarmId() {
    const d = today().replace(/-/g, '');
    const n = String(++this.data.seq.alarm).padStart(3, '0');
    this.save();
    return `AL${d}${n}`;
  },

  nextWoId() {
    const d = today().replace(/-/g, '');
    const n = String(++this.data.seq.wo).padStart(3, '0');
    this.save();
    return `WO${d}${n}`;
  },

  nextDeviceId() {
    this.data.seq.device++;
    this.save();
    return 'D' + String(this.data.seq.device).padStart(3, '0');
  },

  nextGroupId() {
    this.data.seq.group++;
    this.save();
    return 'G' + String(this.data.seq.group).padStart(3, '0');
  },

  /* 关联查询 */
  areaName(id) {
    const a = this.find('areas', id);
    return a ? a.name : '—';
  },
  deviceName(id) {
    const d = this.find('devices', id);
    return d ? d.name : '—';
  },
  deviceCode(id) {
    const d = this.find('devices', id);
    return d ? d.code : '—';
  },
  groupNames(ids) {
    if (!ids || !ids.length) return '—';
    return ids.map(id => {
      const g = this.find('groups', id);
      return g ? g.name : id;
    }).join('、');
  },

  /* 设备所属分组名（设备与分组多对一，取第一个即为归属分组） */
  deviceGroups(deviceId) {
    const d = this.find('devices', deviceId);
    if (!d || !d.groupIds || !d.groupIds.length) return '—';
    const g = this.find('groups', d.groupIds[0]);
    return g ? g.name : '—';
  },

  /* 设备归属分组对象（告警确认后按它派发工单） */
  deviceGroup(deviceId) {
    const d = this.find('devices', deviceId);
    if (!d || !d.groupIds || !d.groupIds.length) return null;
    return this.find('groups', d.groupIds[0]) || null;
  },

  /* 设备归属分组的负责人，用于告警确认后自动派发工单 */
  deviceOwner(deviceId) {
    const g = this.deviceGroup(deviceId);
    if (!g) return { name: '', account: '', phone: '', group: null };
    return { name: g.owner || '', account: g.ownerAccount || '',
             phone: g.ownerPhone || '', group: g };
  },
  /* ==================== 算法与识别结果 ==================== */

  /* 可选的算法列表：只取启用状态的算法（停用算法不能再新配规则） */
  enabledAlgos() {
    return this.all('algos').filter(a => a.status === '启用');
  },

  /* 指定算法下的识别结果：默认只取启用的，includeDisabled 用于编辑存量规则时回显 */
  resultsOfAlgo(algoName, includeDisabled) {
    if (!algoName) return [];
    return this.all('aiResults').filter(r =>
      r.algo === algoName && (includeDisabled || r.status === '启用'));
  },

  /* 按「算法 + 结果编码」取结果名称，告警规则列表展示用 */
  resultName(algoName, resultCode) {
    if (!algoName || !resultCode) return '—';
    const r = this.all('aiResults').find(x =>
      x.algo === algoName && x.code === resultCode);
    return r ? r.name : resultCode;
  },

  /* ==================== 告警规则与识别结果的唯一占用 ====================
   * 业务前提：同一「算法 + 识别结果」只能被一条告警规则占用。
   * 抽帧拿到识别结果后，用 algo+code 就能唯一定位到规则，不需要再按设备分组区分。
   * 所以 结果编码本身不要求全局唯一（不同算法下可以都叫 fire），
   * 但「算法 + 结果码」这个组合必须唯一。
   */

  /* 找出占用了该「算法 + 结果」的规则，excludeId 用于编辑时排除自己 */
  ruleOfResult(algoName, resultCode, excludeId) {
    if (!algoName || !resultCode) return null;
    return this.all('alarmRules').find(r =>
      r.algo === algoName
      && r.alarmType === resultCode
      && (!excludeId || r.id !== excludeId)) || null;
  },

  /* 该结果是否已被别的规则占用 */
  isResultTaken(algoName, resultCode, excludeId) {
    return !!this.ruleOfResult(algoName, resultCode, excludeId);
  },

  /* 该结果占用者的规则名称（列表里标注用），未被占用返回 '' */
  takenByRuleName(algoName, resultCode, excludeId) {
    const r = this.ruleOfResult(algoName, resultCode, excludeId);
    return r ? r.name : '';
  },

  /* 新增/编辑规则时可选的结果：排除已被其他规则占用的「算法+结果」 */
  availableResults(algoName, excludeId) {
    return this.resultsOfAlgo(algoName, false).filter(r =>
      !this.isResultTaken(algoName, r.code, excludeId));
  },

  /* 算法是否还有可选的结果（全被占用时前端要提示换算法） */
  hasAvailableResults(algoName, excludeId) {
    return this.availableResults(algoName, excludeId).length > 0;
  },

  strategyName(id) {
    const s = this.find('strategies', id);
    if (!s) return '—';
    return s.groupNames ? s.id + ' · ' + s.groupNames : s.id;
  },

  /* 某设备分组被哪条策略覆盖（策略可覆盖多个分组，一条分组只归一条策略） */
  strategyOfGroup(groupId) {
    return this.data.strategies.find(s => (s.groupIds || []).includes(groupId)) || null;
  },

  /* 设备最终生效策略：只按设备所属分组匹配 */
  effectiveStrategy(deviceId) {
    const dev = this.find('devices', deviceId);
    if (!dev) return { strategy: null, source: '—' };
    for (const gid of (dev.groupIds || [])) {
      const st = this.strategyOfGroup(gid);
      if (st) return { strategy: st, source: '分组策略' };
    }
    return { strategy: null, source: '未配置' };
  },
};
