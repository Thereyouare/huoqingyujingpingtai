// 火情预警平台 - 截图用 Mock 后端服务
// 用途：后端不可达时，为 plus-ui 前端提供完整的模拟 API 数据，使各业务页面能真实渲染并截图。
// 启动：node .doc/mock-server.js   （默认端口 5500，与 vite proxy 目标一致）

const http = require('http')

const PORT = Number(process.env.MOCK_PORT || 5500)

/** 统一响应包装（RuoYi 风格：code/msg/data） */
const ok = (data) => ({ code: 200, msg: '操作成功', data })

/** 分页响应构造 */
const page = (records, total) => ({
  records,
  total: total ?? records.length,
  pages: 1,
  current: 1,
  size: records.length || 10,
  last: true
})

// ============================================================
// 基础数据
// ============================================================

/** 平台区域 */
const REGIONS = [
  '1号楼生产车间',
  '2号楼仓储中心',
  '3号楼配电房',
  '4号楼员工宿舍',
  '5号楼办公楼',
  '厂区东门',
  '厂区西门',
  '危化品仓库'
]

/** 视频通道（摄像头） */
const CHANNELS = [
  { id: 'CH001', code: 'CAM-A-001', name: '1号楼车间西侧通道', region: '1号楼生产车间' },
  { id: 'CH002', code: 'CAM-A-002', name: '1号楼车间东侧通道', region: '1号楼生产车间' },
  { id: 'CH003', code: 'CAM-A-003', name: '1号楼车间中部通道', region: '1号楼生产车间' },
  { id: 'CH004', code: 'CAM-B-001', name: '2号楼仓储北侧通道', region: '2号楼仓储中心' },
  { id: 'CH005', code: 'CAM-B-002', name: '2号楼仓储东侧通道', region: '2号楼仓储中心' },
  { id: 'CH006', code: 'CAM-B-003', name: '2号楼仓储南侧通道', region: '2号楼仓储中心' },
  { id: 'CH007', code: 'CAM-C-001', name: '3号楼配电房通道', region: '3号楼配电房' },
  { id: 'CH008', code: 'CAM-D-001', name: '4号楼宿舍入口通道', region: '4号楼员工宿舍' },
  { id: 'CH009', code: 'CAM-D-002', name: '4号楼宿舍南侧通道', region: '4号楼员工宿舍' },
  { id: 'CH010', code: 'CAM-E-001', name: '5号楼办公大厅通道', region: '5号楼办公楼' },
  { id: 'CH011', code: 'CAM-F-001', name: '厂区东门出入口', region: '厂区东门' },
  { id: 'CH012', code: 'CAM-G-001', name: '危化品仓库外围通道', region: '危化品仓库' }
]

const ALARM_TYPES = ['火焰识别', '烟雾识别', '温度异常']

/** 构造告警记录 */
const buildTickets = (count = 14) => {
  const levels = ['3', '2', '2', '1', '3', '1', '2', '0', '1', '2', '3', '1', '2', '0']
  const statuses = ['0', '0', '1', '2', '3', '4', '1', '0', '3', '2', '0', '4', '1', '3']
  const list = []
  for (let i = 0; i < count; i++) {
    const ch = CHANNELS[i % CHANNELS.length]
    const day = String(4 - Math.floor(i / 4)).padStart(2, '0')
    const hh = String(8 + (i % 12)).padStart(2, '0')
    const mm = String((i * 7) % 60).padStart(2, '0')
    const status = statuses[i % statuses.length]
    list.push({
      id: 2097156991920181249 + i,
      ticketNo: `HJ${day}${String(1000 + i)}`,
      channelId: ch.id,
      channelCode: ch.code,
      channelName: ch.name,
      regionName: ch.region,
      alarmTime: `2026-11-${day} ${hh}:${mm}:${String((i * 13) % 60).padStart(2, '0')}`,
      alarmType: ALARM_TYPES[i % ALARM_TYPES.length],
      imageUrl: '',
      bbox: '',
      aiConfidence: Number((0.72 + (i % 8) * 0.03).toFixed(4)),
      aiResponse: 'AI模型已识别到疑似火情特征，建议人工复核确认',
      level: levels[i % levels.length],
      status,
      auditUserId: status === '0' ? '' : 1,
      auditUserName: status === '0' ? '' : '张海燕',
      auditTime: status === '0' ? '' : `2026-11-${day} ${String(Number(hh) + 1).padStart(2, '0')}:${mm}:00`,
      auditOpinion: status === '1' ? '经复核确认为真实火情，已启动处置流程' : status === '2' ? '现场为蒸汽干扰，判定为误报' : '',
      falseReason: status === '2' ? '蒸汽干扰' : '',
      workOrderId: status === '3' || status === '4' ? 3097156991920181249 + i : '',
      assigneeUserId: status === '3' || status === '4' ? 3 : '',
      assigneeUserName: status === '3' || status === '4' ? '李国强' : '',
      assignTime: status === '3' || status === '4' ? `2026-11-${day} ${String(Number(hh) + 1).padStart(2, '0')}:${mm}:00` : '',
      closeTime: status === '4' ? `2026-11-${day} ${String(Number(hh) + 2).padStart(2, '0')}:${mm}:00` : '',
      routeAreaName: status === '0' ? '仓储中心值班区' : '',
      routeUserName: status === '0' ? '王守业' : '',
      routeTime: status === '0' ? `2026-11-${day} ${hh}:${mm}:00` : '',
      poolFlag: i === 7 ? 1 : 0,
      claimUserName: '',
      claimTime: '',
      createTime: `2026-11-${day} ${hh}:${mm}:00`,
      updateTime: `2026-11-${day} ${String(Number(hh) + 1).padStart(2, '0')}:${mm}:00`
    })
  }
  return list
}

const TICKETS = buildTickets()

/** 构造工单记录 */
const buildOrders = (count = 10) => {
  const list = []
  for (let i = 0; i < count; i++) {
    const ch = CHANNELS[(i + 3) % CHANNELS.length]
    const status = ['0', '1', '2', '2', '3', '1', '0', '2', '3', '1'][i % 10]
    list.push({
      id: 3097156991920181249 + i,
      orderNo: `GD2026110${100 + i}`,
      alarmTicketId: 2097156991920181249 + i,
      alarmNo: `HJ04${1000 + i}`,
      imageUrl: '',
      alarmTime: `2026-11-0${4 - (i % 3)} ${8 + (i % 10)}:2${i % 10}:00`,
      alarmType: ALARM_TYPES[i % ALARM_TYPES.length],
      channelId: ch.id,
      channelCode: ch.code,
      channelName: ch.name,
      regionName: ch.region,
      level: ['3', '2', '1', '2', '3', '1', '2', '0', '1', '2'][i % 10],
      status,
      assigneeUserId: status === '0' ? '' : 3,
      assigneeUserName: status === '0' ? '' : ['李国强', '赵明', '孙磊'][i % 3],
      dispatchUserName: '张海燕',
      dispatchTime: `2026-11-0${4 - (i % 3)} ${9 + (i % 10)}:1${i % 10}:00`,
      dispatchRemark: '请立即前往现场核实并处置，注意自身安全',
      deadline: `2026-11-0${4 - (i % 3)} ${10 + (i % 10)}:00`,
      acceptTime: status === '0' ? '' : `2026-11-0${4 - (i % 3)} ${9 + (i % 10)}:3${i % 10}:00`,
      finishTime: status === '2' || status === '3' ? `2026-11-0${4 - (i % 3)} ${10 + (i % 10)}:4${i % 10}:00` : '',
      closeUserName: status === '3' ? '张海燕' : '',
      closeTime: status === '3' ? `2026-11-0${4 - (i % 3)} ${11 + (i % 10)}:0${i % 10}:00` : '',
      createTime: `2026-11-0${4 - (i % 3)} ${9 + (i % 10)}:1${i % 10}:00`
    })
  }
  return list
}

const ORDERS = buildOrders()

/** 设备列表 */
const DEVICES = CHANNELS.map((ch, i) => ({
  id: 1001 + i,
  memberKey: 'TK0001',
  deviceId: ch.code,
  deviceName: ch.name,
  deviceType: i % 4 === 0 ? 5 : 0,
  protocol: i % 3 === 0 ? 2 : 1,
  onlineStatus: i === 8 ? 0 : 1,
  deviceStatus: i === 11 ? 0 : 1,
  areaCode: '330106',
  address: ch.region + '（' + ch.name + '）',
  longitude: 120.12 + i * 0.002,
  latitude: 30.25 + i * 0.0015,
  deviceModel: i % 4 === 0 ? 'TYIPC-720P' : 'DS-2CD3T46',
  factoryCode: 'F00' + (i + 1),
  factoryName: i % 4 === 0 ? '天翼看家' : '海康威视',
  groupNames: i % 2 === 0 ? '重点区域组' : '常规区域组',
  createTime: `2026-08-0${(i % 9) + 1} 09:00:00`,
  updateTime: `2026-11-0${(i % 9) + 1} 10:30:00`,
  remark: i % 4 === 0 ? '支持AI烟火识别' : ''
}))

