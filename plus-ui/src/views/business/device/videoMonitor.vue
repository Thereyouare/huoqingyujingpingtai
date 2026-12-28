<!-- 视频监控（FR-4.2：单路播放 + 多路分屏2x2/3x3 + 全屏/截图 + 回放入口） -->
<template>
  <div class="flex gap-2" style="height: calc(100vh - 130px)">
    <!-- 左侧：设备列表 -->
    <el-card shadow="hover" class="w-72 shrink-0 flex flex-col" body-style="display:flex;flex-direction:column;height:100%">
      <template #header>
        <span class="font-bold">{{ t('监控设备') }}</span>
      </template>
      <div class="mb-2">
        <el-input v-model="deviceQuery.searchValue" :placeholder="t('名称/编号搜索')" clearable @input="loadDevices">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="deviceQuery.groupId" :placeholder="t('全部分组')" clearable class="mt-2 w-full" @change="loadDevices">
          <el-option v-for="g in groupOptions" :key="g.id" :label="g.groupName" :value="g.id" />
        </el-select>
      </div>
      <div v-loading="deviceLoading" class="flex-1 overflow-auto">
        <div
          v-for="item in deviceList"
          :key="item.id"
          class="flex items-center justify-between px-2 py-2 rounded cursor-pointer hover:bg-gray-100 dark:hover:bg-gray-700"
          :class="{ 'bg-primary-light': layoutMode === 1 && currentDevice?.id === item.id }"
          @click="handleClickDevice(item)"
        >
          <div class="min-w-0">
            <div class="flex items-center gap-1">
              <!-- FR-4.1 状态实时标识：在线绿/离线灰 -->
              <span class="inline-block w-2 h-2 rounded-full" :class="item.onlineStatus === 1 ? 'bg-green-500' : 'bg-gray-400'"></span>
              <span class="truncate">{{ item.deviceName || item.deviceId }}</span>
            </div>
            <div class="text-xs text-gray-400 truncate pl-3">{{ item.deviceId }}</div>
            <!-- FR-4.1 位置信息展示 -->
            <div v-if="item.address" class="text-xs text-gray-400 truncate pl-3">{{ item.address }}</div>
          </div>
          <el-tag v-if="item.onlineStatus === 1" type="success" size="small" effect="plain">{{ t('在线') }}</el-tag>
          <el-tag v-else type="info" size="small" effect="plain">{{ t('离线') }}</el-tag>
        </div>
        <el-empty v-if="!deviceLoading && deviceList.length === 0" :description="t('暂无设备')" :image-size="70" />
      </div>
      <!-- 分屏模式操作提示 -->
      <div v-if="layoutMode > 1" class="pt-2 mt-1 text-xs text-gray-400 border-t border-gray-200 dark:border-gray-600">
        {{ t('点击设备填入选中格（高亮边框），填满后自动跳到下一空格；双击格子全屏') }}
      </div>
    </el-card>

    <!-- 右侧：播放区 -->
    <el-card shadow="hover" class="flex-1 flex flex-col min-w-0" body-style="display:flex;flex-direction:column;height:100%">
      <template #header>
        <div class="flex items-center justify-between flex-wrap gap-2">
          <div class="flex items-center gap-3">
            <span class="font-bold">{{ layoutMode === 1 ? currentDevice ? currentDevice.deviceName || currentDevice.deviceId : t('实时画面') : t('多路分屏') }}</span>
            <!-- FR-4.2 多路分屏布局切换：单路/2x2/3x3 -->
            <el-radio-group v-model="layoutMode" size="small" @change="handleLayoutChange">
              <el-radio-button :value="1">{{ t('单路') }}</el-radio-button>
              <el-radio-button :value="4">2x2</el-radio-button>
              <el-radio-button :value="9">3x3</el-radio-button>
            </el-radio-group>
          </div>
          <div class="flex gap-2">
            <!-- 单路模式控制：播放/停止/全屏/截图/回放 -->
            <template v-if="layoutMode === 1">
              <el-button size="small" type="primary" icon="VideoPlay" :disabled="!currentDevice" @click="playCurrent">{{ t('播放') }}</el-button>
              <el-button size="small" icon="VideoPause" :disabled="!isPlaying" @click="stopCell(0)">{{ t('停止') }}</el-button>
              <el-button size="small" icon="FullScreen" :disabled="!isPlaying" @click="fullscreenSingle">{{ t('全屏') }}</el-button>
              <el-button size="small" icon="Camera" :disabled="!isPlaying" @click="snapshotCell(0)">{{ t('截图') }}</el-button>
              <el-button size="small" type="warning" plain icon="Clock" :disabled="!currentDevice" @click="openPlayback">{{ t('视频回放') }}</el-button>
            </template>
            <!-- 分屏模式控制：全部停止 -->
            <template v-else>
              <el-button size="small" icon="VideoPause" :disabled="!hasAnyPlaying" @click="stopAll">{{ t('全部停止') }}</el-button>
            </template>
          </div>
        </div>
      </template>

      <!-- 单路模式：大播放器 -->
      <template v-if="layoutMode === 1">
        <div class="flex-1 flex items-center justify-center bg-black rounded relative min-h-0" ref="playerBoxRef">
          <video :ref="el => setVideoEl(el, 0)" class="w-full h-full" muted autoplay controls v-show="isPlaying"></video>
          <div v-if="!isPlaying" class="absolute inset-0 flex flex-col items-center justify-center text-gray-400">
            <el-icon :size="56"><VideoCameraFilled /></el-icon>
            <p class="mt-3">{{ currentDevice ? t('点击「播放」查看实时画面') : t('请从左侧选择在线设备') }}</p>
          </div>
          <div v-if="playError" class="absolute bottom-2 left-2 right-2">
            <el-alert :title="playError" type="error" show-icon :closable="false" />
          </div>
        </div>
        <div v-if="currentDevice" class="mt-2 text-sm text-gray-500 flex flex-wrap gap-x-6 gap-y-1">
          <span>{{ t('deviceCode', '设备编码') }}：{{ currentDevice.deviceId }}</span>
          <span>{{ t('类型') }}：{{ deviceTypeLabel(currentDevice.deviceType) }}</span>
          <span>{{ t('位置') }}：{{ currentDevice.address || '-' }}</span>
        </div>
      </template>

      <!-- 分屏模式：网格（FR-4.2 多路同屏） -->
      <div v-else class="flex-1 min-h-0 grid gap-1" :style="gridStyle">
        <div
          v-for="(cell, idx) in cells"
          :key="idx"
          :ref="el => setCellBox(el, idx)"
          class="relative bg-black rounded overflow-hidden border-2 border-solid cursor-pointer"
          :style="{ borderColor: activeCell === idx ? 'var(--el-color-primary)' : 'transparent' }"
          @click="activeCell = idx"
          @dblclick="fullscreenCell(idx)"
        >
          <video :ref="el => setVideoEl(el, idx)" class="w-full h-full" muted v-show="cell.playing"></video>
          <!-- 空格子占位 -->
          <div v-if="!cell.device" class="absolute inset-0 flex flex-col items-center justify-center text-gray-500 pointer-events-none">
            <el-icon :size="32"><VideoCameraFilled /></el-icon>
            <p class="mt-1 text-xs">{{ t('空') }}</p>
          </div>
          <!-- 加载中 -->
          <div v-if="cell.loading" class="absolute inset-0 flex items-center justify-center" v-loading="true" element-loading-background="rgba(0, 0, 0, 0.3)"></div>
          <!-- 顶部信息条：设备名 + 状态 + 截图/关闭 -->
          <div v-if="cell.device" class="absolute top-0 left-0 right-0 flex items-center justify-between px-2 py-1 bg-black/50 text-white text-xs gap-1">
            <div class="flex items-center gap-1 min-w-0">
              <span class="inline-block w-1.5 h-1.5 rounded-full shrink-0" :class="cell.device.onlineStatus === 1 ? 'bg-green-500' : 'bg-gray-400'"></span>
              <span class="truncate">{{ cell.device.deviceName || cell.device.deviceId }}</span>
            </div>
            <div class="flex gap-2 shrink-0">
              <el-icon class="cursor-pointer hover:text-primary" title="截图" @click.stop="snapshotCell(idx)"><Camera /></el-icon>
              <el-icon class="cursor-pointer hover:text-red-400" title="关闭" @click.stop="clearCell(idx)"><Close /></el-icon>
            </div>
          </div>
          <!-- 离线提示 -->
          <div v-if="cell.device && cell.device.onlineStatus !== 1 && !cell.loading" class="absolute inset-0 flex items-center justify-center text-gray-400 text-sm pointer-events-none">
            {{ t('设备离线') }}
          </div>
          <!-- 播放错误 -->
          <div v-if="cell.error" class="absolute bottom-1 left-1 right-1 pointer-events-none">
            <el-alert :title="cell.error" type="error" show-icon :closable="false" />
          </div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts" name="VideoMonitor">
