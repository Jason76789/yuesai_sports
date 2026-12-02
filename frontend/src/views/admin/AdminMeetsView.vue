<template>
  <div class="page-content" v-loading="loading">
    <PageHeader title="赛事与项目管理" description="切换届次、维护赛事状态与项目配置（报名开放后部分规则锁定）">
      <el-button type="primary" :icon="Plus" @click="openMeetDialog()">新建赛事</el-button>
    </PageHeader>

    <el-tabs v-model="meetTab" class="mb-4">
      <el-tab-pane label="当前赛事" name="current" />
      <el-tab-pane label="往届赛事" name="history" />
    </el-tabs>

    <template v-if="selectedMeet">
      <!-- 赛事状态与操作按钮组 -->
      <div class="app-card mb-4">
        <div class="toolbar">
          <h3 class="section-title" style="margin:0">{{ selectedMeet.name }}</h3>
          <StatusTag :value="selectedMeet.status" />
          <div class="spacer"></div>
          <span class="helper-text">当前阶段：{{ statusText(selectedMeet.status) }}</span>
        </div>
        <div class="stage-steps mb-4">
          <span v-for="s in stages" :key="s.key" class="stage-step" :class="{ current: s.key === selectedMeet.status, done: stageIndex(s.key) <= stageIndex(selectedMeet.status) }">{{ s.label }}</span>
        </div>
        <div class="toolbar" style="margin-bottom:0">
          <el-button v-if="selectedMeet.status === 'DRAFT'" type="primary" @click="doTransition('REGISTRATION', '开启报名')">开启报名</el-button>
          <el-button v-if="selectedMeet.status === 'REGISTRATION'" type="warning" @click="doTransition('CLOSED', '关闭报名')">关闭报名</el-button>
          <ConfirmButton v-if="selectedMeet.status === 'CLOSED'" button-text="开始比赛" button-type="warning"
            title="开始比赛" message="确定开始比赛吗？开始后赛事进入比赛状态。"
            :action="() => doTransition('RUNNING', '开始比赛')" />
          <ConfirmButton v-if="selectedMeet.status === 'RUNNING'" button-text="退回报名结束" button-type="default"
            title="退回报名结束" message="确定退回报名结束状态吗？仅在无成绩记录时允许。"
            :action="() => doTransition('CLOSED', '退回报名结束')" />
          <ConfirmButton v-if="selectedMeet.status === 'RUNNING'" button-text="结束赛事" button-type="primary"
            title="结束赛事" message="确定结束本届赛事吗？结束后不可再录入成绩。"
            :action="() => doTransition('FINISHED', '结束赛事')" />
          <span v-if="!transitionOptions.length" class="helper-text">当前状态无可用流转操作</span>
        </div>
      </div>

      <!-- 赛事设置 -->
      <div class="app-card mb-4">
        <div class="toolbar">
          <h3 class="section-title" style="margin:0">赛事设置</h3>
          <div class="spacer"></div>
          <el-button link type="primary" @click="openMeetDialog(selectedMeet)">编辑规则</el-button>
        </div>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="报名时间">{{ formatDateTime(selectedMeet.registrationStart) }} ~ {{ formatDateTime(selectedMeet.registrationEnd) }}</el-descriptions-item>
          <el-descriptions-item label="比赛日期">{{ formatDate(selectedMeet.competitionStart) }} ~ {{ formatDate(selectedMeet.competitionEnd) }}</el-descriptions-item>
          <el-descriptions-item label="每人兼项上限">{{ selectedMeet.maxEventsPerAthlete }} 项</el-descriptions-item>
          <el-descriptions-item label="积分方案">{{ pointsRuleText(selectedMeet.pointsRule) }}</el-descriptions-item>
          <el-descriptions-item label="赛程状态">{{ statusText(selectedMeet.scheduleStatus) }}</el-descriptions-item>
          <el-descriptions-item label="赛程版本">v{{ selectedMeet.scheduleVersion }}</el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 项目管理 -->
      <div class="app-card">
        <div class="toolbar">
          <h3 class="section-title" style="margin:0">比赛项目</h3>
          <div class="spacer"></div>
          <el-button type="primary" plain :icon="Plus" @click="openEventDialog()">新增项目</el-button>
        </div>
        <el-table :data="events" v-loading="eventLoading" border style="width: 100%">
          <el-table-column prop="name" label="项目名称" min-width="140" />
          <el-table-column label="组别" width="90" align="center"><template #default="{ row }">{{ genderText(row.genderGroup) }}</template></el-table-column>
          <el-table-column label="类别" width="90" align="center"><template #default="{ row }">{{ eventTypeText(row.type) }}</template></el-table-column>
          <el-table-column label="预计时段" min-width="170"><template #default="{ row }">{{ formatDateTime(row.expectedStart) }}</template></el-table-column>
          <el-table-column prop="totalLimit" label="总名额" width="90" align="center" />
          <el-table-column prop="departmentLimit" label="本院名额" width="100" align="center" />
          <el-table-column label="操作" width="160" align="right" fixed="right">
            <template #default="{ row }">
              <el-button type="primary" link @click="openEventDialog(row)">编辑</el-button>
              <el-button type="danger" link :disabled="selectedMeet.status !== 'DRAFT' || row.registeredCount > 0"
                @click="deleteEventConfirm(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <EmptyState v-if="!eventLoading && !events.length" description="暂无比赛项目" />
      </div>
    </template>
    <EmptyState v-else description="暂无赛事，请先新建" />

    <!-- 赛事表单弹窗 -->
    <el-dialog v-model="meetDialogVisible" :title="meetForm.id ? '编辑赛事' : '新建赛事'" width="560px">
      <el-form ref="meetFormRef" :model="meetForm" :rules="meetRules" label-width="110px">
        <el-form-item label="赛事名称" prop="name"><el-input v-model="meetForm.name" /></el-form-item>
        <el-form-item label="报名开始" prop="registrationStart"><el-date-picker v-model="meetForm.registrationStart" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" /></el-form-item>
        <el-form-item label="报名结束" prop="registrationEnd"><el-date-picker v-model="meetForm.registrationEnd" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" /></el-form-item>
        <el-form-item label="比赛开始" prop="competitionStart"><el-date-picker v-model="meetForm.competitionStart" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
        <el-form-item label="比赛结束" prop="competitionEnd"><el-date-picker v-model="meetForm.competitionEnd" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
        <el-form-item label="兼项上限"><el-input-number v-model="meetForm.maxEventsPerAthlete" :min="1" :max="5" /></el-form-item>
        <el-form-item label="积分方案"><el-input v-model="meetForm.pointsRuleText" placeholder="如：9,7,6,5,4,3,2,1" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="meetDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveMeet">保存</el-button>
      </template>
    </el-dialog>

    <!-- 项目表单弹窗 -->
    <el-dialog v-model="eventDialogVisible" :title="eventForm.id ? '编辑项目' : '新增项目'" width="560px">
      <el-form ref="eventFormRef" :model="eventForm" :rules="eventRules" label-width="110px">
        <el-form-item label="项目名称" prop="name"><el-input v-model="eventForm.name" /></el-form-item>
        <el-form-item label="组别" prop="genderGroup">
          <el-select v-model="eventForm.genderGroup" style="width:100%">
            <el-option label="男子组" value="MALE" /><el-option label="女子组" value="FEMALE" />
          </el-select>
        </el-form-item>
        <el-form-item label="类别" prop="type">
          <el-select v-model="eventForm.type" style="width:100%">
            <el-option label="径赛" value="TRACK" /><el-option label="田赛" value="FIELD" />
          </el-select>
        </el-form-item>
        <el-form-item label="总名额"><el-input-number v-model="eventForm.totalLimit" :min="1" /></el-form-item>
        <el-form-item label="本院名额"><el-input-number v-model="eventForm.departmentLimit" :min="1" /></el-form-item>
        <el-form-item label="每组人数"><el-input-number v-model="eventForm.groupCapacity" :min="1" /></el-form-item>
        <el-form-item label="预计开始"><el-date-picker v-model="eventForm.expectedStart" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" /></el-form-item>
        <el-form-item label="预计结束"><el-date-picker v-model="eventForm.expectedEnd" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" /></el-form-item>
        <el-form-item label="成绩单位">
          <el-select v-model="eventForm.scoreUnit" style="width:100%">
            <el-option label="秒" value="SECOND" /><el-option label="米" value="METER" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="eventDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveEvent">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import StatusTag from '@/components/common/StatusTag.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import ConfirmButton from '@/components/common/ConfirmButton.vue'