/** 值班区域（按 DutyAreaVo 契约：areaStatus/groupCount/deviceCount/cameraCount/groupIds） */
const DUTY_AREAS = [
  { id: 501, areaName: '仓储中心值班区', areaStatus: 1, groupCount: 1, deviceCount: 4, cameraCount: 4, groupIds: [2301], groupNames: ['重点区域组'], createTime: '2026-08-01 09:00:00', updateTime: '2026-10-20 14:00:00', remark: '覆盖2号楼仓储中心' },
  { id: 502, areaName: '生产车间值班区', areaStatus: 1, groupCount: 1, deviceCount: 3, cameraCount: 3, groupIds: [2302], groupNames: ['常规区域组'], createTime: '2026-08-01 09:00:00', updateTime: '2026-10-20 14:00:00', remark: '覆盖1号楼生产车间' },
  { id: 503, areaName: '生活区值班区', areaStatus: 1, groupCount: 1, deviceCount: 3, cameraCount: 3, groupIds: [2302], groupNames: ['常规区域组'], createTime: '2026-08-01 09:00:00', updateTime: '2026-10-20 14:00:00', remark: '覆盖4号楼宿舍及5号楼办公楼' },
  { id: 504, areaName: '动力区值班区', areaStatus: 0, groupCount: 2, deviceCount: 2, cameraCount: 2, groupIds: [2301, 2303], groupNames: ['重点区域组', '离线设备组'], createTime: '2026-08-01 09:00:00', updateTime: '2026-10-20 14:00:00', remark: '覆盖3号楼配电房与危化品仓库（已停用）' }
]

/** 班次（按 DutyShiftVo 契约：startTime/endTime/crossDay/sortOrder） */
const DUTY_SHIFTS = [
  { id: 601, shiftName: '早班', startTime: '08:00', endTime: '16:00', crossDay: 0, sortOrder: 1, createTime: '2026-08-01 09:00:00', remark: '白班值守' },
  { id: 602, shiftName: '中班', startTime: '16:00', endTime: '00:00', crossDay: 1, sortOrder: 2, createTime: '2026-08-01 09:00:00', remark: '中班值守' },
  { id: 603, shiftName: '夜班', startTime: '00:00', endTime: '08:00', crossDay: 1, sortOrder: 3, createTime: '2026-08-01 09:00:00', remark: '夜班值守' }
]

/** 值班人员 */
const DUTY_USERS = ['王守业', '陈志明', '周海涛', '吴建平', '郑晓东', '孙磊', '赵明', '李国强']

/** 排班表 */
const DUTY_SCHEDULES = []
for (let d = 1; d <= 14; d++) {
  DUTY_AREAS.forEach((area, ai) => {
    const shift = DUTY_SHIFTS[(d + ai) % 3]
    const p = DUTY_USERS[(d + ai * 2) % DUTY_USERS.length]
    const b = DUTY_USERS[(d + ai * 2 + 3) % DUTY_USERS.length]
    DUTY_SCHEDULES.push({
      id: 7000 + d * 10 + ai,
      areaId: area.id,
      areaName: area.areaName,
      shiftId: shift.id,
      shiftName: shift.shiftName,
      startTime: shift.startTime,
      endTime: shift.endTime,
      crossDay: shift.crossDay,
      dutyDate: `2026-11-${String(d).padStart(2, '0')}`,
      primaryUserId: 100 + ((d + ai) % DUTY_USERS.length),
      primaryUserName: p,
      backupUserId: 200 + ((d + ai) % DUTY_USERS.length),
      backupUserName: b
    })
  })
}

/** 值班记录（按 DutyRecordVo 契约：confirmedCount/falseCount/avgResponseMinutes/handoverCount） */
const DUTY_RECORDS = DUTY_SCHEDULES.slice(0, 10).map((s, i) => ({
  scheduleId: s.id,
  areaId: s.areaId,
  areaName: s.areaName,
  dutyDate: s.dutyDate,
  shiftId: s.shiftId,
  shiftName: s.shiftName,
  startTime: s.startTime,
  endTime: s.endTime,
  crossDay: s.crossDay,
  primaryUserName: s.primaryUserName,
  backupUserName: s.backupUserName,
  confirmedCount: i % 5,
  falseCount: i % 3,
  avgResponseMinutes: 4.5 + (i % 6),
  handoverCount: 1,
  handovers: [
    {
      id: 8000 + i,
      scheduleId: s.id,
      areaName: s.areaName,
      dutyDate: s.dutyDate,
      shiftName: s.shiftName,
      fromUserName: s.primaryUserName,
      handoverRemark: '设备运行正常，值班期间无未处理告警，已完成交接',
      createTime: `${s.dutyDate} ${s.startTime}:00`
    }
  ]
}))

/** AI 接口配置（按 AiConfigVo 契约：platform/appId/appKey/region/deviceUuid） */
const AI_CONFIGS = [
  { id: 901, configName: '生产环境-烟火识别', platform: 'custom', apiUrl: 'https://ai.fire-alarm.com/v1/detect', appId: 'ai_prod_2026001', appKey: '******', region: 'cn-hangzhou', deviceUuid: 'DEV-PROD-001', timeout: 30000, retryTimes: 3, status: '1', remark: '生产环境主链路配置', createTime: '2026-09-12 10:20:00', updateTime: '2026-10-18 09:12:00' },
  { id: 902, configName: '测试环境-烟火识别', platform: 'custom', apiUrl: 'https://test-ai.fire-alarm.com/v1/detect', appId: 'ai_test_2026002', appKey: '******', region: 'cn-hangzhou', deviceUuid: 'DEV-TEST-002', timeout: 20000, retryTimes: 2, status: '0', remark: '测试环境配置', createTime: '2026-09-12 10:25:00', updateTime: '2026-10-18 09:15:00' },
  { id: 903, configName: '备用厂商-视频结构化', platform: 'other', apiUrl: 'https://api.vendor-b.cn/ai/fire', appId: 'ai_backup_2026003', appKey: '******', region: 'cn-shanghai', deviceUuid: 'DEV-BAK-003', timeout: 45000, retryTimes: 1, status: '1', remark: '备用链路，主链路故障时切换', createTime: '2026-09-20 14:00:00', updateTime: '2026-10-22 16:40:00' }
]

/** AI 调用日志（按 AiCallLogVo 契约：taskId/hasAlarm/alarmType/httpStatus/costTime） */
const AI_CALL_LOGS = Array.from({ length: 16 }, (_, i) => {
  const ch = CHANNELS[i % CHANNELS.length]
  const success = i % 7 !== 3
  const hasAlarm = success && i % 3 === 0
  return {
    id: 9100 + i,
    channelId: 1001 + (i % CHANNELS.length),
    channelName: ch.name,
    taskId: `TASK-20261104-${String(1000 + i)}`,
    requestData: JSON.stringify({ deviceCode: ch.code, quality: 'HD', frameId: 'FR-' + (1000 + i) }),
    responseData: success ? JSON.stringify({ hasAlarm, alarmType: hasAlarm ? (i % 2 === 0 ? 'fire_alarm' : 'smoke_alarm') : '', confidence: 0.8 + (i % 5) * 0.03, bbox: [] }) : '',
    httpStatus: success ? 200 : 504,
    hasAlarm: hasAlarm ? 'Y' : 'N',
    alarmType: hasAlarm ? (i % 2 === 0 ? 'fire_alarm' : 'smoke_alarm') : '',
    confidence: hasAlarm ? Number((0.8 + (i % 5) * 0.03).toFixed(4)) : 0,
    bbox: '',
    success: success ? 'Y' : 'N',
    costTime: 800 + i * 137,
    retryCount: success ? 0 : 2,
    errorMsg: success ? '' : 'AI接口调用超时（timeout 30000ms）',
    createTime: `2026-11-04 ${String(9 + Math.floor(i / 4)).padStart(2, '0')}:${String((i * 11) % 60).padStart(2, '0')}:${String((i * 17) % 60).padStart(2, '0')}`
  }
})

/** 告警规则（按 AlarmRuleVo 契约：channelScope/alarmType/level/dedupWindowMinutes/minConfidence） */
const ALARM_RULES = [
  { id: 1201, ruleName: '火焰识别高级告警', channelScope: 'all', alarmType: 'fire_alarm', level: '3', dedupWindowMinutes: 10, minConfidence: 0.85, status: '1', remark: '识别到火焰且置信度高于85%，10分钟内去重', createTime: '2026-09-05 10:00:00', updateTime: '2026-10-30 11:20:00' },
  { id: 1202, ruleName: '烟雾识别重要告警', channelScope: 'all', alarmType: 'smoke_alarm', level: '2', dedupWindowMinutes: 15, minConfidence: 0.75, status: '1', remark: '识别到烟雾且置信度高于75%，15分钟内去重', createTime: '2026-09-05 10:05:00', updateTime: '2026-10-30 11:22:00' },
  { id: 1203, ruleName: '温度异常一般告警', channelScope: 'group:重点区域组', alarmType: 'temp_alarm', level: '1', dedupWindowMinutes: 30, minConfidence: 0.6, status: '1', remark: '温度异常提示级告警，作用于重点区域组', createTime: '2026-09-05 10:08:00', updateTime: '2026-10-30 11:25:00' },
  { id: 1204, ruleName: '夜间免打扰规则', channelScope: 'all', alarmType: 'smoke_alarm', level: '0', dedupWindowMinutes: 60, minConfidence: 0.5, status: '0', remark: '23:00-06:00仅记录不推送', createTime: '2026-09-08 09:30:00', updateTime: '2026-10-30 11:30:00' },
  { id: 1205, ruleName: '危化品仓库重点告警', channelScope: 'region:危化品仓库', alarmType: 'fire_alarm', level: '3', dedupWindowMinutes: 5, minConfidence: 0.9, status: '1', remark: '危化品仓库区域升级监控', createTime: '2026-09-15 15:40:00', updateTime: '2026-11-01 08:50:00' }
]