import flvjs from 'flv.js'
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { pageDeviceInfos } from '@/api/business/device/deviceInfoApi'
import { listDeviceGroups } from '@/api/business/device/deviceGroupApi'
import { getDevicePlayUrl } from '@/api/business/device/deviceInfoApi'
import type { DeviceInfoQuery, DeviceInfoVo } from '@/api/business/device/deviceInfoTypes'
import type { DeviceGroupVo } from '@/api/business/device/deviceGroupTypes'
import { showAlertWarning } from '@/utils/modal'

const { t } = useI18n()
const route = useRoute()

// =========== 设备列表 ===========
const deviceQuery = ref<DeviceInfoQuery>({ pageNum: 1, pageSize: 100, searchValue: undefined, groupId: undefined, onlineStatus: undefined })
const deviceList = ref<DeviceInfoVo[]>([])
const groupOptions = ref<DeviceGroupVo[]>([])
const deviceLoading = ref(false)

const deviceTypeLabel = (type?: number) => {
  const map: Record<number, string> = { 0: 'IPC', 1: 'Smart', 4: 'NVR', 5: '天翼看家' }
  return map[type ?? -1] || '-'
}

const loadDevices = async () => {
  deviceLoading.value = true
  const [err, data] = await pageDeviceInfos(deviceQuery.value)
  if (!err) {
    // 在线设备优先展示
    deviceList.value = [...data.records].sort((a, b) => (b.onlineStatus ?? 0) - (a.onlineStatus ?? 0))
  }
  deviceLoading.value = false
}

