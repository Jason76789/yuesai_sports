<template>
  <el-drawer
    v-model="appStore.announcementDrawerVisible"
    title="通知公告"
    direction="rtl"
    size="440px"
    @open="loadAnnouncements"
  >
    <div v-loading="loading">
      <template v-if="list.length">
        <div v-for="item in list" :key="item.id" class="notice-item">
          <div class="notice-head">
            <span class="notice-title">{{ item.title }}</span>
            <span v-if="item.publishedAt" class="helper-text">{{ formatDateTime(item.publishedAt) }}</span>
          </div>
          <p class="notice-content">{{ item.content }}</p>
        </div>
      </template>
      <EmptyState v-else-if="!loading" description="暂无已发布公告" />
    </div>
  </el-drawer>
</template>

<script setup>
import { ref } from 'vue'
import { useAppStore } from '@/stores/app'
import { publishedAnnouncements } from '@/api/announcement'
import { formatDateTime } from '@/utils/format'
import EmptyState from './EmptyState.vue'

const appStore = useAppStore()
const loading = ref(false)
const list = ref([])

async function loadAnnouncements() {
  if (!appStore.currentMeetId) {
    list.value = []
    return
  }
  loading.value = true
  try {
    const data = await publishedAnnouncements(appStore.currentMeetId)
    list.value = Array.isArray(data) ? data : data?.records || []
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.notice-item {
  padding: var(--space-4) 0;
  border-bottom: 1px solid var(--color-divider);
}
.notice-head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  gap: var(--space-3);
  margin-bottom: var(--space-2);
}
.notice-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-primary);
}
.notice-content {
  font-size: 14px;
  color: var(--color-text-primary);
  line-height: 1.7;
  white-space: pre-wrap;
  margin: 0;
}
</style>
