<template>
  <div class="page-header">
    <span class="accent-bar"></span>
    <div class="header-text">
      <h1 class="title">{{ title }}</h1>
      <p v-if="description" class="description">{{ description }}</p>
    </div>
    <div class="header-extra"><slot /></div>
  </div>
</template>

<script setup>
defineProps({
  title: { type: String, required: true },
  description: { type: String, default: '' },
})
</script>

<style scoped>
.page-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: var(--space-5);
}
.accent-bar {
  width: 4px;
  align-self: stretch;
  min-height: 36px;
  background: var(--color-accent);
  border-radius: 2px;
  flex: 0 0 4px;
}
.header-text {
  min-width: 0;
}
.title {
  font-size: var(--font-title);
  font-weight: 700;
  color: var(--color-text-primary);
  margin: 0;
  line-height: 1.3;
}
.description {
  font-size: var(--font-helper);
  color: var(--color-text-muted);
  margin: 4px 0 0;
}
.header-extra {
  margin-left: auto;
}
</style>