const loadGroups = async () => {
  const [err, data] = await listDeviceGroups()
  if (!err) groupOptions.value = data
}

// =========== 播放器（FR-4.2：单路 + 多路分屏统一格子模型） ===========

/** 格子状态：每个格可绑定一台设备并持有独立播放器 */
interface CellState {
  device?: DeviceInfoVo
  playing: boolean
  loading: boolean
  error: string
}

/** 布局模式：1单路 / 4=2x2 / 9=3x3 */
const layoutMode = ref<1 | 4 | 9>(1)
const cells = ref<CellState[]>([])
const activeCell = ref(0)
const playerBoxRef = ref<HTMLElement>()

/** video元素/格子容器/播放器实例按格子下标登记（非响应式，避免Vue代理干扰flv.js） */
const videoEls = new Map<number, HTMLVideoElement>()
const cellBoxEls = new Map<number, HTMLElement>()
const playerMap = new Map<number, flvjs.Player>()
/** 异步竞态守卫：每次对某格的新操作递增序号，过期响应直接丢弃 */
const seqMap = new Map<number, number>()

const isPlaying = computed(() => !!cells.value[0]?.playing)
const playError = computed(() => cells.value[0]?.error || '')
const currentDevice = computed(() => cells.value[0]?.device)
const hasAnyPlaying = computed(() => cells.value.some((c) => c.playing))

const gridStyle = computed(() => {
  const cols = layoutMode.value === 9 ? 3 : 2
  return {
    gridTemplateColumns: `repeat(${cols}, minmax(0, 1fr))`,
    gridTemplateRows: `repeat(${cols}, minmax(0, 1fr))`
  }
})

const setVideoEl = (el: unknown, idx: number) => {
  if (el) videoEls.set(idx, el as HTMLVideoElement)
  else videoEls.delete(idx)
}

const setCellBox = (el: unknown, idx: number) => {
  if (el) cellBoxEls.set(idx, el as HTMLElement)
  else cellBoxEls.delete(idx)
}

const buildCells = (count: number, keep?: CellState[]): CellState[] => {
  const next: CellState[] = []
  for (let i = 0; i < count; i++) {
    const prev = keep?.[i]
    next.push(prev ? { device: prev.device, playing: false, loading: false, error: '' } : { playing: false, loading: false, error: '' })
  }
  return next
}

cells.value = buildCells(1)

const destroyCellPlayer = (idx: number) => {
  const player = playerMap.get(idx)
  if (player) {
    try {
      player.pause()
      player.unload()
      player.detachMediaElement()
      player.destroy()
    } catch {
      /* 忽略销毁异常 */
    }
    playerMap.delete(idx)
  }
}

const stopAllPlayers = () => {
  for (const idx of [...playerMap.keys()]) destroyCellPlayer(idx)
}

/** 停止某格播放（保留设备绑定） */
const stopCell = (idx: number) => {
  const cell = cells.value[idx]
  if (!cell) return
  const seq = (seqMap.get(idx) || 0) + 1
  seqMap.set(idx, seq)
  destroyCellPlayer(idx)
  cell.playing = false
  cell.loading = false
  cell.error = ''
}

/** 关闭某格（停止并清空设备绑定） */
const clearCell = (idx: number) => {
  stopCell(idx)
  cells.value[idx].device = undefined
}

const stopAll = () => {
  cells.value.forEach((_, idx) => stopCell(idx))
}

