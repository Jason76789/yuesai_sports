<template>
  <div class="page-content">
    <PageHeader title="项目列表" description="按性别组别浏览可报名项目，报名前请确认名额与时段冲突">
      <div class="header-kpi">
        本人有效报名：<b>{{ myValidCount }}</b> / {{ maxEvents }}
      </div>
    </PageHeader>

    <div class="app-card">
      <div class="toolbar">
        <el-radio-group v-model="genderFilter" @change="applyFilter">
          <el-radio-button value="">全部组别</el-radio-button>
          <el-radio-button value="MALE">男子组</el-radio-button>
          <el-radio-button value="FEMALE">女子组</el-radio-button>
        </el-radio-group>
        <div class="spacer"></div>
        <el-input v-model="keyword" placeholder="搜索项目名称" clearable style="width: 220px" />
      </div>

      <el-table :data="filteredEvents" v-loading="loading" border style="width: 100%">
        <el-table-column prop="name" label="项目名称" min-width="160" />
        <el-table-column label="组别" width="90" align="center">
          <template #default="{ row }">{{ genderText(row.genderGroup) }}</template>
        </el-table-column>
        <el-table-column label="类别" width="90" align="center">
          <template #default="{ row }">{{ eventTypeText(row.type) }}</template>
        </el-table-column>
        <el-table-column label="预计时段" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.expectedStart) }}</template>
        </el-table-column>
        <el-table-column label="报名人数" min-width="130" align="center">
          <template #default="{ row }">{{ row.registeredCount ?? 0 }} / {{ row.totalLimit ?? '—' }}</template>
        </el-table-column>
        <el-table-column label="本院已报/限额" min-width="140" align="center">
          <template #default="{ row }">{{ row.deptRegisteredCount ?? 0 }} / {{ row.departmentLimit ?? '—' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120" align="right" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="goDetail(row)">查看详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <EmptyState v-if="!loading && !filteredEvents.length" description="暂无可报名项目" />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import { listEvents } from '@/api/event'
import { myRegistrations } from '@/api/registration'
import { useAppStore } from '@/stores/app'
import { genderText, eventTypeText, formatDateTime } from '@/utils/format'

const router = useRouter()
const appStore = useAppStore()

const loading = ref(false)
const events = ref([])
const myList = ref([])
const genderFilter = ref('')
const keyword = ref('')

const myValidCount = computed(() => myList.value.filter((r) => ['PENDING_LEADER', 'PENDING_ADMIN', 'APPROVED'].includes(r.status)).length)
const maxEvents = computed(() => appStore.currentMeet?.maxEventsPerAthlete || 2)

const filteredEvents = computed(() => events.value.filter((e) => {
  const genderOk = !genderFilter.value || e.genderGroup === genderFilter.value
  const keywordOk = !keyword.value || (e.name || '').includes(keyword.value)
  return genderOk && keywordOk
}))

function applyFilter() {
  // 数据已在本地，computed 自动过滤
}

function goDetail(row) {
  router.push(`/events/${row.id}`)
}

async function loadData() {
  if (!appStore.currentMeetId) return
  loading.value = true
  try {
    const [eventData, mineData] = await Promise.all([
      listEvents(appStore.currentMeetId),
      myRegistrations({ meetId: appStore.currentMeetId }).catch(() => []),
    ])
    events.value = Array.isArray(eventData) ? eventData : eventData?.records || []
    myList.value = Array.isArray(mineData) ? mineData : mineData?.records || []
  } catch (e) {
    events.value = []
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.header-kpi {
  font-size: 14px;
  color: var(--color-text-muted);
}
.header-kpi b {
  color: var(--color-accent);
  font-size: 18px;
}
</style>
