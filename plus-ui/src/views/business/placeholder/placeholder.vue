<!-- 通用占位页（P1 菜单规划阶段使用，P2-P4 实现真实页面后替换菜单指向） -->
<template>
  <div class="placeholder-page">
    <el-card shadow="never">
      <el-empty :image-size="160">
        <template #description>
          <p class="m-0 text-4 font-bold">功能建设中</p>
          <p class="mt-2 mb-0 text-3 opacity-70">该功能已纳入平台规划，页面将在后续迭代中上线</p>
        </template>
      </el-empty>
    </el-card>
  </div>
</template>

<script setup lang="ts" name="Placeholder">
// 占位页无业务逻辑
</script>

<style lang="scss" scoped>
.placeholder-page {
  padding: 40px 20px;

  :deep(.el-card__body) {
    padding: 60px 20px;
  }
}
</style>
