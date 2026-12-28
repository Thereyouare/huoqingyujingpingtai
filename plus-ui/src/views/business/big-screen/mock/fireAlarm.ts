/**
 * 火情智能预警平台 - 模拟数据
 * 接入真实数据时：替换本文件内容为接口返回结构即可（字段保持一致）
 */

/** 设备统计 */
export const deviceStats = {
  total: 248,
  camera: 86,
  smoke: 102,
  heat: 60,
  online: 236,
  offline: 12,
  onlineRate: 95.2,
}

/** 今日告警统计（按级别） */
export const alarmStats = {
  total: 37,
  high: 8,    // 高级
  medium: 15, // 中级
  low: 10,    // 低级
  false: 4,   // 误报
}

/** 近7天告警趋势 */
export const trendData = {
  dates: ['09-04', '09-05', '09-06', '09-07', '09-08', '09-09', '09-10'],
  high: [8, 12, 6, 15, 10, 18, 21],
  medium: [5, 8, 10, 7, 12, 14, 16],
}

/**
 * 摄像头点位（园区地图）
 * status: online 正常 | alarm 告警 | offline 离线
 * x/y 为 SVG viewBox="0 0 900 580" 内的坐标
 */
export const cameras = [
  { id: 'C01', name: '生产车间A', status: 'online', x: 90,  y: 215 },
  { id: 'C02', name: '生产车间B', status: 'online', x: 300, y: 215 },
  { id: 'C03', name: '仓储中心北侧', status: 'online', x: 490, y: 195 },
  { id: 'C04', name: '综合办公楼', status: 'online', x: 730, y: 215 },
  { id: 'C05', name: '员工宿舍入口', status: 'online', x: 200, y: 340 },
  { id: 'C06', name: '园区中心', status: 'online', x: 640, y: 330 },
  { id: 'C07', name: '仓储中心东侧', status: 'alarm', x: 540, y: 265 },
  { id: 'C08', name: '员工宿舍南侧', status: 'offline', x: 370, y: 520 },
]

/** 实时告警列表 */
export const alarmList = [
  { id: 'A1', cam: 'C07', type: 'fire',  level: 'urgent', time: '14:32:15', location: '2号楼仓储中心东侧', desc: '火焰识别', confidence: 96.8, handled: false },
  { id: 'A2', cam: 'C07', type: 'smoke', level: 'high',   time: '14:31:58', location: '2号楼仓储中心东侧', desc: '烟雾识别', confidence: 89.2, handled: false },
  { id: 'A3', cam: 'C03', type: 'smoke', level: 'medium', time: '13:45:22', location: '2号楼仓储中心北侧', desc: '烟雾识别', confidence: 78.5, handled: false },
  { id: 'A4', cam: 'C05', type: 'smoke', level: 'medium', time: '12:18:07', location: '4号楼员工宿舍入口', desc: '烟雾识别', confidence: 72.1, handled: false },
  { id: 'A5', cam: 'C01', type: 'fire',  level: 'urgent', time: '10:22:43', location: '1号楼生产车间西侧', desc: '火焰识别', confidence: 91.3, handled: true },
]

/** 告警弹窗详情 + AI 分析（当前演示为 C07） */
export const activeAlarmDetail = {
  cam: 'C07',
  location: '2号楼仓储中心东侧',
  type: '火焰识别',
  confidence: 96.8,
  status: '待处理',
  ai: {
    fireAssess: '初期阶段，燃烧面积约2-3m²，火势呈扩散趋势',
    spreadRisk: '高 — 距可燃物仓库<15米，需紧急处置',
    suggest: '立即启动消防应急预案，通知现场人员疏散，联动喷淋系统',
    history: '近30天该区域首次火焰告警，此前烟雾告警2次',
    nearby: 'C03(北侧18m)、C06(中心区25m)已联动监控',
  },
}
