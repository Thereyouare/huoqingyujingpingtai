<!-- 适用于不全屏的情况下保证一个容器的比例不受屏幕(浏览器window)大小影响 -->
<!-- filepath: vue3-migration/components/ScreenAdapter/index.vue -->
<template>
  <div ref="adapterRef" class="ScreenAdapter" :style="style">
    <slot />
  </div>
</template>

<script setup lang="ts">
/** ScreenAdapter 大屏缩放适配组件 */

const props = withDefaults(defineProps<{
  /** 设计稿宽度 */
  width: string | number
  /** 设计稿高度 */
  height: string | number
  /** 外边距 */
  outer?: number
}>(), {
  outer: 0
})

const emit = defineEmits<{
  scaleChange: [scale: number]
}>()

const adapterRef = ref<HTMLElement>()

const transform = ref('scale(1) translate(-50%, -50%)')

const style = computed(() => ({
  width: props.width + 'px',
  height: props.height + 'px',
  transform: transform.value
}))

/** 获取放大缩小比例（谁小把谁撑满） */
const getScale = (): number => {
  const ele = adapterRef.value?.parentNode as HTMLElement
  if (!ele) return 1
  const w = (ele.getBoundingClientRect().width - props.outer) / Number(props.width)
  const h = (ele.getBoundingClientRect().height - props.outer) / Number(props.height)
  return w < h ? w : h
}

/** 设置比例 */
const setScale = () => {
  const scale = getScale()
  transform.value = 'scale(' + scale + ') translate(-50%, -50%)'
  emit('scaleChange', scale)
}

watch(style, () => {
  setScale()
}, { deep: true })

onMounted(() => {
  setScale()
})

defineExpose({ setScale })
</script>

<style lang="scss" scoped>
.ScreenAdapter {
  transform-origin: 0 0;
  position: absolute;
  // 配合translate(-50%, -50%) 进行居中
  left: 50%;
  top: 50%;
  transition: 0.3s;
}
</style>