/** 通知渠道（按 NotifyChannelVo 契约：channelType/channelStatus/apiConfig/testStatus） */
const NOTIFY_CHANNELS = [
  { id: 1301, channelName: '站内通知', channelType: 'in_site', channelStatus: 1, apiConfig: JSON.stringify({ targetRole: '全部值班人员' }), testStatus: 1, testTime: '2026-11-04 09:12:00', testMessage: '连通性正常', createTime: '2026-09-10 09:00:00', remark: '平台内消息中心推送' },
  { id: 1302, channelName: '值班人员短信', channelType: 'sms', channelStatus: 1, apiConfig: JSON.stringify({ signName: '火情预警平台', templateCode: 'SMS_2026_FIRE' }), testStatus: 1, testTime: '2026-11-03 18:40:00', testMessage: '发送成功', createTime: '2026-09-10 09:05:00', remark: '告警通知值班负责人' },
  { id: 1303, channelName: '一键告警联动', channelType: 'one_click', channelStatus: 1, apiConfig: JSON.stringify({ deviceSerial: 'ALARM-001', duration: 30 }), testStatus: 0, testTime: '2026-11-02 14:05:00', testMessage: '设备无响应', createTime: '2026-09-10 09:08:00', remark: '联动厂区一键告警按钮' },
  { id: 1304, channelName: '值班对讲机', channelType: 'intercom', channelStatus: 1, apiConfig: JSON.stringify({ groupNo: 'CH-01', channelNo: 8 }), testStatus: 1, testTime: '2026-11-01 10:22:00', testMessage: '对讲通道正常', createTime: '2026-09-12 11:20:00', remark: '园区对讲机集群广播' },
  { id: 1305, channelName: '外呼语音通知', channelType: 'voice', channelStatus: 0, apiConfig: JSON.stringify({ voiceCode: 'VOICE_FIRE_01' }), testStatus: null, testTime: '', testMessage: '', createTime: '2026-09-12 11:25:00', remark: '外呼值班负责人（暂未启用）' }
]

/** 通知规则（按 NotifyRuleVo 契约：alarmLevels/channelIds/receivers/dedupMinutes/ruleStatus） */
const NOTIFY_RULES = [
  { id: 1401, ruleName: '紧急火情即时通知', alarmLevels: '3', channelIds: '1301,1302,1303,1304', receivers: JSON.stringify({ roleKeys: ['admin', 'duty_manager'], deptIds: [103] }), dedupMinutes: 0, ruleStatus: 1, remark: '紧急级别火情立即全渠道通知', createTime: '2026-09-12 13:00:00', updateTime: '2026-10-28 09:30:00' },
  { id: 1402, ruleName: '重要告警值班通知', alarmLevels: '2', channelIds: '1301,1302', receivers: JSON.stringify({ roleKeys: ['duty_manager'] }), dedupMinutes: 10, ruleStatus: 1, remark: '重要告警10分钟内去重', createTime: '2026-09-12 13:05:00', updateTime: '2026-10-28 09:32:00' },
  { id: 1403, ruleName: '一般告警记录留存', alarmLevels: '1,0', channelIds: '1301', receivers: JSON.stringify({ roleKeys: ['admin'] }), dedupMinutes: 30, ruleStatus: 1, remark: '一般及提示级仅推送站内通知', createTime: '2026-09-12 13:10:00', updateTime: '2026-10-28 09:35:00' },
  { id: 1404, ruleName: '夜间值守提醒', alarmLevels: '2,3', channelIds: '1302', receivers: JSON.stringify({ userIds: [3, 4] }), dedupMinutes: 60, ruleStatus: 0, remark: '夜间仅通知指定值班人员（已停用）', createTime: '2026-09-15 08:00:00', updateTime: '2026-10-28 09:40:00' }
]

/** 通知记录（按 NotifyRecordVo 契约） */
const NOTIFY_RECORDS = Array.from({ length: 15 }, (_, i) => {
  const ch = NOTIFY_CHANNELS[i % 4]
  const success = i % 6 !== 4
  return {
    id: 1500 + i,
    ruleId: NOTIFY_RULES[i % 3].id,
    ruleName: NOTIFY_RULES[i % 3].ruleName,
    channelId: ch.id,
    channelName: ch.channelName,
    channelType: ch.channelType,
    receiverName: ['王守业', '陈志明', '周海涛'][i % 3],
    receiverContact: '138****6666',
    content: '【火情预警】检测到火焰识别告警，请立即核实处置。',
    sendStatus: success ? 1 : 2,
    errorMsg: success ? '' : '设备无响应，发送失败',
    sendTime: `2026-11-04 ${String(9 + Math.floor(i / 5)).padStart(2, '0')}:${String((i * 9) % 60).padStart(2, '0')}:00`,
    createTime: `2026-11-04 ${String(9 + Math.floor(i / 5)).padStart(2, '0')}:${String((i * 9) % 60).padStart(2, '0')}:00`
  }
})

/** 对接日志类型（与 logTypeOptions 保持一致） */
const TREND_TYPES = ['video_sync', 'video_stream', 'ai_recognize', 'alarm_push', 'notify_send']

/** 集成日志（按 IntegrationLogVo 契约：logType/apiName/direction/respCode/costMs/success） */
const INTEGRATION_LOGS = Array.from({ length: 15 }, (_, i) => {
  const type = TREND_TYPES[i % TREND_TYPES.length]
  const typeMeta = {
    video_sync: { apiName: '设备状态同步接口', apiUrl: '/open/device/status/sync' },
    video_stream: { apiName: '视频取流接口', apiUrl: '/open/video/stream' },
    ai_recognize: { apiName: 'AI识别结果回调', apiUrl: '/open/ai/result/callback' },
    alarm_push: { apiName: '告警工单推送', apiUrl: '/open/alarm/ticket/push' },
    notify_send: { apiName: '通知消息下发', apiUrl: '/open/notify/send' }
  }[type]
  const success = i % 8 !== 5
  return {
    id: 1600 + i,
    logType: type,
    apiName: typeMeta.apiName,
    apiUrl: typeMeta.apiUrl,
    direction: i % 4 === 3 ? 'inbound' : 'outbound',
    reqSummary: JSON.stringify({ deviceCode: CHANNELS[i % CHANNELS.length].code, ts: 1798000000 + i }),
    respCode: success ? '200' : '503',
    respSummary: success ? JSON.stringify({ code: 200, data: 'success' }) : '',
    costMs: 120 + i * 45,
    success: success ? '1' : '0',
    failReason: success ? '' : '目标服务返回 503 Service Unavailable',
    bizKey: `CAM-${CHANNELS[i % CHANNELS.length].code}`,
    callTime: `2026-11-04 ${String(8 + Math.floor(i / 4)).padStart(2, '0')}:${String((i * 13) % 60).padStart(2, '0')}:${String((i * 7) % 60).padStart(2, '0')}`,
    createTime: `2026-11-04 ${String(8 + Math.floor(i / 4)).padStart(2, '0')}:${String((i * 13) % 60).padStart(2, '0')}:${String((i * 7) % 60).padStart(2, '0')}`
  }
})

/** 商城商品 */
const GOODS = Array.from({ length: 12 }, (_, i) => ({
  id: 1700 + i,
  goodsName: ['工业级烟感探测器', '火焰探测摄像头', '消防报警主机', '应急照明灯', '防爆轴流风机', '可燃气体探测器', '消防水压监测终端', '烟感电池组', '应急广播喇叭', '防火卷帘控制器', '热成像测温仪', '消防巡检终端'][i % 12],
  goodsCode: `SP2026${String(1000 + i)}`,
  categoryName: ['火灾探测设备', '火灾探测设备', '消防报警设备', '应急照明', '消防通风', '火灾探测设备', '消防监测', '消防耗材', '应急广播', '消防联动', '检测仪器', '消防巡检'][i % 12],
  price: (128 + i * 67.5).toFixed(2),
  stock: 50 + i * 13,
  salesCount: 20 + i * 7,
  status: i % 9 === 0 ? 0 : 1,
  unit: '台',
  spec: ['DT-SJ-100', 'DT-HZ-200', 'BJ-ZJ-300', 'YJ-ZD-120', 'FBM-400', 'RQ-DJ-150', 'JC-YJ-220', 'CL-DC-24', 'YJ-GB-60', 'FJ-JL-50', 'CR-CW-150', 'XJ-XJ-80'][i % 12],
  imageUrl: '',
  description: '符合 GB 26875 及国家消防产品认证要求，支持平台统一接入与管理。',
  createTime: `2026-09-0${(i % 9) + 1} 10:00:00`,
  updateTime: `2026-11-0${(i % 9) + 1} 15:00:00`,
  remark: '含三年质保与安装调试服务'
}))

/** 商城订单 */
const ORDERS_MALL = Array.from({ length: 10 }, (_, i) => ({
  id: 1800 + i,
  orderNo: `SP2026110${200 + i}`,
  goodsId: GOODS[i % GOODS.length].id,
  goodsName: GOODS[i % GOODS.length].goodsName,
  quantity: (i % 4) + 1,
  totalAmount: ((128 + i * 67.5) * ((i % 4) + 1)).toFixed(2),
  payAmount: ((128 + i * 67.5) * ((i % 4) + 1)).toFixed(2),
  orderStatus: ['0', '1', '2', '3', '1', '2', '0', '3', '2', '1'][i % 10],
  payMethod: ['微信支付', '支付宝', '对公转账'][i % 3],
  buyerName: ['杭州安泰消防有限公司', '宁波恒信机电', '温州启明科技', '绍兴华宇工程'][i % 4],
  contactPhone: '138****' + String(1000 + i * 37).slice(0, 4),
  deliveryAddress: ['杭州市滨江区江南大道 1188 号', '宁波市鄞州区天童南路 588 号', '温州市鹿城区车站大道 96 号', '绍兴市越城区人民路 210 号'][i % 4],
  createTime: `2026-11-0${(i % 9) + 1} 14:20:00`,
  updateTime: `2026-11-0${(i % 9) + 1} 16:40:00`
}))

