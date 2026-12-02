<template>
  <div class="page-content home-page" v-loading="loading">
    <PageHeader title="赛事首页" :description="greeting">
      <el-button type="primary" plain :icon="Bell" @click="appStore.openAnnouncementDrawer()">通知公告</el-button>
    </PageHeader>

    <!-- 赛事阶段卡：状态胶囊为非交互样式 -->
    <el-row :gutter="16" class="mb-4">
      <el-col :span="24">
        <div class="app-card meet-banner">
          <div class="meet-banner-left">
            <div class="meet-eyebrow">当前赛事</div>
            <div class="meet-title-row">
              <span class="meet-title">{{ meet.name || '暂无赛事' }}</span>
              <span class="status-pill">{{ statusText(meet.status) }}</span>
            </div>
            <div class="helper-text meet-meta">
              报名时间：{{ formatDateTime(meet.registrationStart) }} ~ {{ formatDateTime(meet.registrationEnd) }}
              &nbsp;|&nbsp; 比赛日期：{{ formatDate(meet.competitionStart) }} ~ {{ formatDate(meet.competitionEnd) }}
            </div>
          </div>

        </div>
      </el-col>
    </el-row>

    <!-- 按角色动态渲染快捷卡片 -->
    <el-row :gutter="0" class="mb-4 metrics-row">
      <template v-if="userStore.role === 'ATHLETE'">
        <el-col :span="8"><div class="kpi-card" role="link" tabindex="0" @keydown.enter="$event.currentTarget.click()" @click="go('/my-registrations')">
          <span class="kpi-label">我的有效报名</span><span class="kpi-value">{{ stats.myRegistrations ?? 0 }}</span>
          <span class="kpi-hint">查看审核进度与驳回原因 </span>
        </div></el-col>
        <el-col :span="8"><div class="kpi-card" role="link" tabindex="0" @keydown.enter="$event.currentTarget.click()" @click="go('/events')">
          <span class="kpi-label">当前可报项目</span><span class="kpi-value">{{ stats.availableEvents ?? 0 }}</span>
          <span class="kpi-hint">去项目列表报名 </span>
        </div></el-col>
        <el-col :span="8"><div class="kpi-card" role="link" tabindex="0" @keydown.enter="$event.currentTarget.click()" @click="go('/results')">
          <span class="kpi-label">我的积分</span><span class="kpi-value">{{ stats.myPoints ?? '0' }}</span>
          <span class="kpi-hint">查看成绩与院系积分 </span>
        </div></el-col>
      </template>

      <template v-else-if="userStore.role === 'LEADER'">
        <el-col :span="8"><div class="kpi-card" role="link" tabindex="0" @keydown.enter="$event.currentTarget.click()" @click="go('/leader/review')">
          <span class="kpi-label">本院待初审</span><span class="kpi-value">{{ stats.pendingLeader ?? 0 }}</span>
          <span class="kpi-hint">前往本院报名审核 </span>
        </div></el-col>
        <el-col :span="8"><div class="kpi-card" role="link" tabindex="0" @keydown.enter="$event.currentTarget.click()" @click="go('/leader/stats')">
          <span class="kpi-label">本院报名人数</span><span class="kpi-value">{{ stats.deptRegistrations ?? 0 }}</span>
          <span class="kpi-hint">查看本院统计入口 </span>
        </div></el-col>
        <el-col :span="8"><div class="kpi-card" role="link" tabindex="0" @keydown.enter="$event.currentTarget.click()" @click="go('/schedule')">
          <span class="kpi-label">已发布赛程</span><span class="kpi-value">{{ stats.publishedGroups ?? 0 }}</span>
          <span class="kpi-hint">查看赛程查询 </span>
        </div></el-col>
      </template>

      <template v-else>
        <el-col :span="6"><div class="kpi-card" role="link" tabindex="0" @keydown.enter="$event.currentTarget.click()" @click="go('/admin/review')">
          <span class="kpi-label">待复核报名</span><span class="kpi-value">{{ stats.pendingAdmin ?? 0 }}</span>
          <span class="kpi-hint">前往报名复核 </span>
        </div></el-col>
        <el-col :span="6"><div class="kpi-card" role="link" tabindex="0" @keydown.enter="$event.currentTarget.click()" @click="go('/admin/schedule')">
          <span class="kpi-label">赛程状态</span><span class="kpi-value" style="font-size:20px">{{ statusText(meet.scheduleStatus) }}</span>
          <span class="kpi-hint">前往赛程管理 </span>
        </div></el-col>
        <el-col :span="6"><div class="kpi-card" role="link" tabindex="0" @keydown.enter="$event.currentTarget.click()" @click="go('/admin/meets')">
          <span class="kpi-label">本届报名人数</span><span class="kpi-value">{{ stats.totalRegistrations ?? 0 }}</span>
          <span class="kpi-hint">赛事待办与阶段进度 </span>
        </div></el-col>
        <el-col :span="6"><div class="kpi-card" role="link" tabindex="0" @keydown.enter="$event.currentTarget.click()" @click="go('/admin/results')">
          <span class="kpi-label">已发布项目</span><span class="kpi-value">{{ stats.publishedEvents ?? 0 }}</span>
          <span class="kpi-hint">前往成绩管理 </span>
        </div></el-col>
      </template>
    </el-row>

    <!-- 最新公告 -->
    <el-row :gutter="16">
      <el-col :span="24">
        <div class="app-card">
          <div class="toolbar">
            <h3 class="section-title" style="margin:0">最新公告</h3>
            <div class="spacer"></div>
            <el-button link type="primary" @click="appStore.openAnnouncementDrawer()">查看更多 </el-button>
          </div>
          <div v-if="announcements.length">
            <div v-for="item in announcements.slice(0, 5)" :key="item.id" class="announcement-row">
              <span class="announcement-dot"></span>
              <span class="announcement-title">{{ item.title }}</span>
              <span class="helper-text">{{ formatDateTime(item.publishedAt) }}</span>
            </div>
          </div>
          <EmptyState v-else description="暂无公告" />
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Bell } from '@element-plus/icons-vue'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import { useUserStore } from '@/stores/user'
import { useAppStore } from '@/stores/app'
import { meetStatistics } from '@/api/statistics'
import { publishedAnnouncements } from '@/api/announcement'
import { statusText, formatDateTime, formatDate, roleText } from '@/utils/format'

