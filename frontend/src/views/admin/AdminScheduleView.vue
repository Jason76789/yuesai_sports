<template>
  <div class="page-content" v-loading="loading">
    <PageHeader title="赛程管理" description="生成赛程初稿、调整时段与组内道次（不跨组调人），校验后发布并导出秩序册">
      <el-button :icon="Refresh" @click="loadSchedule">刷新</el-button>
      <el-button :icon="Download" @click="exportBook">导出秩序册</el-button>
      <ConfirmButton v-if="schedule.scheduleStatus === 'PUBLISHED'" button-text="撤销发布" button-type="danger"
        title="撤销发布" message="确定撤销赛程发布吗？撤销后对外赛程将不可见。"
        :action="doUnpublish" />
      <ConfirmButton v-else button-text="发布赛程" button-type="warning"
        title="发布赛程" message="发布前将全量校验未安排、遗漏与冲突，确定发布吗？"
        :action="doPublish" />
    </PageHeader>

    <!-- 顶部概览与生成初稿 -->
    <div class="app-card mb-4">
      <div class="toolbar" style="margin-bottom:0">
        <div>
          <span class="helper-text">当前赛事：</span><b>{{ appStore.currentMeetName }}</b>
          <span class="helper-text" style="margin-left:16px">赛程版本：</span><b>v{{ schedule.scheduleVersion ?? 0 }}</b>
        </div>
        <div class="spacer"></div>
        <StatusTag :value="schedule.scheduleStatus || 'NONE'" />
        <el-button type="primary" :icon="MagicStick" :loading="generating" @click="generate">生成初稿</el-button>
      </div>
      <div class="helper-text mt-4">
        生成前需赛事处于「报名结束」且报名截止已到、审核全部完成；生成会替换当前草稿，所有写操作携带最新版本号。
      </div>
    </div>

    <!-- 未安排原因 -->
    <div v-if="unassigned.length" class="app-card mb-4" style="border-left:4px solid var(--color-warning)">
      <h3 class="section-title">未安排分组（{{ unassigned.length }}）</h3>
      <el-alert type="warning" :closable="false" show-icon
        title="没有可用候选时段，请前往「场地与时段」补充候选时段后重新生成或调整。" class="mb-4" />
      <el-table :data="unassigned" border size="small">
        <el-table-column label="项目" min-width="140"><template #default="{ row }">{{ row.eventName || eventNameOf(row.eventId) }}</template></el-table-column>
        <el-table-column prop="groupNo" label="组次" width="90" align="center"><template #default="{ row }">第 {{ row.groupNo }} 组</template></el-table-column>
        <el-table-column prop="reason" label="未安排原因" min-width="240" />
        <el-table-column label="本组人数" width="100" align="center"><template #default="{ row }">{{ row.memberCount ?? '—' }}</template></el-table-column>
      </el-table>
    </div>

    <!-- 分组详情 -->
    <div class="app-card">
      <h3 class="section-title">分组详情</h3>
      <el-table :data="groups" v-loading="loading" border style="width: 100%">
        <el-table-column prop="eventName" label="比赛项目" min-width="140" />
        <el-table-column prop="groupNo" label="组次" width="80" align="center"><template #default="{ row }">第 {{ row.groupNo }} 组</template></el-table-column>
        <el-table-column label="场地" min-width="110"><template #default="{ row }">{{ row.venueName || '—' }}</template></el-table-column>
        <el-table-column label="比赛时段" min-width="170">
          <template #default="{ row }">{{ row.startTime ? formatDateTime(row.startTime) : '未安排' }}</template>
        </el-table-column>
        <el-table-column label="参赛者（道次/顺序）" min-width="300">
          <template #default="{ row }">
            <span v-for="m in row.members || []" :key="m.registrationId" class="member-chip">
              {{ m.positionNo }}·{{ m.realName || m.participantNo }}
            </span>
            <span v-if="!row.members || !row.members.length" class="helper-text">—</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" align="right" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link :disabled="schedule.scheduleStatus === 'PUBLISHED'" @click="openAdjust(row)">调整</el-button>
          </template>
        </el-table-column>
      </el-table>
      <EmptyState v-if="!loading && !groups.length" description="暂无赛程分组，请先生成初稿" />
    </div>

    <!-- 调整弹窗 -->
    <el-dialog v-model="adjustVisible" title="调整分组" width="640px">
      <template v-if="currentGroup">
        <p class="helper-text mb-4">
          项目：{{ currentGroup.eventName }} · 第 {{ currentGroup.groupNo }} 组<br />
          仅可调整候选时段与组内道次/出场顺序，不可跨组调人。
        </p>
        <el-form label-width="90px">
          <el-form-item label="候选时段">
            <el-select v-model="adjustSlotId" placeholder="请选择候选时段" style="width: 100%">
              <el-option v-for="slot in currentSlots" :key="slot.id" :label="`${formatDateTime(slot.startTime)} · ${slot.venueName || ''}`" :value="slot.id" />
            </el-select>
          </el-form-item>
        </el-form>
        <el-table :data="adjustMembers" border size="small">
          <el-table-column label="参赛号" min-width="120">
            <template #default="{ row }">{{ row.participantNo || participantNo(row.registrationId) }}</template>
          </el-table-column>
          <el-table-column prop="realName" label="姓名" min-width="110" />
          <el-table-column label="道次/出场序" width="140" align="center">
            <template #default="{ row }">
              <el-input-number v-model="row.positionNo" :min="1" :max="99" size="small" controls-position="right" />
            </template>
          </el-table-column>
        </el-table>
      </template>
      <template #footer>
        <el-button @click="adjustVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingAdjust" @click="saveAdjust">保存调整</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { Refresh, Download, MagicStick } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import StatusTag from '@/components/common/StatusTag.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import ConfirmButton from '@/components/common/ConfirmButton.vue'
