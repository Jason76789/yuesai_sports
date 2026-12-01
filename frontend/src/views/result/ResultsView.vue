<template>
  <div class="page-content">
    <PageHeader title="成绩与积分" description="已发布项目成绩与院系团体积分，一站式查看">
      <el-select v-model="selectedEventId" placeholder="选择比赛项目" filterable style="width: 230px" @change="loadResults">
        <el-option v-for="e in events" :key="e.id" :label="e.name" :value="e.id" />
      </el-select>
    </PageHeader>

    <el-row :gutter="16">
      <!-- 左：项目成绩 -->
      <el-col :span="15">
        <div class="app-card" style="min-height: 420px">
          <div class="toolbar">
            <h3 class="section-title" style="margin:0">项目成绩</h3>
            <div class="spacer"></div>
            <StatusTag :value="resultsStatus" />
          </div>
          <el-table :data="results" v-loading="resultLoading" border style="width: 100%">
            <el-table-column prop="rankNo" label="名次" width="72" align="center">
              <template #default="{ row }">{{ row.rankNo ?? '—' }}</template>
            </el-table-column>
            <el-table-column prop="participantNo" label="参赛号" min-width="120" />
            <el-table-column prop="realName" label="姓名" min-width="100" />
            <el-table-column prop="departmentName" label="院系" min-width="130" />
            <el-table-column prop="score" label="成绩" min-width="100" align="center" />
            <el-table-column prop="points" label="积分" min-width="90" align="center" />
            <el-table-column label="备注" min-width="90" align="center">
              <template #default="{ row }">
                <span v-if="row.recordBroken" class="record-broken">破纪录</span>
                <StatusTag v-else-if="row.status && row.status !== 'NORMAL'" :value="row.status" />
                <span v-else class="helper-text">—</span>
              </template>
            </el-table-column>
          </el-table>
          <EmptyState v-if="!resultLoading && !results.length" description="该项目暂无已发布成绩" />
          <div v-if="results.length" class="helper-text mt-4">共 {{ results.length }} 条已发布成绩</div>
        </div>
      </el-col>

      <!-- 右：团体积分 + 柱状图 -->
      <el-col :span="9">
        <div class="app-card mb-4">
          <h3 class="section-title">院系团体积分</h3>
          <el-table :data="standings" v-loading="statsLoading" border style="width: 100%">
            <el-table-column prop="rank" label="名次" width="60" align="center">
              <template #default="{ row, $index }">{{ row.rank ?? $index + 1 }}</template>
            </el-table-column>
            <el-table-column prop="departmentName" label="院系" min-width="120" />
            <el-table-column prop="points" label="积分" min-width="90" align="center" />
          </el-table>
          <EmptyState v-if="!statsLoading && !standings.length" description="暂无已发布积分" />
        </div>
        <div class="app-card">
          <h3 class="section-title">各院系积分对比</h3>
          <BarChart :option="barOption" height="260px" :loading="statsLoading" />
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import PageHeader from '@/components/common/PageHeader.vue'
import StatusTag from '@/components/common/StatusTag.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import BarChart from '@/components/charts/BarChart.vue'
import { listEvents } from '@/api/event'
import { publishedResults } from '@/api/result'
import { standings as getStandings } from '@/api/statistics'
import { useAppStore } from '@/stores/app'

const appStore = useAppStore()

const events = ref([])
const selectedEventId = ref(null)
const results = ref([])
const standings = ref([])
const resultLoading = ref(false)
const statsLoading = ref(false)

const resultsStatus = computed(() => {
  const event = events.value.find((e) => e.id === selectedEventId.value)
  return event?.resultStatus || 'PUBLISHED'
})

const barOption = computed(() => ({
  xAxis: { type: 'category', data: standings.value.map((s) => s.departmentName), axisLabel: { interval: 0, rotate: standings.value.length > 4 ? 20 : 0 } },
  yAxis: { type: 'value', name: '积分' },
  series: [{ type: 'bar', data: standings.value.map((s) => Number(s.points) || 0), barMaxWidth: 42, itemStyle: { borderRadius: [4, 4, 0, 0] }, label: { show: true, position: 'top' } }],
}))

async function loadEvents() {
  if (!appStore.currentMeetId) return
  try {
    const data = await listEvents(appStore.currentMeetId)
    events.value = Array.isArray(data) ? data : data?.records || []
    if (!selectedEventId.value && events.value.length) {
      selectedEventId.value = events.value[0].id
      loadResults()
    }
  } catch (e) {
    events.value = []
  }
}

async function loadResults() {
  if (!selectedEventId.value) return
  resultLoading.value = true
  try {
    const data = await publishedResults(selectedEventId.value)
    results.value = Array.isArray(data) ? data : data?.records || []
  } catch (e) {
    results.value = []
  } finally {
    resultLoading.value = false
  }
}

async function loadStandings() {
  if (!appStore.currentMeetId) return
  statsLoading.value = true
  try {
    const data = await getStandings(appStore.currentMeetId)
    standings.value = Array.isArray(data) ? data : data?.records || []
  } catch (e) {
    standings.value = []
  } finally {
    statsLoading.value = false
  }
}

watch(() => appStore.currentMeetId, (id) => { if (id) { loadEvents(); loadStandings() } })
onMounted(() => { loadEvents(); loadStandings() })
</script>

<style scoped>
.record-broken {
  color: var(--color-accent);
  font-weight: 600;
  font-size: 13px;
}
</style>