/** 基础配置：平台 */
const PLATFORMS = [
  { id: 1901, platformName: '消防物联网平台', platformCode: 'FIRE_IOT', platformType: '1', apiUrl: 'https://api.fire-iot.com', appId: 'fy_20260001', appSecret: '****8f2a', status: 1, remark: '主接入平台', createTime: '2026-08-01 09:00:00', updateTime: '2026-10-10 10:00:00' },
  { id: 1902, platformName: '视频云平台', platformCode: 'VIDEO_CLOUD', platformType: '2', apiUrl: 'https://vcloud.fire-iot.com', appId: 'vc_20260002', appSecret: '****3c71', status: 1, remark: '视频流与取流服务', createTime: '2026-08-01 09:05:00', updateTime: '2026-10-10 10:02:00' },
  { id: 1903, platformName: 'AI算法平台', platformCode: 'AI_PLATFORM', platformType: '3', apiUrl: 'https://ai.fire-iot.com', appId: 'ai_20260003', appSecret: '****9d04', status: 1, remark: '烟火识别算法服务', createTime: '2026-08-01 09:08:00', updateTime: '2026-10-10 10:05:00' },
  { id: 1904, platformName: '短信服务平台', platformCode: 'SMS_PLATFORM', platformType: '4', apiUrl: 'https://sms.fire-iot.com', appId: 'sms_20260004', appSecret: '****5e18', status: 0, remark: '告警短信通知', createTime: '2026-08-01 09:10:00', updateTime: '2026-10-10 10:08:00' }
]

/** 支付配置 */
const PAYMENTS = [
  { id: 2001, payName: '微信支付', payCode: 'WECHAT', platformId: 1901, platformName: '消防物联网平台', appId: 'wx2026001', merchantId: '1900000101', signType: 'MD5', notifyUrl: 'https://api.fire-iot.com/mall/notify', refundNotifyUrl: 'https://api.fire-iot.com/mall/refund', status: 1, remark: '主支付方式', createTime: '2026-08-05 09:00:00', updateTime: '2026-10-12 11:00:00' },
  { id: 2002, payName: '支付宝', payCode: 'ALIPAY', platformId: 1901, platformName: '消防物联网平台', appId: '2026002xxxx', merchantId: '20881000002', signType: 'RSA2', notifyUrl: 'https://api.fire-iot.com/mall/notify', refundNotifyUrl: '', status: 1, remark: '备用支付方式', createTime: '2026-08-05 09:05:00', updateTime: '2026-10-12 11:02:00' },
  { id: 2003, payName: '对公转账', payCode: 'BANK', platformId: 1901, platformName: '消防物联网平台', appId: '', merchantId: '', signType: '', notifyUrl: '', refundNotifyUrl: '', status: 0, remark: '线下结算', createTime: '2026-08-05 09:10:00', updateTime: '2026-10-12 11:05:00' }
]

/** 广告配置 */
const ADS = [
  { id: 2101, adName: '首页轮播-消防宣传', position: '1', imageUrl: '', linkUrl: 'https://www.fire-safety.gov.cn', startTime: '2026-09-01 00:00:00', endTime: '2026-12-31 23:59:59', sortOrder: 1, status: 1, remark: '登录页与首页轮播', createTime: '2026-08-20 10:00:00', updateTime: '2026-10-01 09:00:00' },
  { id: 2102, adName: '大屏右栏公告位', position: '2', imageUrl: '', linkUrl: '', startTime: '2026-09-01 00:00:00', endTime: '2026-12-31 23:59:59', sortOrder: 2, status: 1, remark: '大屏公告区域', createTime: '2026-08-20 10:05:00', updateTime: '2026-10-01 09:05:00' },
  { id: 2103, adName: '安全培训入口', position: '3', imageUrl: '', linkUrl: 'https://training.fire-safety.gov.cn', startTime: '2026-10-01 00:00:00', endTime: '2027-06-30 23:59:59', sortOrder: 3, status: 0, remark: '已停用', createTime: '2026-08-20 10:10:00', updateTime: '2026-10-01 09:10:00' }
]

/** 账号绑定 */
const BINDS = [
  { id: 2201, userId: 1, userName: 'admin', platformType: '1', platformName: '消防物联网平台', openId: 'oid_fire_admin_001', unionId: 'uid_fire_001', accessToken: '****3c71', refreshToken: '****9d04', expiresIn: 7200, status: 1, bindTime: '2026-08-15 09:30:00', remark: '管理员账号绑定', createTime: '2026-08-15 09:30:00', updateTime: '2026-09-01 10:00:00' },
  { id: 2202, userId: 3, userName: '李国强', platformType: '2', platformName: '视频云平台', openId: 'oid_video_lgq_002', unionId: 'uid_video_002', accessToken: '****7ab2', refreshToken: '****1cd3', expiresIn: 7200, status: 1, bindTime: '2026-08-16 10:20:00', remark: '处置人员账号绑定', createTime: '2026-08-16 10:20:00', updateTime: '2026-09-01 10:05:00' }
]

/** 设备分组（按 DeviceGroupVo 契约：deviceCount/onlineCount/offlineCount/disabledCount） */
const DEVICE_GROUPS = [
  { id: 2301, groupName: '重点区域组', deviceCount: 6, onlineCount: 6, offlineCount: 0, disabledCount: 0, createTime: '2026-08-05 09:00:00', updateTime: '2026-10-15 14:00:00', remark: '仓储/配电/危化品等重点区域摄像头' },
  { id: 2302, groupName: '常规区域组', deviceCount: 6, onlineCount: 5, offlineCount: 1, disabledCount: 0, createTime: '2026-08-05 09:05:00', updateTime: '2026-10-15 14:05:00', remark: '生产车间、办公生活区摄像头' },
  { id: 2303, groupName: '离线设备组', deviceCount: 1, onlineCount: 0, offlineCount: 1, disabledCount: 0, createTime: '2026-09-10 11:00:00', updateTime: '2026-11-02 09:30:00', remark: '待排查离线设备' },
  { id: 2304, groupName: '已停用设备组', deviceCount: 1, onlineCount: 0, offlineCount: 0, disabledCount: 1, createTime: '2026-09-10 11:10:00', updateTime: '2026-11-02 09:35:00', remark: '已停用设备归档' }
]

/**
 * 抽帧记录（按 FrameGrabRecordVo 契约）
 * imageBase64 留空 —— 页面在无图片时显示占位块，符合真实无截图场景
 */
const FRAME_GRABS = Array.from({ length: 12 }, (_, i) => {
  const ch = CHANNELS[i % CHANNELS.length]
  const grabOk = i % 7 !== 5
  const aiOk = grabOk && i % 8 !== 4
  const hasAlarm = aiOk && i % 3 === 0
  return {
    id: 2400 + i,
    deviceCode: ch.code,
    streamUrl: `rtsp://vcloud.fire-iot.com/live/${ch.code}`,
    imageBase64: '',
    grabTime: `2026-11-04 ${String(9 + Math.floor(i / 4)).padStart(2, '0')}:${String((i * 11) % 60).padStart(2, '0')}:00`,
    success: grabOk ? 1 : 0,
    errorMessage: grabOk ? '' : '拉流超时（connect timeout 10000ms）',
    aiHasAlarm: hasAlarm ? 1 : 0,
    aiAlarmType: hasAlarm ? (i % 2 === 0 ? 'fire' : 'smoke') : '',
    aiConfidence: hasAlarm ? Number((0.82 + (i % 5) * 0.03).toFixed(4)) : 0,
    aiSuccess: aiOk ? 1 : 0,
    aiErrorMsg: aiOk ? '' : 'AI接口调用超时（timeout 30000ms）',
    aiRecognizeTime: aiOk ? `2026-11-04 ${String(9 + Math.floor(i / 4)).padStart(2, '0')}:${String((i * 11) % 60).padStart(2, '0')}:05` : '',
    createTime: `2026-11-04 ${String(9 + Math.floor(i / 4)).padStart(2, '0')}:${String((i * 11) % 60).padStart(2, '0')}:00`
  }
})

/** 抽帧通道健康（按 ChannelHealthVo 契约） */
const CHANNEL_HEALTH = CHANNELS.slice(0, 8).map((c, i) => ({
  id: 2700 + i,
  channelId: 1001 + i,
  channelCode: c.code,
  channelName: c.name,
  grabEnabled: i === 4 ? 0 : 1,
  intervalSeconds: 30 + i * 5,
  timeStart: '00:00',
  timeEnd: '23:59',
  runStatus: i === 5 ? 3 : i === 4 ? 2 : 1,
  lastGrabTime: i === 5 ? '' : `2026-11-04 14:${String(50 - i).padStart(2, '0')}:00`,
  lastResult: i === 5 ? '拉流超时，连续失败3次已自动暂停' : '正常',
  continuousFail: i === 5 ? 3 : 0,
  todayGrabCount: i === 5 ? 0 : 2880 + i * 12,
  todayGrabFail: i === 5 ? 12 : i * 2,
  todayAiCount: i === 5 ? 0 : 1860 + i * 9,
  todayAiFail: i === 5 ? 12 : i,
  todayAvgCostTime: 180 + i * 14
}))

/** 抽帧平台统计（按 PlatformStatRow 契约：platform/cnt/succCnt） */
const PLATFORM_STATS = [
  { platform: '视频云平台', cnt: 8640, succCnt: 8602 },
  { platform: '天翼看家', cnt: 4860, succCnt: 4855 },
  { platform: '本地直连', cnt: 2340, succCnt: 2340 }
]

