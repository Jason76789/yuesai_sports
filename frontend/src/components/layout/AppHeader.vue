<template>
  <header class="app-header">
    <div class="header-left">
      <el-button class="mobile-nav-toggle" text circle aria-label="展开导航" @click="appStore.toggleSidebar()"><el-icon><Expand /></el-icon></el-button>
      <span class="meet-name">{{ appStore.currentMeetName }}</span>
      <StatusTag v-if="appStore.currentMeetStatus" :value="appStore.currentMeetStatus" />
      <span v-if="dateRange !== '—'" class="helper-text header-date">比赛日期：{{ dateRange }}</span>
    </div>
    <div class="header-right">
      <el-tooltip content="通知公告" placement="bottom">
        <el-badge :value="1" :hidden="true" class="notice-badge">
          <el-button text circle aria-label="通知公告" @click="appStore.openAnnouncementDrawer()"><el-icon class="notice-icon"><Bell /></el-icon></el-button>
        </el-badge>
      </el-tooltip>
      <el-divider direction="vertical" />
      <el-dropdown @command="onCommand" trigger="click">
        <button type="button" class="user-chip" aria-label="账户菜单">
          <el-avatar :size="32" class="user-avatar">{{ avatarText }}</el-avatar>
          <span class="user-label">{{ roleLabel(userStore.user || {}) }}</span>
          <el-icon class="user-arrow"><ArrowDown /></el-icon>
        </button>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="profile">
              <el-icon><User /></el-icon>个人中心
            </el-dropdown-item>
            <el-dropdown-item command="logout" divided>
              <el-icon><SwitchButton /></el-icon>退出登录
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </header>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { useAppStore } from '@/stores/app'
import { roleLabel, formatDate } from '@/utils/format'
import StatusTag from '@/components/common/StatusTag.vue'

const router = useRouter()
const userStore = useUserStore()
const appStore = useAppStore()

const avatarText = computed(() => (userStore.realName || '跃').slice(0, 1))

const dateRange = computed(() => {
  const meet = appStore.currentMeet
  if (!meet) return '—'
  const start = formatDate(meet.competitionStart)
  const end = formatDate(meet.competitionEnd)
  return start === end ? start : `${start} ~ ${end}`
})

async function onCommand(command) {
  if (command === 'profile') {
    router.push('/profile')
  } else if (command === 'logout') {
    try {
      await ElMessageBox.confirm('确定退出登录吗？', '提示', {
        type: 'warning',
        confirmButtonText: '退出',
        cancelButtonText: '取消',
      })
      await userStore.logout()
      router.push('/login')
    } catch (e) {
      // 用户取消，不处理
    }
  }
}
</script>

<style scoped>
.app-header {
  height: var(--header-height);
  flex: 0 0 var(--header-height);
  background: var(--color-bg-card);
  border-bottom: 1px solid var(--color-divider);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--space-6);
  gap: var(--space-4);
}
.header-left,
.header-right {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  min-width: 0;
}
.meet-name {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
  white-space: nowrap;
}
.header-date {
  white-space: nowrap;
}
.notice-icon {
  font-size: 20px;
  color: var(--color-text-primary);
  cursor: pointer;
}
.notice-icon:hover {
  color: var(--color-accent);
}
.user-chip {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  cursor: pointer;
  border: 0;
  padding: 4px;
  background: transparent;
  font-family: inherit;
}
.user-avatar {
  background: var(--color-primary);
  color: #fff;
}
.user-label {
  font-size: 14px;
  color: var(--color-text-primary);
  white-space: nowrap;
}
.user-arrow {
  font-size: 12px;
  color: var(--color-text-muted);
}

.mobile-nav-toggle { display: none; }
@media (max-width: 1024px) { .header-date { display: none; } }
@media (max-width: 768px) { .mobile-nav-toggle { display: inline-flex; } }
@media (max-width: 640px) {
 .app-header { padding: 0 12px; gap: 8px; }
 .meet-name { overflow: hidden; text-overflow: ellipsis; font-size: 13px; }
 .header-left { flex: 1; gap: 4px; overflow: hidden; }
 .header-right { gap: 4px; flex-shrink: 0; }
 .user-label, .user-arrow, .header-right > .el-divider { display: none; }
}
</style>
