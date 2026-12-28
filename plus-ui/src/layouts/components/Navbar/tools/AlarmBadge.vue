<!-- FR-11 火情告警角标：红点显示今日告警数，点击跳转实时告警页 -->
<template>
  <el-tooltip :content="t('火情告警通知')" effect="dark" placement="bottom">
    <div class="flex-center h-full px-1">
      <div
        class="navbar-tool-item flex-center w-9 h-9 rounded-2 cursor-pointer"
        :class="{ 'alarm-blinking': fireAlarmCount > 0 }"
        @click="goAlarmPage"
      >
        <el-badge :value="fireAlarmCount > 0 ? fireAlarmCount : ''" :max="99" :offset="[-4, 6]" :hidden="fireAlarmCount === 0">
          <Icon code="alert" size="md" />
        </el-badge>
      </div>
    </div>
  </el-tooltip>
</template>

<script setup lang="ts" name="AlarmBadge">
import { fireAlarmCount } from '@/composables/useAlarmNotify'
import router from '@/router/router'

const { t } = useI18n()

const goAlarmPage = () => {
  fireAlarmCount.value = 0
  router.push('/fireManage/realtimeAlarm')
}
</script>

<style lang="scss" scoped>
/* 有未处理告警时图标红色闪烁提醒 */
.alarm-blinking {
  color: var(--el-color-danger);
  animation: alarm-blink 1s ease-in-out infinite;
}

@keyframes alarm-blink {
  0%,
  100% {
    opacity: 1;
  }
  50% {
    opacity: 0.35;
  }
}
</style>