import { adminListMeets, createMeet, updateMeet, transitionMeet } from '@/api/meet'
import { listEvents, createEvent, updateEvent, deleteEvent } from '@/api/event'
import { useAppStore } from '@/stores/app'
import { statusText, genderText, eventTypeText, formatDateTime, formatDate } from '@/utils/format'

const appStore = useAppStore()

const loading = ref(false)
const eventLoading = ref(false)
const saving = ref(false)
const meets = ref([])
const events = ref([])
const meetTab = ref('current')
const selectedMeetId = ref(null)

const meetDialogVisible = ref(false)
const meetFormRef = ref(null)
const meetForm = reactive({})
const meetRules = {
  name: [{ required: true, message: '请输入赛事名称', trigger: 'blur' }],
  registrationStart: [{ required: true, message: '请选择报名开始时间', trigger: 'change' }],
  registrationEnd: [{ required: true, message: '请选择报名结束时间', trigger: 'change' }],
  competitionStart: [{ required: true, message: '请选择比赛开始日期', trigger: 'change' }],
  competitionEnd: [{ required: true, message: '请选择比赛结束日期', trigger: 'change' }],
}

const eventDialogVisible = ref(false)
const eventFormRef = ref(null)
const eventForm = reactive({})
const eventRules = {
  name: [{ required: true, message: '请输入项目名称', trigger: 'blur' }],
  genderGroup: [{ required: true, message: '请选择组别', trigger: 'change' }],
  type: [{ required: true, message: '请选择类别', trigger: 'change' }],
}

