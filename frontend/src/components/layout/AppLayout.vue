<template>
  <div class="app-layout">
    <SideMenu />
    <div class="main-column">
      <AppHeader />
      <main class="content-area">
        <slot />
      </main>
    </div>
    <AnnouncementDrawer />
  </div>
</template>

<script setup>
import { onMounted, onBeforeUnmount } from 'vue'
import SideMenu from './SideMenu.vue'
import AppHeader from './AppHeader.vue'
import AnnouncementDrawer from '@/components/common/AnnouncementDrawer.vue'
import { useAppStore } from '@/stores/app'
import { useUserStore } from '@/stores/user'

const appStore = useAppStore()
const userStore = useUserStore()

const mobileViewport = window.matchMedia('(max-width: 768px)')
function syncMobileNavigation() {
  if (mobileViewport.matches && !appStore.sidebarCollapsed) appStore.toggleSidebar()
}
onBeforeUnmount(() => mobileViewport.removeEventListener('change', syncMobileNavigation))
onMounted(() => {
  syncMobileNavigation()
  mobileViewport.addEventListener('change', syncMobileNavigation)
  // 静默恢复赛事上下文；失败不影响页面渲染（后端未启动时仍可查看骨架）
  appStore.loadMeets(true)
  if (!userStore.user) userStore.fetchMe(true)
})
</script>

<style scoped>
.app-layout {
  display: flex;
  height: 100vh;
  overflow: hidden;
  background: var(--color-bg-page);
}
.main-column {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  height: 100vh;
}
.content-area {
  flex: 1;
  overflow-y: auto;
  background: var(--color-bg-page);
}
</style>
