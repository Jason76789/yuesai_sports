<template>
  <div class="page-header">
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
  margin-bottom: var(--space-6);
  flex-wrap: wrap;
}
.header-text {
  min-width: 0;
}
.title {
  font-size: var(--font-title);
  font-weight: 500;
  color: var(--color-text-primary);
  margin: 0;
  line-height: 1.3;
  letter-spacing: -0.7px;
}
.description {
  font-size: var(--font-helper);
  color: var(--color-text-muted);
  margin: 4px 0 0;
}
.header-extra {
  margin-left: auto;
}
@media (max-width: 640px) { .title { font-size: 24px; } .header-extra { margin-left: 0; width: 100%; } }
</style>
