import { ref, onMounted, onBeforeUnmount } from 'vue'

/**
 * 实时时钟 composable
 * 返回当前时间字符串（YYYY-MM-DD HH:mm:ss），自动每秒刷新，卸载时自动清理定时器
 */
export function useClock() {
  const now = ref(formatNow())

  function formatNow() {
    const d = new Date()
    const pad = (n: number) => String(n).padStart(2, '0')
    return (
      `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ` +
      `${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
    )
  }

  function update() {
    now.value = formatNow()
  }

  let timer: ReturnType<typeof setInterval> | null = null
  onMounted(() => {
    timer = setInterval(update, 1000)
  })
  onBeforeUnmount(() => {
    if (timer) clearInterval(timer)
  })

  return { now }
}
