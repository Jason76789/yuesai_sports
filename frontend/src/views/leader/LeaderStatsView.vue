<template>
  <div class="page-content" v-loading="loading">
    <PageHeader title="本院统计" description="本院报名人数、审核状态分布与本院各项目报名分布">
      <el-button type="primary" plain @click="router.push('/leader/review')">前往本院报名审核</el-button>
    </PageHeader>

    <el-row :gutter="16" class="mb-4">
      <el-col :span="8"><div class="kpi-card">
        <span class="kpi-label">本院报名总数</span><span class="kpi-value">{{ overview.totalRegistrations ?? 0 }}</span>
      </div></el-col>
      <el-col :span="8"><div class="kpi-card">
        <span class="kpi-label">待本院初审</span><span class="kpi-value" style="color:var(--color-warning)">{{ overview.pendingLeader ?? 0 }}</span>
      </div></el-col>
      <el-col :span="8"><div class="kpi-card">
        <span class="kpi-label">已通过复核</span><span class="kpi-value" style="color:var(--color-success)">{{ overview.approved ?? 0 }}</span>
      </div></el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :span="10">
        <div class="app-card">
          <h3 class="section-title">本院报名审核状态分布</h3>
          <DoughnutChart :data="statusData" title="状态分布" height="300px" />
        </div>
      </el-col>
      <el-col :span="14">
        <div class="app-card">
          <h3 class="section-title">本院各项目有效报名人数</h3>
          <BarChart :option="eventBarOption" height="300px" />
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="mt-4">
      <el-col :span="24">
        <div class="app-card">
          <div class="toolbar">
            <h3 class="section-title" style="margin:0">待办提醒</h3>
            <div class="spacer"></div>
            <el-button type="primary" link @click="router.push('/leader/review')">前往本院报名审核 →</el-button>
          </div>
          <p class="helper-text">
            当前有 <b style="color:var(--color-accent)">{{ overview.pendingLeader ?? 0 }}</b> 条报名等待本院初审，
            请及时完成审核以便进入管理员复核环节。
          </p>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import PageHeader from '@/components/common/PageHeader.vue'
import DoughnutChart from '@/components/charts/DoughnutChart.vue'
import BarChart from '@/components/charts/BarChart.vue'
import { meetStatistics } from '@/api/statistics'
import { leaderRegistrations } from '@/api/registration'
import { useAppStore } from '@/stores/app'
import { statusText } from '@/utils/format'

const router = useRouter()
const appStore = useAppStore()

const loading = ref(false)
const overview = reactive({})
const registrations = ref([])

const statusData = computed(() => {
  const dist = overview.reviewDistribution || overview.statusDistribution || {}
  const keys = ['PENDING_LEADER', 'PENDING_ADMIN', 'APPROVED', 'REJECTED', 'WITHDRAWN']
  return keys.filter((k) => dist[k] > 0).map((k) => ({ name: statusText(k), value: dist[k] }))
})

const eventBarOption = computed(() => {
  const dist = overview.eventDistribution || {}
  const names = Object.keys(dist)
  return {
    xAxis: { type: 'category', data: names, axisLabel: { interval: 0, rotate: names.length > 5 ? 25 : 0 } },
    yAxis: { type: 'value', name: '人数' },
    series: [{ type: 'bar', data: names.map((n) => dist[n]), barMaxWidth: 40, itemStyle: { borderRadius: [4, 4, 0, 0] } }],
  }
})

async function loadData() {
  if (!appStore.currentMeetId) return
  loading.value = true
  try {
    const [statData, regData] = await Promise.all([
      meetStatistics(appStore.currentMeetId).catch(() => ({})),
      leaderRegistrations({}).catch(() => []),
    ])
    Object.assign(overview, statData || {})
    registrations.value = Array.isArray(regData) ? regData : regData?.records || []

    // 若后端未提供项目分布，则从本院报名列表本地聚合
    if (!overview.eventDistribution) {
      const local = {}
      registrations.value.forEach((r) => {
        if (['PENDING_LEADER', 'PENDING_ADMIN', 'APPROVED'].includes(r.status)) {
          local[r.eventName || '未命名项目'] = (local[r.eventName || '未命名项目'] || 0) + 1
        }
      })
      overview.eventDistribution = local
    }
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>
