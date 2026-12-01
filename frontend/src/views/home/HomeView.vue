<template>
  <div class="page-content" v-loading="loading">
    <PageHeader title="赛事首页" :description="greeting">
      <el-button type="primary" plain :icon="Bell" @click="appStore.openAnnouncementDrawer()">通知公告</el-button>
    </PageHeader>

    <!-- 赛事阶段卡：状态胶囊为非交互样式 -->
    <el-row :gutter="16" class="mb-4">
      <el-col :span="24">
        <div class="app-card meet-banner">
          <div class="meet-banner-left">
            <div class="meet-title-row">
              <span class="meet-title">{{ meet.name || '暂无赛事' }}</span>
              <span class="status-pill">{{ statusText(meet.status) }}</span>
            </div>
            <div class="helper-text meet-meta">
              报名时间：{{ formatDateTime(meet.registrationStart) }} ~ {{ formatDateTime(meet.registrationEnd) }}
              &nbsp;|&nbsp; 比赛日期：{{ formatDate(meet.competitionStart) }} ~ {{ formatDate(meet.competitionEnd) }}
            </div>
          </div>
          <div class="meet-banner-right">
            <div class="helper-text">赛事阶段</div>
            <div class="stage-steps">
              <span v-for="(step, idx) in stages" :key="step.key" class="stage-step" :class="{ done: idx <= currentStageIndex, current: idx === currentStageIndex }">
                {{ step.label }}
              </span>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 按角色动态渲染快捷卡片 -->
    <el-row :gutter="16" class="mb-4">
      <template v-if="userStore.role === 'ATHLETE'">
        <el-col :span="8"><div class="kpi-card" @click="go('/my-registrations')">
          <span class="kpi-label">我的有效报名</span><span class="kpi-value">{{ stats.myRegistrations ?? 0 }}</span>
          <span class="kpi-hint">查看审核进度与驳回原因 →</span>
        </div></el-col>
        <el-col :span="8"><div class="kpi-card" @click="go('/events')">
          <span class="kpi-label">当前可报项目</span><span class="kpi-value">{{ stats.availableEvents ?? 0 }}</span>
          <span class="kpi-hint">去项目列表报名 →</span>
        </div></el-col>
        <el-col :span="8"><div class="kpi-card" @click="go('/results')">
          <span class="kpi-label">我的积分</span><span class="kpi-value">{{ stats.myPoints ?? '0' }}</span>
          <span class="kpi-hint">查看成绩与院系积分 →</span>
        </div></el-col>
      </template>

      <template v-else-if="userStore.role === 'LEADER'">
        <el-col :span="8"><div class="kpi-card" @click="go('/leader/review')">
          <span class="kpi-label">本院待初审</span><span class="kpi-value">{{ stats.pendingLeader ?? 0 }}</span>
          <span class="kpi-hint">前往本院报名审核 →</span>
        </div></el-col>
        <el-col :span="8"><div class="kpi-card" @click="go('/leader/stats')">
          <span class="kpi-label">本院报名人数</span><span class="kpi-value">{{ stats.deptRegistrations ?? 0 }}</span>
          <span class="kpi-hint">查看本院统计入口 →</span>
        </div></el-col>
        <el-col :span="8"><div class="kpi-card" @click="go('/schedule')">
          <span class="kpi-label">已发布赛程</span><span class="kpi-value">{{ stats.publishedGroups ?? 0 }}</span>
          <span class="kpi-hint">查看赛程查询 →</span>
        </div></el-col>
      </template>

      <template v-else>
        <el-col :span="6"><div class="kpi-card" @click="go('/admin/review')">
          <span class="kpi-label">待复核报名</span><span class="kpi-value">{{ stats.pendingAdmin ?? 0 }}</span>
          <span class="kpi-hint">前往报名复核 →</span>
        </div></el-col>
        <el-col :span="6"><div class="kpi-card" @click="go('/admin/schedule')">
          <span class="kpi-label">赛程状态</span><span class="kpi-value" style="font-size:20px">{{ statusText(meet.scheduleStatus) }}</span>
          <span class="kpi-hint">前往赛程管理 →</span>
        </div></el-col>
        <el-col :span="6"><div class="kpi-card" @click="go('/admin/meets')">
          <span class="kpi-label">本届报名人数</span><span class="kpi-value">{{ stats.totalRegistrations ?? 0 }}</span>
          <span class="kpi-hint">赛事待办与阶段进度 →</span>
        </div></el-col>
        <el-col :span="6"><div class="kpi-card" @click="go('/admin/results')">
          <span class="kpi-label">已发布项目</span><span class="kpi-value">{{ stats.publishedEvents ?? 0 }}</span>
          <span class="kpi-hint">前往成绩管理 →</span>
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
            <el-button link type="primary" @click="appStore.openAnnouncementDrawer()">查看更多 →</el-button>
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

const stages = [
  { key: 'DRAFT', label: '草稿' },
  { key: 'REGISTRATION', label: '报名中' },
  { key: 'CLOSED', label: '报名结束' },
  { key: 'RUNNING', label: '比赛中' },
  { key: 'FINISHED', label: '已结束' },
]
const currentStageIndex = computed(() => stages.findIndex((s) => s.key === meet.value.status))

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
.meet-banner {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
}
.meet-title-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 10px;
}
.meet-title {
  font-size: 20px;
  font-weight: 700;
}
.meet-meta {
  line-height: 1.8;
}
.stage-steps {
  display: flex;
  gap: 6px;
  margin-top: 8px;
  flex-wrap: wrap;
}
.stage-step {
  padding: 4px 10px;
  border-radius: var(--radius-small);
  background: var(--color-bg-page);
  color: var(--color-text-muted);
  font-size: 12px;
}
.stage-step.done {
  background: #eaf3f5;
  color: var(--color-primary);
}
.stage-step.current {
  background: var(--color-accent-soft);
  color: var(--color-accent);
  font-weight: 600;
}
.kpi-card {
  cursor: pointer;
  transition: transform 0.15s ease, box-shadow 0.15s ease;
}
.kpi-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 18px rgba(13, 74, 84, 0.14);
}
.announcement-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 0;
  border-bottom: 1px solid var(--color-divider);
}
.announcement-row:last-child {
  border-bottom: none;
}
.announcement-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--color-accent);
  flex: 0 0 6px;
}
.announcement-title {
  flex: 1;
}
</style>
