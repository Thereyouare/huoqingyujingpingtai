<!-- 视频抽帧测试 -->
<template>
  <div>
    <!-- 抽帧测试区域 -->
    <el-card shadow="hover" class="mb-4">
      <template #header>
        <div class="flex items-center justify-between">
          <span class="text-lg font-bold">视频抽帧测试</span>
    <el-tag type="info">设备号 / RTSP / RTMP / MP4 拉流 → 抽帧 → 图片展示 + HTTP-FLV 实时播放</el-tag>
        </div>
      </template>

    <!-- HTTP-FLV 实时视频播放区域 -->
    <el-divider content-position="left">HTTP-FLV 实时视频</el-divider>
    <div class="mb-4">
      <el-row :gutter="20">
        <el-col :span="6">
          <el-input v-model="flvPlayerUrl" placeholder="输入 HTTP-FLV 流地址 (http://ip:port/live/x.flv)" clearable @keyup.enter="playFlv">
            <template #prepend>FLV地址</template>
          </el-input>
        </el-col>
        <el-col :span="4">
          <el-button type="success" icon="VideoPlay" @click="playFlv" :disabled="!flvPlayerUrl">播放</el-button>
          <el-button type="danger" icon="VideoPause" @click="stopFlv" class="ml-2">停止</el-button>
        </el-col>
        <el-col :span="6" v-if="result?.flvUrl">
          <el-button type="warning" plain icon="Link" @click="useResultFlvUrl">使用抽帧返回的FLV地址</el-button>
        </el-col>
      </el-row>
      <div class="mt-3 flex justify-center" style="background: #000; border-radius: 4px; padding: 10px;">
        <video
          ref="flvVideoRef"
          style="max-width: 800px; width: 100%; max-height: 450px;"
          muted
          controls
        />
      </div>
      <div v-if="flvError" class="mt-2">
        <el-alert :title="flvError" type="error" show-icon :closable="false" />
      </div>
    </div>

      <!-- 模式切换 -->
      <el-radio-group v-model="grabMode" class="mb-4" @change="handleModeChange">
        <el-radio-button label="device">通过设备号获取流地址</el-radio-button>
        <el-radio-button label="manual">手动输入流地址</el-radio-button>
      </el-radio-group>

      <!-- 抽帧表单 -->
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" class="mb-4">
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="设备编号" prop="deviceCode">
              <el-input v-model="form.deviceCode" placeholder="请输入设备编号" clearable />
            </el-form-item>
          </el-col>
          <el-col v-if="grabMode === 'device'" :span="6">
            <el-form-item label="租户标识" prop="memberkey">
              <el-input v-model="deviceForm.memberkey" placeholder="留空使用默认配置" clearable />
            </el-form-item>
          </el-col>
          <el-col v-if="grabMode === 'device'" :span="5">
            <el-form-item label="流类型" prop="streamType">
              <el-select v-model="deviceForm.streamType" placeholder="请选择流类型">
                <el-option label="HTTP-FLV" value="flv" />
                <el-option label="RTMP" value="rtmp" />
                <el-option label="RTSP" value="rtsp" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col v-if="grabMode === 'device'" :span="4">
            <el-form-item label="抽帧次数（次）" prop="grabCount">
              <el-input-number v-model="deviceForm.grabCount" :min="1" :max="100" :step="1" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col v-if="grabMode === 'device'" :span="4">
            <el-form-item label="间隔(秒)" prop="intervalSeconds">
              <el-input-number v-model="deviceForm.intervalSeconds" :min="1" :max="3600" :step="1" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col v-if="grabMode === 'manual'" :span="5">
            <el-form-item label="流类型" prop="streamType">
              <el-select v-model="form.streamType" placeholder="请选择流类型" @change="handleStreamTypeChange">
                <el-option label="RTSP" value="rtsp" />
                <el-option label="RTMP" value="rtmp" />
                <el-option label="MP4文件" value="mp4" />
              <el-option label="HTTP-FLV" value="flv" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col v-if="grabMode === 'manual'" :span="11">
            <el-form-item label="流地址" prop="rtspUrl">
              <el-input v-model="form.rtspUrl" :placeholder="urlPlaceholder" clearable />
            </el-form-item>
          </el-col>
          <el-col :span="4" v-if="grabMode === 'manual'">
            <el-form-item label="抽帧次数（次）" prop="grabCount">
              <el-input-number v-model="form.grabCount" :min="1" :max="100" :step="1" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="4" v-if="grabMode === 'manual'">
            <el-form-item label="间隔(秒)" prop="intervalSeconds">
              <el-input-number v-model="form.intervalSeconds" :min="1" :max="3600" :step="1" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="4" v-if="grabMode === 'manual'">
            <el-form-item label-width="0">
              <el-button type="primary" :loading="loading" icon="VideoCamera" @click="handleGrab">
                测试抽帧
              </el-button>
            </el-form-item>
          </el-col>
          <el-col :span="4" v-if="grabMode === 'device'">
            <el-form-item label-width="0">
              <el-button type="primary" :loading="loading" icon="VideoCamera" @click="handleGrabByDevice">
                设备号抽帧
              </el-button>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>

      <!-- 结果展示区 -->
      <el-divider content-position="left">抽帧结果</el-divider>

      <!-- 加载中 -->
      <div v-if="loading" class="flex justify-center items-center py-20">
        <el-icon class="is-loading" :size="40">
          <Loading />
        </el-icon>
        <span class="ml-3 text-gray-500">正在拉流抽帧，请稍候...</span>
      </div>

      <!-- 空状态 -->
      <el-empty v-else-if="!result" description="暂无抽帧结果，请填写信息后点击测试抽帧" />

      <!-- 结果展示 -->
      <div v-else>
        <el-alert
          :title="result.success ? '抽帧成功' : '抽帧失败'"
          :type="result.success ? 'success' : 'error'"
          :description="result.success ? `设备: ${result.deviceCode} | 抽帧时间: ${result.grabTime}` : result.errorMessage"
          show-icon
          class="mb-4"
        />
        <div v-if="result.streamUrl" class="mb-4">
          <el-descriptions :column="1" border>
            <el-descriptions-item label="视频流地址">
          <el-tag type="warning" size="small" class="mr-2">RTMP</el-tag>
              <span class="text-sm text-gray-700 break-all">{{ result.streamUrl }}</span>
            </el-descriptions-item>
          <el-descriptions-item v-if="result.flvUrl" label="FLV流地址">
            <el-tag type="success" size="small" class="mr-2">FLV</el-tag>
            <span class="text-sm text-gray-700 break-all">{{ result.flvUrl }}</span>
            <el-button link type="primary" size="small" class="ml-2" @click="useResultFlvUrl">播放此流</el-button>
          </el-descriptions-item>
          </el-descriptions>
        </div>
        <div v-if="result.success && result.imageBase64" class="flex justify-center">
          <el-image
            :src="'data:image/jpeg;base64,' + result.imageBase64"
            :preview-src-list="['data:image/jpeg;base64,' + result.imageBase64]"
            fit="contain"
            style="max-width: 800px; max-height: 500px; border: 1px solid #e4e7ed; border-radius: 4px"
            preview-teleported
          />
        </div>
      </div>
    </el-card>

    <!-- 抽帧记录列表 -->
    <el-card shadow="hover">
      <template #header>
        <div class="flex items-center justify-between">
          <span class="text-lg font-bold">抽帧记录列表</span>
          <el-button type="primary" plain icon="Refresh" @click="getList">刷新</el-button>
        </div>
      </template>

      <!-- 搜索栏 -->
      <el-form :inline="true" :model="queryParams" class="mb-4">
        <el-form-item label="设备编号">
          <el-input v-model="queryParams.deviceCode" placeholder="请输入设备编号" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="抽帧状态">
          <el-select v-model="queryParams.success" placeholder="全部" clearable style="width: 120px">
            <el-option label="成功" :value="1" />
            <el-option label="失败" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="AI告警">
          <el-select v-model="queryParams.aiHasAlarm" placeholder="全部" clearable style="width: 120px">
            <el-option label="有告警" :value="1" />
            <el-option label="无告警" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>

      <!-- 记录表格 -->
      <el-table v-loading="isLoading" :data="recordList" stripe>
        <el-table-column label="图片" prop="imageBase64" align="center" width="120">
          <template #default="{ row }">
            <el-image
              v-if="row.imageBase64"
              :src="'data:image/jpeg;base64,' + row.imageBase64"
              :preview-src-list="['data:image/jpeg;base64,' + row.imageBase64]"
              fit="cover"
              style="width: 80px; height: 60px; border: 1px solid #e4e7ed; border-radius: 4px; cursor: pointer"
              preview-teleported
            />
            <span v-else class="text-gray-400">无图片</span>
          </template>
        </el-table-column>
        <el-table-column label="设备编号" prop="deviceCode" align="center" min-width="120" show-overflow-tooltip />
        <el-table-column label="抽帧时间" prop="grabTime" align="center" width="160" />
        <el-table-column label="抽帧状态" prop="success" align="center" width="80">
          <template #default="{ row }">
            <el-tag :type="row.success === 1 ? 'success' : 'danger'" size="small">
              {{ row.success === 1 ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="图片来源" align="center" width="90">
          <template #default="{ row }">
            <el-tag :type="row.reuseHit === 1 ? 'warning' : 'success'" size="small">
              {{ row.reuseHit === 1 ? '复用' : '本次取流' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="AI识别状态" align="center" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.aiSuccess === null || row.aiSuccess === undefined" type="info" size="small">未识别</el-tag>
            <el-tag v-else-if="row.aiSuccess === 1" :type="row.aiHasAlarm === 1 ? 'danger' : 'success'" size="small">
              {{ row.aiHasAlarm === 1 ? '有告警' : '无告警' }}
            </el-tag>
            <el-tag v-else type="warning" size="small">识别失败</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="告警类型" prop="aiAlarmType" align="center" width="80">
          <template #default="{ row }">
            <el-tag v-if="row.aiAlarmType === 'fire'" type="danger" size="small">火灾</el-tag>
            <el-tag v-else-if="row.aiAlarmType === 'smoke'" type="warning" size="small">烟雾</el-tag>
            <el-tag v-else-if="row.aiAlarmType === 'light'" type="primary" size="small">灯光</el-tag>
            <span v-else class="text-gray-400">-</span>
          </template>
        </el-table-column>
        <el-table-column label="置信度" prop="aiConfidence" align="center" width="80">
          <template #default="{ row }">
            <span v-if="row.aiConfidence !== null && row.aiConfidence !== undefined">
              {{ (row.aiConfidence * 100).toFixed(1) }}%
            </span>
            <span v-else class="text-gray-400">-</span>
          </template>
        </el-table-column>
        <el-table-column label="AI识别时间" prop="aiRecognizeTime" align="center" width="160">
          <template #default="{ row }">
            <span v-if="row.aiRecognizeTime">{{ row.aiRecognizeTime }}</span>
            <span v-else class="text-gray-400">-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" fixed="right" width="180">
          <template #default="{ row }">
            <el-tooltip content="查看详情" placement="top">
              <el-button link type="primary" icon="View" @click="handleView(row)" />
            </el-tooltip>
            <el-tooltip content="AI识别" placement="top">
              <el-button
                link
                type="warning"
                icon="MagicStick"
                :loading="recognizingId === row.id"
                @click="handleRecognize(row)"
              >
                AI识别
              </el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <!-- 查看详情对话框 -->
    <AModal v-model="viewDialog.visible" :title="viewDialog.title" :show-footer="false" width="700px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="主键ID">{{ viewData.id }}</el-descriptions-item>
        <el-descriptions-item label="设备编号">{{ viewData.deviceCode || '-' }}</el-descriptions-item>
        <el-descriptions-item label="抽帧时间">{{ viewData.grabTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="抽帧状态">
          <el-tag :type="viewData.success === 1 ? 'success' : 'danger'" size="small">
            {{ viewData.success === 1 ? '成功' : '失败' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="视频流地址" :span="2">{{ viewData.streamUrl || '-' }}</el-descriptions-item>
        <el-descriptions-item label="失败原因" :span="2">{{ viewData.errorMessage || '-' }}</el-descriptions-item>
        <el-descriptions-item label="AI识别状态">
          <el-tag v-if="viewData.aiSuccess === null || viewData.aiSuccess === undefined" type="info" size="small">未识别</el-tag>
          <el-tag v-else-if="viewData.aiSuccess === 1" :type="viewData.aiHasAlarm === 1 ? 'danger' : 'success'" size="small">
            {{ viewData.aiHasAlarm === 1 ? '有告警' : '无告警' }}
          </el-tag>
          <el-tag v-else type="warning" size="small">识别失败</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="告警类型">{{ viewData.aiAlarmType || '-' }}</el-descriptions-item>
        <el-descriptions-item label="置信度">
          {{ viewData.aiConfidence !== null && viewData.aiConfidence !== undefined ? (viewData.aiConfidence * 100).toFixed(1) + '%' : '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="AI识别时间">{{ viewData.aiRecognizeTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="AI错误信息" :span="2">{{ viewData.aiErrorMsg || '-' }}</el-descriptions-item>
      </el-descriptions>
      <div v-if="viewData.imageBase64" class="mt-4 flex justify-center">
        <el-image
          :src="'data:image/jpeg;base64,' + viewData.imageBase64"
          :preview-src-list="['data:image/jpeg;base64,' + viewData.imageBase64]"
          fit="contain"
          style="max-width: 600px; max-height: 400px; border: 1px solid #e4e7ed; border-radius: 4px"
          preview-teleported
        />
      </div>
    </AModal>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { onBeforeUnmount, nextTick } from 'vue'
import flvjs from 'flv.js'
import { Loading } from '@element-plus/icons-vue'
import { testGrab, testGrabByDevice, getFrameGrabRecordList, getFrameGrabRecord, recognizeFrameGrabRecord } from '@/api/business/fire/frameGrab/frameGrabApi'
import type { FrameGrabBo, FrameGrabVo, DeviceGrabBo, FrameGrabRecordQuery, FrameGrabRecordVo, AiRecognizeVo } from '@/api/business/fire/frameGrab/frameGrabTypes'
import { useI18n } from 'vue-i18n'
import { showMsgSuccess, showMsgError } from '@/utils/modal'

const { t } = useI18n()

// 表单引用
const formRef = ref()

// =========== HTTP-FLV 视频播放相关 ===========
const flvVideoRef = ref<HTMLVideoElement>()
const flvPlayerUrl = ref('')
const flvError = ref('')
let flvPlayer: flvjs.Player | null = null

/** 播放 HTTP-FLV 流 */
const playFlv = () => {
  stopFlv()
  flvError.value = ''
  if (!flvPlayerUrl.value) {
    flvError.value = '请输入 FLV 流地址'
    return
  }
  if (!flvjs.isSupported()) {
    flvError.value = '当前浏览器不支持 FLV 播放'
    return
  }
  nextTick(() => {
    if (!flvVideoRef.value) return
    flvPlayer = flvjs.createPlayer({
      type: 'flv',
      url: flvPlayerUrl.value,
      isLive: true,
      cors: true
    })
    flvPlayer.on(flvjs.Events.ERROR, (errorType, errorDetail, errorInfo) => {
      flvError.value = `FLV播放错误: ${errorType} - ${errorDetail}`
      console.error('FLV Error:', errorType, errorDetail, errorInfo)
    })
    flvPlayer.attachMediaElement(flvVideoRef.value)
    flvPlayer.load()
    flvPlayer.play().catch((e) => {
      flvError.value = '播放失败: ' + e.message
    })
  })
}

/** 停止 FLV 播放 */
const stopFlv = () => {
  if (flvPlayer) {
    flvPlayer.pause()
    flvPlayer.unload()
    flvPlayer.detachMediaElement()
    flvPlayer.destroy()
    flvPlayer = null
  }
  flvError.value = ''
}

/** 使用抽帧结果返回的 FLV 地址 */
const useResultFlvUrl = () => {
  if (result.value?.flvUrl) {
    flvPlayerUrl.value = result.value.flvUrl
    playFlv()
  }
}

/** 页面卸载时清理播放器 */
onBeforeUnmount(() => {
  stopFlv()
})

const loading = ref(false)
const result = ref<FrameGrabVo | null>(null)

const grabMode = ref<'device' | 'manual'>('device')

const form = reactive<FrameGrabBo>({
  deviceCode: '',
  rtspUrl: '',
  grabCount: 1,
  intervalSeconds: 5,
  streamType: 'rtsp'
})

const deviceForm = reactive<DeviceGrabBo>({
  deviceCode: '',
  memberkey: '',
  streamType: 'flv',
  grabCount: 1,
  intervalSeconds: 5
})

/** 模式切换时同步设备编号 */
const handleModeChange = () => {
  deviceForm.deviceCode = form.deviceCode
}

/** 设备号抽帧 */
const handleGrabByDevice = async () => {
  if (!formRef.value) return
  deviceForm.deviceCode = form.deviceCode
  await formRef.value.validateField('deviceCode', async (valid: boolean) => {
    if (!valid) return

    loading.value = true
    result.value = null
    const [err, res] = await testGrabByDevice(deviceForm)
    if (err) {
      result.value = {
        success: false,
        errorMessage: (err as Error)?.message || '请求异常',
        deviceCode: deviceForm.deviceCode,
        grabTime: '',
        imageBase64: '',
        streamUrl: ''
      }
    } else {
      result.value = res
      // 抽帧成功后自动触发AI识别
      if (res.success) {
        if (res.recordIds && res.recordIds.length > 0) {
          // 多帧抽帧：逐帧触发AI识别
          autoRecognizeBatch(res.recordIds)
        } else if (res.recordId) {
          // 单帧抽帧
          autoRecognize(res.recordId)
        }
      }
    }
    loading.value = false
    // 抽帧后刷新列表
    getList()
  })
}

/** 根据流类型动态切换输入框提示 */
const urlPlaceholder = computed(() => {
  switch (form.streamType) {
    case 'rtmp':
      return 'rtmp://ip:port/live/stream'
    case 'mp4':
      return 'http://ip:port/video.mp4 或本地文件路径'
case 'flv':
  return 'http://ip:port/live/stream.flv'
    case 'rtsp':
    default:
      return 'rtsp://username:password@ip:port/stream'
  }
})

/** 流类型切换时清空已填地址 */
const handleStreamTypeChange = () => {
  form.rtspUrl = ''
}

const rules = computed(() => {
  const r: Record<string, any> = {
    deviceCode: [{ required: true, message: '请输入设备编号', trigger: 'blur' }]
  }
  if (grabMode.value === 'manual') {
    r.rtspUrl = [{ required: true, message: '请输入流地址', trigger: 'blur' }]
    r.streamType = [{ required: true, message: '请选择流类型', trigger: 'change' }]
  }
  return r
})

/** 测试抽帧 */
const handleGrab = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid: boolean) => {
    if (!valid) return

    loading.value = true
    result.value = null
    const [err, res] = await testGrab(form)
    if (err) {
      result.value = {
        success: false,
        errorMessage: (err as Error)?.message || '请求异常',
        deviceCode: form.deviceCode,
        grabTime: '',
        imageBase64: '',
        streamUrl: form.rtspUrl
      }
    } else {
      result.value = res
      // 抽帧成功后自动触发AI识别
      if (res.success) {
        if (res.recordIds && res.recordIds.length > 0) {
          // 多帧抽帧：逐帧触发AI识别
          autoRecognizeBatch(res.recordIds)
        } else if (res.recordId) {
          // 单帧抽帧
          autoRecognize(res.recordId)
        }
      }
    }
    loading.value = false
    // 抽帧后刷新列表
    getList()
  })
}

/** 抽帧成功后自动触发AI识别 */
const autoRecognize = async (recordId: number) => {
  const [err, data] = await recognizeFrameGrabRecord(recordId)
  if (err) {
    showMsgError('自动AI识别失败: ' + ((err as Error)?.message || '请求异常'))
  } else if (data) {
    if (data.success) {
      if (data.hasAlarm) {
        showMsgSuccess(`AI识别完成，检测到${data.alarmType === 'fire' ? '火灾' : data.alarmType === 'smoke' ? '烟雾' : '灯光'}告警，置信度: ${(data.confidence * 100).toFixed(1)}%`)
      } else {
        showMsgSuccess('AI识别完成，未检测到告警')
      }
    } else {
      showMsgError('AI识别失败: ' + (data.errorMsg || '未知错误'))
    }
  }
  // 刷新列表以显示最新识别结果
  getList()
}

/** 多帧抽帧后逐帧自动触发AI识别 */
const autoRecognizeBatch = async (recordIds: number[]) => {
  showMsgSuccess(`开始逐帧AI识别，共${recordIds.length}帧`)
  for (let i = 0; i < recordIds.length; i++) {
    const rid = recordIds[i]
    const [err, data] = await recognizeFrameGrabRecord(rid)
    if (err) {
      showMsgError(`第${i + 1}帧AI识别失败: ${((err as Error)?.message || '请求异常')}`)
    } else if (data) {
      if (data.success) {
        if (data.hasAlarm) {
          showMsgSuccess(`第${i + 1}帧识别完成，检测到${data.alarmType === 'fire' ? '火灾' : data.alarmType === 'smoke' ? '烟雾' : '灯光'}告警，置信度: ${(data.confidence * 100).toFixed(1)}%`)
        } else {
          showMsgSuccess(`第${i + 1}帧识别完成，未检测到告警`)
        }
      } else {
        showMsgError(`第${i + 1}帧AI识别失败: ${(data.errorMsg || '未知错误')}`)
      }
    }
  }
  // 全部识别完成后刷新列表
  getList()
}

// =========== 抽帧记录列表相关 ===========
const isLoading = ref(false)
const recordList = ref<FrameGrabRecordVo[]>([])
const total = ref(0)
const recognizingId = ref<number | null>(null)

const queryParams = ref<FrameGrabRecordQuery>({
  pageNum: 1,
  pageSize: 10,
  orderByColumn: 'id',
  isAsc: 'desc',
  deviceCode: undefined,
  success: undefined,
  aiHasAlarm: undefined,
  aiAlarmType: undefined,
  aiSuccess: undefined
})

/** 搜索 */
const handleQuery = () => {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置 */
const resetQuery = () => {
  queryParams.value.deviceCode = undefined
  queryParams.value.success = undefined
  queryParams.value.aiHasAlarm = undefined
  queryParams.value.aiAlarmType = undefined
  queryParams.value.aiSuccess = undefined
  handleQuery()
}

/** 查询列表 */
const getList = async () => {
  isLoading.value = true
  const [err, data] = await getFrameGrabRecordList(queryParams.value)
  if (!err) {
    recordList.value = data.records
    total.value = data.total
  }
  isLoading.value = false
}

// =========== 详情相关 ===========
const viewDialog = ref<DialogState>({
  visible: false,
  title: ''
})
const viewData = ref<FrameGrabRecordVo>({} as FrameGrabRecordVo)

/** 查看详情 */
const handleView = async (row: FrameGrabRecordVo) => {
  const [err, data] = await getFrameGrabRecord(row.id)
  if (!err) {
    viewData.value = data
    viewDialog.value.title = '抽帧记录详情'
    viewDialog.value.visible = true
  }
}

// =========== AI识别相关 ===========
/** 手动触发AI识别 */
const handleRecognize = async (row: FrameGrabRecordVo) => {
  recognizingId.value = row.id
  const [err, data] = await recognizeFrameGrabRecord(row.id)
  if (err) {
    showMsgError('AI识别失败: ' + (err as Error)?.message || '请求异常')
  } else if (data) {
    if (data.success) {
      if (data.hasAlarm) {
        showMsgSuccess(`AI识别完成，检测到${data.alarmType === 'fire' ? '火灾' : data.alarmType === 'smoke' ? '烟雾' : '灯光'}告警，置信度: ${(data.confidence * 100).toFixed(1)}%`)
      } else {
        showMsgSuccess('AI识别完成，未检测到告警')
      }
    } else {
      showMsgError('AI识别失败: ' + (data.errorMsg || '未知错误'))
    }
    // 刷新列表以显示最新识别结果
    getList()
  }
  recognizingId.value = null
}

/** 页面加载时查询列表 */
onMounted(() => {
  getList()
})
</script>
