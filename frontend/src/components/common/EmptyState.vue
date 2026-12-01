<template>
  <div class="empty-state">
    <el-empty :image-size="90" :description="description">
      <slot />
    </el-empty>
  </div>
</template>

<script setup>
defineProps({
  description: { type: String, default: '暂无数据' },
})
</script>

<style scoped>
.empty-state {
  padding: var(--space-6) 0;
}
</style>