/** 抽帧全局策略（按 FrameStrategyVo 契约，全局行 id=1） */
const GLOBAL_STRATEGY = {
  id: 1,
  strategyScope: 1,
  grabEnabled: 1,
  streamType: 'flv',
  intervalSeconds: 30,
  grabCount: 1,
  sessionMaxSeconds: 300,
  timeStart: '00:00',
  timeEnd: '23:59',
  imageWidth: 1920,
  imageHeight: 1080,
  imageQuality: 80,
  confidenceThreshold: 0.75,
  cooldownSeconds: 120,
  connectTimeout: 10000,
  readTimeout: 10000,
  retryCount: 3,
  retryBackoffSeconds: 30,
  maxContinuousFail: 3,
  aiMinIntervalSeconds: 10,
  aiConcurrency: 4,
  backoffThreshold: 3,
  backoffSeconds: 300,
  lastGrabTime: '2026-11-04 14:52:00',
  lastResult: '正常',
  continuousFail: 0,
  runStatus: 1
}

/** 抽帧通道策略（按 FrameStrategyVo 契约） */
const CHANNEL_STRATEGIES = CHANNELS.slice(0, 8).map((c, i) => ({
  id: 2700 + i,
  strategyScope: 2,
  channelId: 1001 + i,
  channelCode: c.code,
  channelName: c.name,
  memberKey: 'TK0001',
  streamType: 'flv',
  grabEnabled: i === 4 ? 0 : 1,
  intervalSeconds: i === 2 ? null : 30 + i * 5,
  grabCount: i === 2 ? null : 1,
  sessionMaxSeconds: i === 2 ? null : 300,
  timeStart: i === 2 ? null : '00:00',
  timeEnd: i === 2 ? null : '23:59',
  imageWidth: null,
  imageHeight: null,
  imageQuality: null,
  confidenceThreshold: null,
  cooldownSeconds: null,
  connectTimeout: null,
  readTimeout: null,
  retryCount: null,
  retryBackoffSeconds: null,
  maxContinuousFail: null,
  aiMinIntervalSeconds: null,
  aiConcurrency: null,
  backoffThreshold: null,
  backoffSeconds: null,
  lastGrabTime: i === 5 ? '' : `2026-11-04 14:${String(50 - i).padStart(2, '0')}:00`,
  lastResult: i === 5 ? '拉流超时' : '正常',
  continuousFail: i === 5 ? 3 : 0,
  runStatus: i === 5 ? 3 : i === 4 ? 2 : 1
}))

/** 集成监控统计（按 IntegrationTypeStatVo 契约：logType/total/successCount/healthStatus） */
const INTEGRATION_TYPE_STATS = [
  { logType: 'video_sync', total: 12480, successCount: 12402, avgCostMs: 145, lastCallTime: '2026-11-04 14:52:10', consecutiveFails: 0, healthStatus: 'normal' },
  { logType: 'video_stream', total: 54120, successCount: 53880, avgCostMs: 88, lastCallTime: '2026-11-04 14:53:36', consecutiveFails: 0, healthStatus: 'normal' },
  { logType: 'ai_recognize', total: 8630, successCount: 8601, avgCostMs: 210, lastCallTime: '2026-11-04 14:51:48', consecutiveFails: 0, healthStatus: 'normal' },
  { logType: 'alarm_push', total: 3260, successCount: 3215, avgCostMs: 320, lastCallTime: '2026-11-04 14:49:22', consecutiveFails: 4, healthStatus: 'abnormal' },
  { logType: 'notify_send', total: 980, successCount: 980, avgCostMs: 175, lastCallTime: '2026-11-04 13:20:05', consecutiveFails: 0, healthStatus: 'normal' }
]

/** 集成趋势（按 IntegrationTrendVo 契约：period/logType/total/successCount） */
const INTEGRATION_TREND = []
for (let i = 0; i < 7; i++) {
  const day = String(28 + i).padStart(2, '0')
  TREND_TYPES.forEach((type, ti) => {
    const base = [1780, 7720, 1230, 460, 140][ti]
    const total = base + i * Math.round(base * 0.08) + (ti * 13 + i * 7) % 60
    const failRate = type === 'alarm_push' ? 0.02 + i * 0.004 : 0.004
    const successCount = Math.round(total * (1 - failRate))
    INTEGRATION_TREND.push({
      period: `2026-10-${day}`,
      logType: type,
      total,
      successCount
    })
  })
}

/** 告警统计（工作台/首页） */
const ALARM_STATS = {
  todayTotal: 37,
  high: 8,
  medium: 15,
  low: 10,
  false: 4
}

/** 字典数据 */
const DICTS = {
  sys_enable_status: [
    { dictLabel: '正常', dictValue: '1', listClass: 'success', cssClass: '', status: '0' },
    { dictLabel: '停用', dictValue: '0', listClass: 'danger', cssClass: '', status: '0' }
  ],
  sys_boolean_flag: [
    { dictLabel: '是', dictValue: 'Y', listClass: 'primary', cssClass: '', status: '0' },
    { dictLabel: '否', dictValue: 'N', listClass: 'danger', cssClass: '', status: '0' }
  ],
  sys_platform_type: [
    { dictLabel: '物联网平台', dictValue: '1', listClass: 'primary', cssClass: '', status: '0' },
    { dictLabel: '视频云平台', dictValue: '2', listClass: 'success', cssClass: '', status: '0' },
    { dictLabel: 'AI算法平台', dictValue: '3', listClass: 'warning', cssClass: '', status: '0' },
    { dictLabel: '短信服务平台', dictValue: '4', listClass: 'info', cssClass: '', status: '0' }
  ],
  sys_payment_method: [
    { dictLabel: '微信支付', dictValue: '1', listClass: 'success', cssClass: '', status: '0' },
    { dictLabel: '支付宝', dictValue: '2', listClass: 'primary', cssClass: '', status: '0' },
    { dictLabel: '对公转账', dictValue: '3', listClass: 'info', cssClass: '', status: '0' }
  ],
  sys_order_status: [
    { dictLabel: '待支付', dictValue: '0', listClass: 'warning', cssClass: '', status: '0' },
    { dictLabel: '已支付', dictValue: '1', listClass: 'primary', cssClass: '', status: '0' },
    { dictLabel: '已发货', dictValue: '2', listClass: 'success', cssClass: '', status: '0' },
    { dictLabel: '已完成', dictValue: '3', listClass: 'success', cssClass: '', status: '0' }
  ],
  sys_user_gender: [
    { dictLabel: '男', dictValue: '0', listClass: 'primary', cssClass: '', status: '0' },
    { dictLabel: '女', dictValue: '1', listClass: 'warning', cssClass: '', status: '0' }
  ],
  sys_notice_type: [
    { dictLabel: '通知', dictValue: '1', listClass: 'primary', cssClass: '', status: '0' },
    { dictLabel: '公告', dictValue: '2', listClass: 'warning', cssClass: '', status: '0' }
  ],
  fire_alarm_type: [
    { dictLabel: '火焰识别', dictValue: 'fire_alarm', listClass: 'danger', cssClass: '', status: '0' },
    { dictLabel: '烟雾识别', dictValue: 'smoke_alarm', listClass: 'warning', cssClass: '', status: '0' },
    { dictLabel: '温度异常', dictValue: 'temp_alarm', listClass: 'info', cssClass: '', status: '0' }
  ],
  fire_ai_platform: [
    { dictLabel: '自建平台', dictValue: 'custom', listClass: 'primary', cssClass: '', status: '0' },
    { dictLabel: '第三方平台', dictValue: 'other', listClass: 'info', cssClass: '', status: '0' }
  ],
  workorder_alarm_level: [
    { dictLabel: '提示', dictValue: '0', listClass: 'info', cssClass: '', status: '0' },
    { dictLabel: '一般', dictValue: '1', listClass: 'primary', cssClass: '', status: '0' },
    { dictLabel: '重要', dictValue: '2', listClass: 'warning', cssClass: '', status: '0' },
    { dictLabel: '紧急', dictValue: '3', listClass: 'danger', cssClass: '', status: '0' }
  ],
  workorder_ticket_status: [
    { dictLabel: '待复核', dictValue: '0', listClass: 'warning', cssClass: '', status: '0' },
    { dictLabel: '已确认', dictValue: '1', listClass: 'primary', cssClass: '', status: '0' },
    { dictLabel: '误报', dictValue: '2', listClass: 'info', cssClass: '', status: '0' },
    { dictLabel: '已派单', dictValue: '3', listClass: 'success', cssClass: '', status: '0' },
    { dictLabel: '已关闭', dictValue: '4', listClass: 'info', cssClass: '', status: '0' }
  ],
  workorder_order_status: [
    { dictLabel: '待接单', dictValue: '0', listClass: 'warning', cssClass: '', status: '0' },
    { dictLabel: '处理中', dictValue: '1', listClass: 'primary', cssClass: '', status: '0' },
    { dictLabel: '已完成', dictValue: '2', listClass: 'success', cssClass: '', status: '0' },
    { dictLabel: '已关闭', dictValue: '3', listClass: 'info', cssClass: '', status: '0' }
  ],
  workorder_dispose_result: [
    { dictLabel: '已扑灭', dictValue: '1', listClass: 'success', cssClass: '', status: '0' },
    { dictLabel: '误报', dictValue: '2', listClass: 'info', cssClass: '', status: '0' },
    { dictLabel: '需支援', dictValue: '3', listClass: 'warning', cssClass: '', status: '0' },
    { dictLabel: '其他', dictValue: '4', listClass: 'primary', cssClass: '', status: '0' }
  ],
  workorder_false_reason: [
    { dictLabel: '蒸汽干扰', dictValue: '1', listClass: 'info', cssClass: '', status: '0' },
    { dictLabel: '光线变化', dictValue: '2', listClass: 'info', cssClass: '', status: '0' },
    { dictLabel: '设备抖动', dictValue: '3', listClass: 'info', cssClass: '', status: '0' },
    { dictLabel: '其他原因', dictValue: '4', listClass: 'info', cssClass: '', status: '0' }
  ]
}