const router = useRouter()
const userStore = useUserStore()
const appStore = useAppStore()

const loading = ref(false)
const stats = reactive({})
const announcements = ref([])

const meet = computed(() => appStore.currentMeet || {})
const greeting = computed(() => `${roleText(userStore.role)}，${userStore.realName || '同学'}，欢迎回来`)

function go(path) {
  router.push(path)
}

async function loadData() {
  if (!appStore.currentMeetId) return
  loading.value = true
  try {
    const [statData, noticeData] = await Promise.all([
      meetStatistics(appStore.currentMeetId).catch(() => ({})),
      publishedAnnouncements(appStore.currentMeetId).catch(() => []),
    ])
    Object.assign(stats, statData || {})
    announcements.value = Array.isArray(noticeData) ? noticeData : noticeData?.records || []
  } finally {
    loading.value = false
  }
}

watch(() => appStore.currentMeetId, (id) => { if (id) loadData() })
onMounted(loadData)
</script>

<style scoped>
.home-page { padding-top: 36px; }
.meet-banner { padding: 32px 0 36px; border: 0; border-top: 1px solid var(--color-divider); border-bottom: 1px solid var(--color-divider); border-radius: 0; box-shadow: none; background: transparent; }
.meet-eyebrow { color: var(--color-text-muted); font-size: 12px; margin-bottom: 16px; }
.meet-title-row { display: flex; align-items: center; gap: 16px; flex-wrap: wrap; }
.meet-title { font-size: clamp(24px, 2.6vw, 36px); font-weight: 500; letter-spacing: -1px; line-height: 1.4; }
.meet-meta { margin-top: 20px; font-size: 12px; line-height: 2; }
.home-page .mb-4 { margin-bottom: 32px; }
.metrics-row { border-bottom: 1px solid var(--color-divider); padding: 4px 0 32px; }
.kpi-card { background: transparent; border: 0; border-right: 1px solid var(--color-divider); border-radius: 0; box-shadow: none; padding: 0 28px; min-height: 120px; gap: 16px; cursor: pointer; transition: background .18s; }
.metrics-row > .el-col:first-child .kpi-card { padding-left: 0; }
.metrics-row > .el-col:last-child .kpi-card { border-right: 0; }
.kpi-card:hover { background: var(--color-nav); }
.kpi-card .kpi-value { font-size: 38px; font-weight: 500; color: var(--color-text-primary); }
.kpi-card .kpi-label { font-size: 12px; }
.kpi-card .kpi-hint { font-size: 11px; margin-top: auto; color: var(--color-text-muted); }
.home-page .el-row:last-child .app-card { border: 0; padding: 8px 0; box-shadow: none; }
.announcement-row { display: flex; align-items: center; gap: 16px; border-bottom: 1px solid var(--color-divider); padding: 24px 0; }
.announcement-title { flex: 1; font-size: 14px; }
.announcement-dot { display: none; }
@media(max-width:1024px) { .kpi-card { padding: 0 16px; } }
@media(max-width:640px) { .metrics-row { row-gap: 0 !important; } .metrics-row > .el-col { flex-basis: 50% !important; max-width: 50% !important; } .kpi-card { min-height: 144px; padding: 20px 12px !important; border: 0; } .meet-banner { padding: 24px 0; } .meet-title { font-size: 25px; } .announcement-row { flex-wrap: wrap; gap: 8px; } .announcement-title { flex-basis: 100%; } }
</style>