const stages = [
  { key: 'DRAFT', label: '草稿' }, { key: 'REGISTRATION', label: '报名中' },
  { key: 'CLOSED', label: '报名结束' }, { key: 'RUNNING', label: '比赛中' }, { key: 'FINISHED', label: '已结束' },
]
const stageIndex = (key) => stages.findIndex((s) => s.key === key)

const visibleMeets = computed(() => {
  if (meetTab.value === 'history') return meets.value.filter((m) => m.status === 'FINISHED')
  return meets.value.filter((m) => m.status !== 'FINISHED')
})

const selectedMeet = computed(() => meets.value.find((m) => m.id === selectedMeetId.value) || visibleMeets.value[0] || null)
const transitionOptions = computed(() => (selectedMeet.value ? stages.filter((s) => s.key !== selectedMeet.value.status) : []))

function pointsRuleText(rule) {
  if (!rule) return '前8名（9,7,6,5,4,3,2,1）'
  if (typeof rule === 'string') return `前8名（${rule}）`
  const arr = rule.points || rule.scores || rule
  return `前8名（${Array.isArray(arr) ? arr.join(',') : JSON.stringify(arr)}）`
}

function openMeetDialog(meet = null) {
  Object.keys(meetForm).forEach((k) => delete meetForm[k])
  Object.assign(meetForm, meet ? {
    ...meet,
    pointsRuleText: Array.isArray(meet.pointsRule) ? meet.pointsRule.join(',') : (meet.pointsRule?.points || '9,7,6,5,4,3,2,1'),
  } : {
    name: '', registrationStart: '', registrationEnd: '', competitionStart: '', competitionEnd: '',
    maxEventsPerAthlete: 2, pointsRuleText: '9,7,6,5,4,3,2,1',
  })
  meetDialogVisible.value = true
}