/**
 * 菜单路由
 * 严格对齐 sql/p1_menu_restructure.sql + p2/p3/p4 各批次脚本后的真实 sys_menu 结构：
 *   3000 设备管理   → 设备列表(2290) / 视频监控(3010) / 设备分组(3020)
 *   2097156991920181249 火情识别 → AI识别配置(2210) / 识别记录(3030) / 抽帧策略配置(3060) / 抽帧调试(3050) / 运行监控(3070) / AI调用统计(2220)
 *   2200 火情预警   → 实时告警(3040) / 告警规则配置(2230)
 *   3100 工单管理   → 工单列表(2240) / 工单处置(2260)
 *   3200 值班管理   → 值班区域(3210) / 排班管理(3220) / 值班记录(3230)
 *   3300 告警通知   → 通知渠道配置(3310) / 通知规则配置(3320) / 通知发送记录(3330)
 *   3400 对接日志   → 接口调用记录(3410) / 接口状态监控(3420)
 *   2280 可视化大屏（独立一级菜单）
 * 说明：商城管理(2001)/APP配置(2000) 在 P1 中已被隐藏，故不出现。
 */
const ROUTERS = [
  {
    name: 'DeviceManage',
    path: '/device',
    hidden: false,
    redirect: 'noRedirect',
    component: 'Layout',
    alwaysShow: true,
    meta: { title: '设备管理', icon: 'device', noCache: false, link: null },
    children: [
      {
        name: 'DeviceInfo',
        path: 'deviceInfo',
        hidden: false,
        component: 'business/device/deviceInfo',
        meta: { title: '设备列表', icon: 'list', noCache: false, link: null }
      },
      {
        name: 'VideoMonitor',
        path: 'videoMonitor',
        hidden: false,
        component: 'business/device/videoMonitor',
        meta: { title: '视频监控', icon: 'video', noCache: false, link: null }
      },
      {
        name: 'DeviceGroup',
        path: 'deviceGroup',
        hidden: false,
        component: 'business/device/deviceGroup',
        meta: { title: '设备分组', icon: 'camera', noCache: false, link: null }
      }
    ]
  },
  {
    name: 'FireRecognize',
    path: '/fireRecognize',
    hidden: false,
    redirect: 'noRedirect',
    component: 'Layout',
    alwaysShow: true,
    meta: { title: '火情识别', icon: 'robot', noCache: false, link: null },
    children: [
      {
        name: 'AiConfig',
        path: 'aiConfig',
        hidden: false,
        component: 'business/fire/aiConfig/aiConfig',
        meta: { title: 'AI识别配置', icon: 'online', noCache: false, link: null }
      },
      {
        name: 'RecognizeRecord',
        path: 'recognizeRecord',
        hidden: false,
        component: 'business/fire/recognizeRecord',
        meta: { title: '识别记录', icon: 'screenshot', noCache: false, link: null }
      },
      {
        name: 'FrameStrategy',
        path: 'frameStrategy',
        hidden: false,
        component: 'business/frame/frameStrategy',
        meta: { title: '抽帧策略配置', icon: 'slider', noCache: false, link: null }
      },
      {
        name: 'FrameGrab',
        path: 'frameGrab',
        hidden: false,
        component: 'business/fire/frameGrab/frameGrab',
        meta: { title: '抽帧调试', icon: 'video', noCache: false, link: null }
      },
      {
        name: 'FrameMonitor',
        path: 'frameMonitor',
        hidden: false,
        component: 'business/frame/frameMonitor',
        meta: { title: '运行监控', icon: 'monitor', noCache: false, link: null }
      },
      {
        name: 'AiCallLog',
        path: 'aiCallLog',
        hidden: false,
        component: 'business/fire/aiCallLog/aiCallLog',
        meta: { title: 'AI调用统计', icon: 'log', noCache: false, link: null }
      }
    ]
  },
  {
    name: 'FireManage',
    path: '/fireManage',
    hidden: false,
    redirect: 'noRedirect',
    component: 'Layout',
    alwaysShow: true,
    meta: { title: '火情预警', icon: 'alert', noCache: false, link: null },
    children: [
      {
        name: 'RealtimeAlarm',
        path: 'realtimeAlarm',
        hidden: false,
        component: 'business/work-order/alarmRealtime/alarmRealtime',
        meta: { title: '实时告警', icon: 'alert', noCache: false, link: null }
      },
      {
        name: 'AlarmRule',
        path: 'alarmRule',
        hidden: false,
        component: 'business/work-order/alarmRule/alarmRule',
        meta: { title: '告警规则配置', icon: 'slider', noCache: false, link: null }
      }
    ]
  },
  {
    name: 'WorkOrder',
    path: '/workOrder',
    hidden: false,
    redirect: 'noRedirect',
    component: 'Layout',
    alwaysShow: true,
    meta: { title: '工单管理', icon: 'form', noCache: false, link: null },
    children: [
      {
        name: 'TicketList',
        path: 'list',
        hidden: false,
        component: 'business/work-order/ticketList/ticketList',
        meta: { title: '工单列表', icon: 'list', noCache: false, link: null }
      },
      {
        name: 'TicketDispose',
        path: 'dispose',
        hidden: false,
        component: 'business/work-order/ticketTodo/ticketTodo',
        meta: { title: '工单处置', icon: 'clipboard', noCache: false, link: null }
      }
    ]
  },
  {
    name: 'Duty',
    path: '/duty',
    hidden: false,
    redirect: 'noRedirect',
    component: 'Layout',
    alwaysShow: true,
    meta: { title: '值班管理', icon: 'calendar', noCache: false, link: null },
    children: [
      {
        name: 'DutyArea',
        path: 'dutyArea',
        hidden: false,
        component: 'business/duty/dutyArea',
        meta: { title: '值班区域', icon: 'users', noCache: false, link: null }
      },
      {
        name: 'DutySchedule',
        path: 'dutySchedule',
        hidden: false,
        component: 'business/duty/dutySchedule',
        meta: { title: '排班管理', icon: 'calendar', noCache: false, link: null }
      },
      {
        name: 'DutyRecord',
        path: 'dutyRecord',
        hidden: false,
        component: 'business/duty/dutyRecord',
        meta: { title: '值班记录', icon: 'time', noCache: false, link: null }
      }
    ]
  },
  {
    name: 'Notify',
    path: '/notify',
    hidden: false,
    redirect: 'noRedirect',
    component: 'Layout',
    alwaysShow: true,
    meta: { title: '告警通知', icon: 'message', noCache: false, link: null },
    children: [
      {
        name: 'NotifyChannel',
        path: 'notifyChannel',
        hidden: false,
        component: 'business/notify/notifyChannel',
        meta: { title: '通知渠道配置', icon: 'settings2', noCache: false, link: null }
      },
      {
        name: 'NotifyRule',
        path: 'notifyRule',
        hidden: false,
        component: 'business/notify/notifyRule',
        meta: { title: '通知规则配置', icon: 'edit', noCache: false, link: null }
      },
      {
        name: 'NotifyRecord',
        path: 'notifyRecord',
        hidden: false,
        component: 'business/notify/notifyRecord',
        meta: { title: '通知发送记录', icon: 'log', noCache: false, link: null }
      }
    ]
  },
  {
    name: 'Integration',
    path: '/integration',
    hidden: false,
    redirect: 'noRedirect',
    component: 'Layout',
    alwaysShow: true,
    meta: { title: '对接日志', icon: 'link', noCache: false, link: null },
    children: [
      {
        name: 'InvokeLog',
        path: 'invokeLog',
        hidden: false,
        component: 'business/integrationlog/invokeLog',
        meta: { title: '接口调用记录', icon: 'log', noCache: false, link: null }
      },
      {
        name: 'InvokeStatus',
        path: 'invokeStatus',
        hidden: false,
        component: 'business/integrationlog/invokeStatus',
        meta: { title: '接口状态监控', icon: 'monitor', noCache: false, link: null }
      }
    ]
  },
  {
    name: 'Screen',
    path: '/screen',
    hidden: false,
    component: 'business/big-screen/index',
    meta: { title: '可视化大屏', icon: 'dashboard', noCache: false, link: null }
  }
]

/** 用户信息 */
const USER_INFO = {
  user: {
    userId: 1,
    tenantId: '000000',
    deptId: 103,
    userName: 'admin',
    nickName: '平台管理员',
    email: 'admin@fire-alarm.com',
    phone: '138****8888',
    sex: '0',
    avatar: '',
    status: '0',
    delFlag: '0',
    loginIp: '192.168.1.100',
    loginDate: '2026-11-04 08:30:00',
    dept: { deptId: 103, deptName: '安全管理部', parentId: 100, orderNum: 1, leader: '张海燕', status: '0' },
    roles: [
      { roleId: 1, roleName: '超级管理员', roleKey: 'superadmin', roleSort: 1, dataScope: '1', status: '0', menuIds: '*' },
      { roleId: 2, roleName: '值班管理员', roleKey: 'admin', roleSort: 2, dataScope: '1', status: '0', menuIds: '*' }
    ]
  },
  roles: ['superadmin', 'admin'],
  permissions: ['*:*:*']
}