import {
  adminSchedule, generateSchedule, adjustGroup, publishSchedule, unpublishSchedule, exportSchedule,
} from '@/api/schedule'
import { listEvents, listSlots } from '@/api/event'
import { useAppStore } from '@/stores/app'
import { formatDateTime, participantNo } from '@/utils/format'

const appStore = useAppStore()

const loading = ref(false)
const generating = ref(false)
const savingAdjust = ref(false)
const schedule = ref({})
const events = ref([])
const slotsByEvent = ref({})

const groups = computed(() => schedule.value.groups || [])
const unassigned = computed(() => schedule.value.unassigned || [])

const adjustVisible = ref(false)
const currentGroup = ref(null)
const adjustSlotId = ref(null)
const adjustMembers = ref([])
const currentSlots = computed(() => currentGroup.value ? (slotsByEvent.value[currentGroup.value.eventId] || []) : [])

function eventNameOf(eventId) {
  return events.value.find((e) => e.id === eventId)?.name || '—'
}

async function loadSchedule() {
  if (!appStore.currentMeetId) return
  loading.value = true
  try {
    const data = await adminSchedule(appStore.currentMeetId)
    schedule.value = data || {}
  } catch (e) {
    schedule.value = {}
  } finally {
    loading.value = false
  }
}

async function loadEvents() {
  if (!appStore.currentMeetId) return
  try {
    const data = await listEvents(appStore.currentMeetId)
    events.value = Array.isArray(data) ? data : data?.records || []
    const entries = await Promise.all(events.value.map(async (e) => {
      try {
        const slots = await listSlots(e.id)
        return [e.id, Array.isArray(slots) ? slots : slots?.records || []]
      } catch (err) {
        return [e.id, []]
      }
    }))
    slotsByEvent.value = Object.fromEntries(entries)
  } catch (e) {
    events.value = []
  }
}

async function generate() {
  generating.value = true
  try {
    const data = await generateSchedule(appStore.currentMeetId, schedule.value.scheduleVersion ?? 0)
    ElMessage.success(data?.message || '赛程初稿已生成')
    await loadSchedule()
  } catch (e) {
    // 拦截器统一提示
  } finally {
    generating.value = false
  }
}

function openAdjust(group) {
  currentGroup.value = group
  adjustSlotId.value = group.slotId || null
  adjustMembers.value = (group.members || []).map((m) => ({ ...m }))
  adjustVisible.value = true
}

async function saveAdjust() {
  if (!currentGroup.value) return
  if (!adjustSlotId.value) {
    ElMessage.warning('请选择候选时段')
    return
  }
  savingAdjust.value = true
  try {
    await adjustGroup(currentGroup.value.id, {
      scheduleVersion: schedule.value.scheduleVersion ?? 0,
      slotId: adjustSlotId.value,
      members: adjustMembers.value.map((m) => ({ registrationId: m.registrationId, positionNo: m.positionNo })),
    })
    ElMessage.success('调整已保存')
    adjustVisible.value = false
    await loadSchedule()
  } catch (e) {
    // 拦截器统一提示
  } finally {
    savingAdjust.value = false
  }
}

async function doPublish() {
  await publishSchedule(appStore.currentMeetId, schedule.value.scheduleVersion ?? 0)
  ElMessage.success('赛程已发布')
  await loadSchedule()
}

async function doUnpublish() {
  await unpublishSchedule(appStore.currentMeetId, schedule.value.scheduleVersion ?? 0)
  ElMessage.success('赛程发布已撤销')
  await loadSchedule()
}

async function exportBook() {
  if (!appStore.currentMeetId) return
  await exportSchedule(appStore.currentMeetId)
}

watch(() => appStore.currentMeetId, (id) => { if (id) { loadEvents(); loadSchedule() } })
onMounted(async () => {
  if (!appStore.currentMeetId) await appStore.loadMeets(true)
  if (!appStore.currentMeetId) return
  loadEvents()
  loadSchedule()
})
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
</style>