async function saveMeet() {
  const valid = await meetFormRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    const payload = {
      name: meetForm.name,
      registrationStart: meetForm.registrationStart,
      registrationEnd: meetForm.registrationEnd,
      competitionStart: meetForm.competitionStart,
      competitionEnd: meetForm.competitionEnd,
      maxEventsPerAthlete: meetForm.maxEventsPerAthlete,
      pointsRule: String(meetForm.pointsRuleText || '').split(',').map((s) => Number(s.trim())).filter((n) => !Number.isNaN(n)),
    }
    if (meetForm.id) await updateMeet(meetForm.id, payload)
    else await createMeet(payload)
    ElMessage.success('赛事已保存')
    meetDialogVisible.value = false
    await loadMeets()
  } catch (e) {
    // 拦截器统一提示
  } finally {
    saving.value = false
  }
}

async function doTransition(targetStatus, label) {
  if (!selectedMeet.value) return
  await transitionMeet(selectedMeet.value.id, targetStatus)
  ElMessage.success(`${label}成功`)
  await loadMeets()
}

function openEventDialog(event = null) {
  Object.keys(eventForm).forEach((k) => delete eventForm[k])
  Object.assign(eventForm, event ? { ...event } : {
    name: '', genderGroup: 'MALE', type: 'TRACK', totalLimit: 30, departmentLimit: 8,
    groupCapacity: 8, expectedStart: '', expectedEnd: '', scoreUnit: 'SECOND',
  })
  eventDialogVisible.value = true
}

async function saveEvent() {
  const valid = await eventFormRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    if (eventForm.id) await updateEvent(eventForm.id, eventForm)
    else await createEvent(selectedMeet.value.id, eventForm)
    ElMessage.success('项目已保存')
    eventDialogVisible.value = false
    await loadEvents()
  } catch (e) {
    // 拦截器统一提示
  } finally {
    saving.value = false
  }
}

async function deleteEventConfirm(row) {
  try {
    await ElMessageBox.confirm(`确定删除项目「${row.name}」吗？仅无报名的草稿项目可删除。`, '删除确认', {
      type: 'warning', confirmButtonText: '确定删除', cancelButtonText: '取消',
    })
    await deleteEvent(row.id)
    ElMessage.success('项目已删除')
    await loadEvents()
  } catch (e) {
    // 取消或失败
  }
}

async function loadEvents() {
  if (!selectedMeet.value) { events.value = []; return }
  eventLoading.value = true
  try {
    const data = await listEvents(selectedMeet.value.id)
    events.value = Array.isArray(data) ? data : data?.records || []
  } catch (e) {
    events.value = []
  } finally {
    eventLoading.value = false
  }
}

async function loadMeets() {
  loading.value = true
  try {
    const data = await adminListMeets()
    meets.value = Array.isArray(data) ? data : data?.records || []
    if (!meets.value.some((m) => m.id === selectedMeetId.value)) {
      selectedMeetId.value = visibleMeets.value[0]?.id || meets.value[0]?.id || null
    }
    await loadEvents()
  } catch (e) {
    meets.value = []
  } finally {
    loading.value = false
  }
}

watch(() => selectedMeet.value?.id, (id) => { if (id) loadEvents() })
watch(() => meetTab.value, () => {
  selectedMeetId.value = visibleMeets.value[0]?.id || null
})
watch(() => selectedMeet.value, (meet) => { if (meet) appStore.setCurrentMeet(meet) })
onMounted(loadMeets)
</script>

<style scoped>
.stage-steps { display: flex; gap: 8px; flex-wrap: wrap; }
.stage-step { padding: 5px 12px; border-radius: var(--radius-small); background: var(--color-bg-page); color: var(--color-text-muted); font-size: 13px; }
.stage-step.done { background: var(--color-primary-soft); color: var(--color-primary); }
.stage-step.current { background: var(--color-accent-soft); color: var(--color-accent); font-weight: 600; }
</style>