// ============================================================
// 路由分发
// ============================================================

/** 从路径中提取资源名，例如 /device/deviceInfo/pageDeviceInfos -> pageDeviceInfos */
const pick = (path, keys) => keys.find((k) => path.includes(k))

const routes = []
const route = (method, pattern, handler) => routes.push({ method, pattern, handler })

// ---------- 认证 ----------
route('POST', '/auth/userLogin', () => ok({ access_token: 'mock-token-for-screenshot', expire_in: 7200, refresh_token: 'mock-refresh-token' }))
route('POST', '/auth/userLogout', () => ok(null))
route('GET', '/auth/imgCode', () => ok({ uuid: 'mock-uuid', img: '' }))
route('GET', '/auth/getTenantConfig', () => ok({ tenantEnable: false, tenantList: [] }))

// ---------- 系统 ----------
route('GET', '/system/user/getUserInfo', () => ok(USER_INFO))
route('GET', '/system/user/getUserProfile', () => ok(USER_INFO.user))
route('GET', '/system/menu/getRouters', () => ok(ROUTERS))
route('GET', '/common/system/features', () =>
  ok({ langchain4jEnabled: true, websocketEnabled: false, sseEnabled: false, openApiEnabled: true, openApiAccessMode: 'ALL', openApiAllowedRoles: [] })
)
route('GET', '/system/dictData/listDictDatasByDictType', (path) => {
  const type = path.split('/').pop()
  return ok(DICTS[type] || [])
})
route('GET', '/system/notice/getNoticeUnreadCount', () => ok(3))

// ---------- 工作台 / 首页统计 ----------
route('GET', '/common/base/workbench/getData', () =>
  ok({
    indicators: {
      todayAlarmTotal: 37,
      urgentCount: 8,
      importantCount: 15,
      normalCount: 10,
      noticeCount: 4,
      pendingWorkOrderCount: 12,
      timeoutWorkOrderCount: 2,
      deviceTotalCount: 248,
      deviceOnlineCount: 236,
      deviceOnlineRate: 95.2,
      aiCallCount: 1863
    },
    alarmTrend: {
      dates: ['10-29', '10-30', '10-31', '11-01', '11-02', '11-03', '11-04'],
      series: [
        { name: '紧急', data: [3, 5, 4, 7, 6, 9, 8] },
        { name: '重要', data: [12, 14, 11, 16, 15, 18, 15] },
        { name: '一般', data: [22, 25, 20, 28, 24, 26, 10] },
        { name: '提示', data: [8, 10, 9, 12, 11, 14, 4] }
      ]
    },
    orderTrend: {
      dates: ['10-29', '10-30', '10-31', '11-01', '11-02', '11-03', '11-04'],
      finishedCounts: [18, 22, 19, 26, 24, 29, 21],
      avgDisposalMinutes: [32, 28, 35, 26, 24, 22, 27]
    },
    deviceStatusPie: [
      { name: '在线', value: 236 },
      { name: '离线', value: 9 },
      { name: '禁用', value: 3 }
    ],
    todoReviews: TICKETS.filter((t) => t.status === '0').slice(0, 5).map((t) => ({
      ticketId: t.id,
      ticketNo: t.ticketNo,
      channelName: t.channelName,
      level: t.level,
      alarmTime: t.alarmTime,
      routeAreaName: t.routeAreaName,
      poolFlag: t.poolFlag,
      timeoutFlag: t.id === TICKETS[0].id ? 1 : 0
    })),
    todoWorkOrders: ORDERS.filter((o) => o.status === '0' || o.status === '1').slice(0, 5).map((o) => ({
      orderId: o.id,
      orderNo: o.orderNo,
      channelName: o.channelName,
      level: o.level,
      status: o.status,
      dispatchTime: o.dispatchTime,
      deadline: o.deadline,
      timeoutFlag: o.id === ORDERS[0].id ? 1 : 0
    })),
    reviewTimeoutCount: 2
  })
)

route('GET', '/common/base/statistics/getHomeStatistics', () =>
  ok({
    deviceTotal: 248,
    deviceOnline: 236,
    todayAlarm: 37,
    todayWorkOrder: 21,
    monthAlarm: 486,
    monthWorkOrder: 268,
    fireAlarmCount: 8,
    falseAlarmCount: 4,
    disposeRate: 92.4,
    avgDisposalMinutes: 27
  })
)

// ---------- 设备 ----------
route('GET', '/device/deviceInfo/pageDeviceInfos', () => ok(page(DEVICES)))
route('GET', '/device/deviceInfo/getDeviceInfo', () => ok(DEVICES[0]))
route('GET', '/device/deviceGroup/listDeviceGroups', () => ok(DEVICE_GROUPS))
route('GET', '/device/deviceGroup/getDeviceGroup', () => ok(DEVICE_GROUPS[0]))
route('GET', '/device/deviceGroup/listGroupDevices', () => ok(DEVICES.slice(0, 6)))
route('GET', '/tyDeviceMedia/mediaPlay', () => ok({ code: '1', deviceId: 'CAM-B-002', remark: '正常', flvuri: '', rtmpuri: '', rtspuri: '' }))

// ---------- 告警工单 ----------
route('GET', '/workorder/alarmTicket/pageAlarmTickets', () => ok(page(TICKETS)))
route('GET', '/workorder/alarmTicket/getAlarmTicket', () => ok(TICKETS[0]))
route('GET', '/workorder/alarmTicket/getTicketStatistics', () =>
  ok({
    todayTotal: 37,
    pendingCount: 5,
    todayConfirmed: 18,
    todayFalse: 4,
    confirmRate: 48.6,
    falseRate: 10.8,
    avgAuditTime: 6.5,
    avgDisposalTime: 27.3
  })
)
route('GET', '/workorder/alarmTicket/latestAlarm', () => ok(null))
route('GET', '/workorder/workOrder/pageWorkOrders', () => ok(page(ORDERS)))
route('GET', '/workorder/workOrder/pageMyTodoWorkOrders', () => ok(page(ORDERS.filter((o) => o.status === '0' || o.status === '1'))))
route('GET', '/workorder/workOrder/pageMyDoneWorkOrders', () => ok(page(ORDERS.filter((o) => o.status === '2' || o.status === '3'))))
route('GET', '/workorder/workOrder/getWorkOrder', () =>
  ok({
    workOrder: ORDERS[0],
    alarmTicket: TICKETS[0],
    disposals: [
      { id: 1, ticketId: TICKETS[0].id, handlerUserId: 3, handlerUserName: '李国强', handlerTime: '2026-11-04 10:20:00', disposeResult: '3', handlerResult: '已到达现场，火势较小，正在使用干粉灭火器处置', handlerImages: '', handlerCost: 25, createTime: '2026-11-04 10:20:00' }
    ],
    timeline: [
      { nodeName: '告警生成', operatorName: 'AI算法服务', operateTime: TICKETS[0].alarmTime, remark: 'AI识别到火焰特征，置信度96.8%' },
      { nodeName: '告警确认', operatorName: '张海燕', operateTime: TICKETS[0].auditTime, remark: '经复核确认为真实火情' },
      { nodeName: '任务派发', operatorName: '张海燕', operateTime: ORDERS[0].dispatchTime, remark: '派发至李国强处置' },
      { nodeName: '工单接单', operatorName: '李国强', operateTime: ORDERS[0].acceptTime, remark: '已接单，前往现场处置' }
    ]
  })
)
route('GET', '/workorder/workOrder/getWorkOrderStatistics', () =>
  ok({
    statusCounts: { 0: 4, 1: 8, 2: 46, 3: 12 },
    assigneeStats: [
      { assigneeUserName: '李国强', totalCount: 28, avgDisposalMinutes: 22 },
      { assigneeUserName: '赵明', totalCount: 24, avgDisposalMinutes: 26 },
      { assigneeUserName: '孙磊', totalCount: 19, avgDisposalMinutes: 31 },
      { assigneeUserName: '周海涛', totalCount: 12, avgDisposalMinutes: 29 }
    ],
    avgDisposalMinutes: 27.3,
    timeoutCount: 2
  })
)
route('GET', '/workorder/workOrder/listDisposals', () =>
  ok([
    { id: 1, ticketId: TICKETS[0].id, handlerUserId: 3, handlerUserName: '李国强', handlerTime: '2026-11-04 10:20:00', disposeResult: '3', handlerResult: '已到达现场，正在处置', handlerImages: '', handlerCost: 25, createTime: '2026-11-04 10:20:00' }
  ])
)

// ---------- 告警规则 ----------
route('GET', '/workorder/alarmRule/pageAlarmRules', () => ok(page(ALARM_RULES)))
route('GET', '/workorder/alarmRule/getAlarmRule', () => ok(ALARM_RULES[0]))

// ---------- 值班 ----------
route('GET', '/duty/dutyArea/listDutyAreas', () => ok(DUTY_AREAS))
route('GET', '/duty/dutyArea/getDutyArea', () => ok(DUTY_AREAS[0]))
route('GET', '/duty/dutyShift/listDutyShifts', () => ok(DUTY_SHIFTS))
route('GET', '/duty/dutySchedule/listDutySchedules', () => ok(DUTY_SCHEDULES))
route('GET', '/duty/dutySchedule/getDutySchedule', () => ok(DUTY_SCHEDULES[0]))
route('GET', '/duty/dutySchedule/getCurrentDutyUsers', () =>
  ok(
    DUTY_AREAS.slice(0, 3).map((a, i) => ({
      areaId: a.id,
      areaName: a.areaName,
      shiftId: DUTY_SHIFTS[i].id,
      shiftName: DUTY_SHIFTS[i].shiftName,
      startTime: DUTY_SHIFTS[i].startTime,
      endTime: DUTY_SHIFTS[i].endTime,
      crossDay: DUTY_SHIFTS[i].crossDay,
      primaryUserId: 100 + i,
      primaryUserName: DUTY_USERS[i],
      backupUserId: 200 + i,
      backupUserName: DUTY_USERS[i + 4],
      dutyUserNames: [DUTY_USERS[i], DUTY_USERS[i + 4]]
    }))
  )
)
route('GET', '/duty/dutyRecord/pageDutyRecords', () => ok(page(DUTY_RECORDS)))
route('GET', '/duty/dutyRecord/getDutyRecord', () => ok(DUTY_RECORDS[0]))

