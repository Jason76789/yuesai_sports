<template>
  <div class="page-content">
    <PageHeader title="赛程查询" description="查看已发布赛程组次，本人参赛场次以橙色标记">
      <el-switch v-model="onlyMine" active-text="仅看我的赛程" />
    </PageHeader>

    <div class="app-card">
      <div class="toolbar">
        <el-select v-model="filters.eventId" placeholder="比赛项目" clearable filterable style="width: 220px" @change="applyFilters">
          <el-option v-for="e in events" :key="e.id" :label="e.name" :value="e.id" />
        </el-select>
        <el-select v-model="filters.venueId" placeholder="场地" clearable style="width: 160px" @change="applyFilters">
          <el-option v-for="v in venues" :key="v.id" :label="v.name" :value="v.id" />
        </el-select>
        <el-date-picker v-model="filters.date" type="date" placeholder="比赛日期" value-format="YYYY-MM-DD" @change="applyFilters" />
        <div class="spacer"></div>
        <el-button :icon="Refresh" @click="loadData">刷新</el-button>
      </div>

      <el-table :data="pagedGroups" v-loading="loading" border :stripe="false" style="width: 100%">
        <el-table-column prop="groupNo" label="组次" width="80" align="center">
          <template #default="{ row }">第 {{ row.groupNo }} 组</template>
        </el-table-column>
        <el-table-column prop="eventName" label="比赛项目" min-width="140" />
        <el-table-column prop="venueName" label="场地" min-width="120" />
        <el-table-column label="比赛时段" min-width="180">
          <template #default="{ row }">{{ formatDateTime(row.startTime) }} ~ {{ formatTime(row.endTime) }}</template>
        </el-table-column>
        <el-table-column label="参赛者" min-width="260">
          <template #default="{ row }">
            <span v-for="m in row.members || []" :key="m.registrationId" class="member-chip" :class="{ self: isSelf(m) }">
              {{ m.realName || m.participantNo }}<span v-if="isSelf(m)" class="self-mark">本人参赛</span>
            </span>
            <span v-if="!row.members || !row.members.length" class="helper-text">—</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }"><StatusTag :value="row.status || 'PUBLISHED'" /></template>
        </el-table-column>
      </el-table>

      <EmptyState v-if="!loading && !groups.length" description="暂无已发布赛程" />

      <el-pagination
        v-if="groups.length"
        v-model:current-page="page"
        v-model:page-size="size"
        :total="groups.length"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import PageHeader from '@/components/common/PageHeader.vue'
import StatusTag from '@/components/common/StatusTag.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import { publishedSchedule } from '@/api/schedule'
import { listEvents } from '@/api/event'
import { useAppStore } from '@/stores/app'
import { useUserStore } from '@/stores/user'
import { formatDateTime } from '@/utils/format'

const appStore = useAppStore()
const userStore = useUserStore()

const loading = ref(false)
const onlyMine = ref(false)
const groups = ref([])
const events = ref([])
const venues = ref([])
const filters = reactive({ eventId: null, venueId: null, date: '' })
const page = ref(1)
const size = ref(10)

const pagedGroups = computed(() => groups.value.slice((page.value - 1) * size.value, page.value * size.value))

function applyFilters() {
  page.value = 1
  loadData()
}

function formatTime(value) {
  if (!value) return '—'
  return formatDateTime(value).slice(11, 16)
}

/** 本人参赛判定：后端可能返回 isSelf 标记或 userId，二者兼容 */
function isSelf(member) {
  return member.isSelf === true || (userStore.user?.id && member.userId === userStore.user.id)
}

async function loadData() {
  if (!appStore.currentMeetId) return
  loading.value = true
  try {
    const params = { ...filters }
    if (onlyMine.value) params.mine = true
    Object.keys(params).forEach((key) => {
      if (params[key] === null || params[key] === '') delete params[key]
    })
    const data = await publishedSchedule(appStore.currentMeetId, params)
    groups.value = Array.isArray(data) ? data : data?.groups || data?.records || []
  } catch (e) {
    groups.value = []
  } finally {
    loading.value = false
  }
}

async function loadEvents() {
  if (!appStore.currentMeetId) return
  try {
    const data = await listEvents(appStore.currentMeetId)
    events.value = Array.isArray(data) ? data : data?.records || []
    const venueSet = new Map()
    events.value.forEach((e) => (e.slots || []).forEach((s) => {
      if (s.venueId && s.venueName) venueSet.set(s.venueId, { id: s.venueId, name: s.venueName })
    }))
    venues.value = [...venueSet.values()]
  } catch (e) {
    events.value = []
  }
}

watch(() => appStore.currentMeetId, (id) => { if (id) { loadEvents(); loadData() } })
onMounted(() => { loadEvents(); loadData() })
</script>

<style scoped>
.member-chip {
  display: inline-block;
  margin: 2px 6px 2px 0;
  padding: 2px 8px;
  border-radius: var(--radius-small);
  background: var(--color-bg-page);
  font-size: 13px;
}
.member-chip.self {
  background: var(--color-accent-soft);
  color: var(--color-accent);
  font-weight: 600;
}
.member-chip .self-mark {
  margin-left: 4px;
}
</style>