/** 在指定格子播放设备流（FR-4.2 分屏核心：每格独立flv.js实例） */
const startCellPlay = async (idx: number, device: DeviceInfoVo) => {
  const cell = cells.value[idx]
  if (!cell || cell.loading) return
  const seq = (seqMap.get(idx) || 0) + 1
  seqMap.set(idx, seq)
  cell.device = device
  cell.loading = true
  cell.error = ''
  cell.playing = false
  destroyCellPlayer(idx)

  const [err, urls] = await getDevicePlayUrl(device.id)
  if (seqMap.get(idx) !== seq) return
  if (err || !urls?.flvUrl) {
    cell.error = err ? String((err as any).message || err) : '未获取到可播放的流地址'
    cell.loading = false
    return
  }
  if (!flvjs.isSupported()) {
    cell.error = '当前浏览器不支持 FLV 播放'
    cell.loading = false
    return
  }
  await nextTick()
  if (seqMap.get(idx) !== seq) return
  const video = videoEls.get(idx)
  if (!video) {
    cell.loading = false
    return
  }
  const player = flvjs.createPlayer({ type: 'flv', url: urls.flvUrl, isLive: true, cors: true })
  player.on(flvjs.Events.ERROR, (errorType: string, errorDetail: string) => {
    cell.error = `播放错误: ${errorType} - ${errorDetail}`
  })
  player.attachMediaElement(video)
  player.load()
  playerMap.set(idx, player)
  try {
    await player.play()
    if (seqMap.get(idx) !== seq) return
    cell.playing = true
  } catch (e: any) {
    cell.error = '播放失败: ' + (e?.message || e)
  }
  cell.loading = false
}

// =========== 交互 ===========

/** 点击左侧设备：单路模式替换主画面；分屏模式填入选中格并自动跳下一空格 */
const handleClickDevice = (item: DeviceInfoVo) => {
  if (layoutMode.value === 1) {
    if (item.onlineStatus === 1) {
      startCellPlay(0, item)
    } else {
      stopCell(0)
      cells.value[0].device = item
    }
    return
  }
  const idx = activeCell.value
  const cell = cells.value[idx]
  if (!cell) return
  if (item.onlineStatus === 1) {
    startCellPlay(idx, item)
  } else {
    stopCell(idx)
    cell.device = item
    cell.error = ''
  }
  // 自动跳到下一个空格，便于连续点选快速填满
  const next = cells.value.findIndex((c) => !c.device)
  if (next >= 0) activeCell.value = next
}

const playCurrent = () => {
  const device = currentDevice.value
  if (device && device.onlineStatus === 1) startCellPlay(0, device)
}

/** 切换布局：销毁全部播放器，保留已绑定设备并自动重播在线设备 */
const handleLayoutChange = () => {
  stopAllPlayers()
  seqMap.clear()
  cells.value = buildCells(layoutMode.value, cells.value)
  activeCell.value = 0
  cells.value.forEach((cell, idx) => {
    if (cell.device && cell.device.onlineStatus === 1) startCellPlay(idx, cell.device)
  })
}

/** 单路全屏 */
const fullscreenSingle = () => {
  playerBoxRef.value?.requestFullscreen?.()
}

/** 双击格子全屏（FR-4.2） */
const fullscreenCell = (idx: number) => {
  cellBoxEls.get(idx)?.requestFullscreen?.()
}

/** 格内截图并下载（FR-4.2） */
const snapshotCell = (idx: number) => {
  const video = videoEls.get(idx)
  const device = cells.value[idx]?.device
  if (!video || !device) return
  const canvas = document.createElement('canvas')
  canvas.width = video.videoWidth || 1280
  canvas.height = video.videoHeight || 720
  canvas.getContext('2d')?.drawImage(video, 0, 0, canvas.width, canvas.height)
  const link = document.createElement('a')
  link.href = canvas.toDataURL('image/png')
  link.download = `snapshot_${device.deviceId}_${Date.now()}.png`
  link.click()
}

/** 回放入口（FR-4.2：视频平台回放接口对接后开放） */
const openPlayback = () => {
  showAlertWarning(`${t('设备')}「${currentDevice.value?.deviceName || currentDevice.value?.deviceId}」${t('的录像回放功能将在视频平台回放接口对接后开放（规划于 P5 阶段）')}`, t('视频回放'))
}

// =========== 生命周期 ===========
onMounted(async () => {
  loadDevices()
  loadGroups()
  // 支持设备列表页跳转自动选中播放（query.deviceId）
  const deviceId = route.query.deviceId as string
  if (deviceId) {
    deviceQuery.value.searchValue = deviceId
    await loadDevices()
    const target = deviceList.value.find((d) => d.deviceId === deviceId) || deviceList.value[0]
    if (target) handleClickDevice(target)
  }
})

onBeforeUnmount(() => {
  stopAllPlayers()
})
</script>