// ---------- AI ----------
route('GET', '/fire/aiConfig/pageAiConfigs', () => ok(page(AI_CONFIGS)))
route('GET', '/fire/aiConfig/getAiConfig', () => ok(AI_CONFIGS[0]))
route('GET', '/fire/aiCallLog/pageAiCallLogs', () => ok(page(AI_CALL_LOGS)))
route('GET', '/fire/aiCallLog/getAiCallLog', () => ok(AI_CALL_LOGS[0]))
route('GET', '/fire/aiCallLog/getAiCallStatistics', () =>
  ok({ hours: 24, totalCount: 1863, successCount: 1841, failCount: 22, successRate: 98.8, avgCostTime: 268, alarmCount: 37 })
)
route('GET', '/fire/frameGrab/pageFrameGrabs', () => ok(page(FRAME_GRABS)))
route('GET', '/fire/frameGrab/getFrameGrab', () => ok(FRAME_GRABS[0]))
route('GET', '/fire/recognizeRecord/pageRecognizeRecords', () => ok(page(FRAME_GRABS)))

// ---------- 抽帧 ----------
route('GET', '/frame/frameStrategy/getGlobalStrategy', () => ok(GLOBAL_STRATEGY))
route('GET', '/frame/frameStrategy/pageChannelStrategies', () => ok(page(CHANNEL_STRATEGIES)))
route('GET', '/frame/frameStrategy/monitor/getStats', () =>
  ok({
    totalChannels: 12,
    enabledChannels: 11,
    abnormalChannels: 1,
    todayGrabCount: 186320,
    todayGrabFail: 1216,
    todayAiCount: 186320,
    aiSuccessRate: 98.8,
    avgCostTime: 214
  })
)
route('GET', '/frame/frameStrategy/monitor/getTrend', () =>
  ok(
    Array.from({ length: 7 }, (_, i) => ({
      period: `2026-10-${28 + i}`,
      grabCount: 26000 + i * 900,
      grabFail: 140 + i * 8,
      aiCount: 26000 + i * 900,
      aiFail: 140 + i * 8,
      avgCostTime: 196 + (i % 4) * 12
    }))
  )
)
route('GET', '/frame/frameStrategy/monitor/getChannelHealth', () => ok(CHANNEL_HEALTH))
route('GET', '/frame/frameStrategy/monitor/getPlatformStats', () => ok(PLATFORM_STATS))

// ---------- 通知 ----------
route('GET', '/notify/notifyChannel/pageNotifyChannels', () => ok(page(NOTIFY_CHANNELS)))
route('GET', '/notify/notifyChannel/listEnabledChannels', () => ok(NOTIFY_CHANNELS.filter((c) => c.channelStatus === 1)))
route('GET', '/notify/notifyChannel/getNotifyChannel', () => ok(NOTIFY_CHANNELS[0]))
route('GET', '/notify/notifyRule/pageNotifyRules', () => ok(page(NOTIFY_RULES)))
route('GET', '/notify/notifyRule/getNotifyRule', () => ok(NOTIFY_RULES[0]))
route('GET', '/notify/notifyRecord/pageNotifyRecords', () => ok(page(NOTIFY_RECORDS)))
route('GET', '/notify/notifyRecord/getNotifyRecord', () => ok(NOTIFY_RECORDS[0]))

// ---------- 集成日志 ----------
route('GET', '/integration/integrationLog/pageIntegrationLogs', () => ok(page(INTEGRATION_LOGS)))
route('GET', '/integration/integrationLog/getIntegrationLog', () => ok(INTEGRATION_LOGS[0]))
route('GET', '/integration/integrationLog/monitor', () => ok(INTEGRATION_TYPE_STATS))
route('GET', '/integration/integrationLog/trend', () => ok(INTEGRATION_TREND))

// ---------- 基础配置 ----------
route('GET', '/base/platform/pagePlatforms', () => ok(page(PLATFORMS)))
route('GET', '/base/platform/getPlatform', () => ok(PLATFORMS[0]))
route('GET', '/base/payment/pagePayments', () => ok(page(PAYMENTS)))
route('GET', '/base/payment/getPayment', () => ok(PAYMENTS[0]))
route('GET', '/base/ad/pageAds', () => ok(page(ADS)))
route('GET', '/base/ad/getAd', () => ok(ADS[0]))
route('GET', '/base/bind/pageBinds', () => ok(page(BINDS)))
route('GET', '/base/bind/getBind', () => ok(BINDS[0]))
route('GET', '/base/bind/listBindsByUserId', () => ok(BINDS))

// ---------- 商城 ----------
route('GET', '/mall/goods/pageGoods', () => ok(page(GOODS)))
route('GET', '/mall/goods/getGoods', () => ok(GOODS[0]))
route('GET', '/mall/order/pageOrders', () => ok(page(ORDERS_MALL)))
route('GET', '/mall/order/getOrder', () => ok(ORDERS_MALL[0]))

// ---------- 大屏统计（fire/screen） ----------
route('GET', '/index/deviceInfo', () =>
  ok({ deviceTotal: 248, onlineCount: 236, offlineCount: 9, disabledCount: 3, cameraCount: 186, smokeCount: 42, heatCount: 20 })
)
route('GET', '/index/deviceCity', () =>
  ok([
    { cityName: '杭州市', deviceCount: 96 },
    { cityName: '宁波市', deviceCount: 58 },
    { cityName: '温州市', deviceCount: 42 },
    { cityName: '绍兴市', deviceCount: 32 },
    { cityName: '嘉兴市', deviceCount: 20 }
  ])
)
route('GET', '/index/deviceBind', () =>
  ok([
    { platformName: '视频云平台', bindCount: 186 },
    { platformName: '天翼看家', bindCount: 42 },
    { platformName: '自建IPC', bindCount: 20 }
  ])
)
route('GET', '/statistics/todayAlert', () =>
  ok([
    { alarmType: '火焰识别', count: 8 },
    { alarmType: '烟雾识别', count: 15 },
    { alarmType: '温度异常', count: 10 }
  ])
)
route('GET', '/statistics/count', () => ok({ totalCount: 486, todayCount: 37, monthCount: 486 }))
route('GET', '/statistics/address', () =>
  ok(
    REGIONS.map((name, i) => ({
      address: name,
      count: 12 - i,
      level: i === 0 ? '3' : i < 3 ? '2' : '1'
    }))
  )
)
route('GET', '/statistics/trend', () =>
  ok(
    ['10-29', '10-30', '10-31', '11-01', '11-02', '11-03', '11-04'].map((date, i) => ({
      date,
      count: 42 + i * 6,
      fireCount: 4 + (i % 5),
      smokeCount: 12 + (i % 7)
    }))
  )
)
route('GET', '/statistics/allAlert', () =>
  ok(
    TICKETS.slice(0, 10).map((t) => ({
      id: t.id,
      ticketNo: t.ticketNo,
      deviceCode: t.channelCode,
      deviceName: t.channelName,
      alarmType: t.alarmType,
      alarmTime: t.alarmTime,
      confidence: t.aiConfidence,
      level: t.level,
      address: t.regionName,
      status: t.status
    }))
  )
)
route('GET', '/index/cityAlarm', () => ok(page(TICKETS)))
route('GET', '/index/interfaceCalls', () => ok(186320))

// ============================================================
// HTTP 服务
// ============================================================

const server = http.createServer((req, res) => {
  const url = new URL(req.url, `http://${req.headers.host || 'localhost'}`)
  // 去掉 vite 代理前缀
  let pathname = url.pathname.replace(/^\/dev-api/, '')
  const method = req.method.toUpperCase()

  // 收集请求体
  let body = ''
  req.on('data', (chunk) => (body += chunk))
  req.on('end', () => {
    const send = (payload) => {
      const json = JSON.stringify(payload)
      res.writeHead(200, {
        'Content-Type': 'application/json; charset=utf-8',
        'Access-Control-Allow-Origin': '*',
        'Access-Control-Allow-Headers': '*',
        'Access-Control-Allow-Methods': '*'
      })
      res.end(json)
    }

    // CORS 预检
    if (method === 'OPTIONS') {
      res.writeHead(200, {
        'Access-Control-Allow-Origin': '*',
        'Access-Control-Allow-Headers': '*',
        'Access-Control-Allow-Methods': '*'
      })
      return res.end()
    }

    // 精确匹配
    for (const r of routes) {
      if (r.method === method && pathname === r.pattern) {
        return send(r.handler(pathname, url))
      }
    }

    // 前缀匹配（详情类接口 /xxx/{id}）
    for (const r of routes) {
      if (r.method === method && pathname.startsWith(r.pattern + '/')) {
        return send(r.handler(pathname, url))
      }
    }

    // 未知接口：返回空数据，避免页面报错
    console.log(`[mock] 未匹配: ${method} ${pathname}`)
    send(ok(null))
  })
})

server.listen(PORT, () => {
  console.log(`[mock] 火情预警平台 Mock 服务已启动: http://127.0.0.1:${PORT}`)
})
