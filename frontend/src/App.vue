<template>
  <!-- 登录页使用独立全屏布局；其余页面统一由 AppLayout 外壳包裹 -->
  <router-view v-if="route.meta.public" />
  <AppLayout v-else>
    <router-view />
  </AppLayout>
</template>

<script setup>
import { useRoute } from 'vue-router'
import AppLayout from '@/components/layout/AppLayout.vue'

const route = useRoute()
</script>
