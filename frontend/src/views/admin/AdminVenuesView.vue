<template>
  <div class="page-content">
    <PageHeader title="场地与时段" description="维护场地与候选时段；场地仅停用不删除，被引用的时段将冻结">
      <el-button type="primary" :icon="Plus" @click="openVenueDialog()">新增场地</el-button>
    </PageHeader>

    <el-row :gutter="16">
      <el-col :span="12">
        <div class="app-card">
          <h3 class="section-title">场地列表</h3>
          <el-table :data="venues" v-loading="loading" border style="width: 100%">
            <el-table-column prop="name" label="场地名称" min-width="130" />
            <el-table-column label="类型" width="90" align="center">
              <template #default="{ row }">{{ eventTypeText(row.type) }}</template>
            </el-table-column>
            <el-table-column prop="laneCount" label="道数" width="80" align="center">
              <template #default="{ row }">{{ row.laneCount ?? '—' }}</template>
            </el-table-column>
            <el-table-column prop="location" label="位置" min-width="120">
              <template #default="{ row }">{{ row.location || '—' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="90" align="center">
              <template #default="{ row }">
                <el-tag :type="row.enabled ? 'success' : 'info'" effect="light">{{ row.enabled ? '启用' : '停用' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" align="right">
              <template #default="{ row }">
                <el-button type="primary" link @click="openVenueDialog(row)">编辑</el-button>
                <el-button :type="row.enabled ? 'danger' : 'success'" link @click="toggleVenue(row)">
                  {{ row.enabled ? '停用' : '启用' }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          <EmptyState v-if="!loading && !venues.length" description="暂无场地" />
        </div>
      </el-col>

      <el-col :span="12">
        <div class="app-card">
          <div class="toolbar">
            <h3 class="section-title" style="margin:0">候选时段设置</h3>
            <div class="spacer"></div>
            <el-select v-model="selectedEventId" placeholder="选择项目" filterable style="width: 200px" @change="loadSlots">
              <el-option v-for="e in events" :key="e.id" :label="e.name" :value="e.id" />
            </el-select>
            <el-button type="primary" plain :icon="Plus" :disabled="!selectedEventId" @click="openSlotDialog()">新增时段</el-button>
          </div>
          <el-table :data="slots" v-loading="slotLoading" border style="width: 100%">
            <el-table-column label="编排顺序" width="100" align="center">
              <template #default="{ row }">{{ row.sortOrder }}</template>
            </el-table-column>
            <el-table-column label="场地" min-width="120">
              <template #default="{ row }">{{ row.venueName || '—' }}</template>
            </el-table-column>
            <el-table-column label="开始" min-width="150"><template #default="{ row }">{{ formatDateTime(row.startTime) }}</template></el-table-column>
            <el-table-column label="结束" min-width="110"><template #default="{ row }">{{ formatTime(row.endTime) }}</template></el-table-column>
            <el-table-column label="占用状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="row.referenced ? 'warning' : 'success'" effect="light" size="small">
                  {{ row.referenced ? '已分配' : '空闲' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="130" align="right">
              <template #default="{ row }">
                <el-button type="primary" link :disabled="row.referenced" @click="openSlotDialog(row)">编辑</el-button>
                <el-button type="danger" link :disabled="row.referenced" @click="deleteSlotConfirm(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <EmptyState v-if="!slotLoading && selectedEventId && !slots.length" description="该项目暂无候选时段" />
          <p class="helper-text mt-4">被赛程引用的候选时段不可编辑或删除；如需调整请先撤销赛程发布。</p>
        </div>
      </el-col>
    </el-row>

    <!-- 场地弹窗 -->
    <el-dialog v-model="venueDialogVisible" :title="venueForm.id ? '编辑场地' : '新增场地'" width="480px">
      <el-form ref="venueFormRef" :model="venueForm" :rules="venueRules" label-width="90px">
        <el-form-item label="场地名称" prop="name"><el-input v-model="venueForm.name" /></el-form-item>
        <el-form-item label="类型" prop="type">
          <el-select v-model="venueForm.type" style="width:100%">
            <el-option label="径赛场地" value="TRACK" /><el-option label="田赛场地" value="FIELD" />
          </el-select>
        </el-form-item>
        <el-form-item label="道数"><el-input-number v-model="venueForm.laneCount" :min="1" :max="20" /></el-form-item>
        <el-form-item label="位置"><el-input v-model="venueForm.location" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="venueDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveVenue">保存</el-button>
      </template>
    </el-dialog>

    <!-- 时段弹窗 -->
    <el-dialog v-model="slotDialogVisible" :title="slotForm.id ? '编辑时段' : '新增时段'" width="480px">
      <el-form ref="slotFormRef" :model="slotForm" :rules="slotRules" label-width="100px">
        <el-form-item label="场地" prop="venueId">
          <el-select v-model="slotForm.venueId" style="width:100%">
            <el-option v-for="v in venues.filter(v => v.enabled)" :key="v.id" :label="v.name" :value="v.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始时间" prop="startTime"><el-date-picker v-model="slotForm.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" /></el-form-item>
        <el-form-item label="结束时间" prop="endTime"><el-date-picker v-model="slotForm.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" /></el-form-item>
        <el-form-item label="编排顺序"><el-input-number v-model="slotForm.sortOrder" :min="1" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="slotDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveSlot">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import { listVenues, createVenue, updateVenue } from '@/api/venue'
import { listEvents, listSlots, createSlot, updateSlot, deleteSlot } from '@/api/event'
import { useAppStore } from '@/stores/app'
import { eventTypeText, formatDateTime } from '@/utils/format'

const appStore = useAppStore()

const loading = ref(false)
const slotLoading = ref(false)
const saving = ref(false)
const venues = ref([])
const events = ref([])
const slots = ref([])
const selectedEventId = ref(null)

const venueDialogVisible = ref(false)
const venueFormRef = ref(null)
const venueForm = reactive({})
const venueRules = {
  name: [{ required: true, message: '请输入场地名称', trigger: 'blur' }],
  type: [{ required: true, message: '请选择类型', trigger: 'change' }],
}

const slotDialogVisible = ref(false)
const slotFormRef = ref(null)
const slotForm = reactive({})
const slotRules = {
  venueId: [{ required: true, message: '请选择场地', trigger: 'change' }],
  startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  endTime: [{ required: true, message: '请选择结束时间', trigger: 'change' }],
}

function formatTime(value) {
  if (!value) return '—'
  return formatDateTime(value).slice(11, 16)
}

function openVenueDialog(venue = null) {
  Object.keys(venueForm).forEach((k) => delete venueForm[k])
  Object.assign(venueForm, venue ? { ...venue } : { name: '', type: 'TRACK', laneCount: 8, location: '' })
  venueDialogVisible.value = true
}

async function saveVenue() {
  const valid = await venueFormRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    if (venueForm.id) await updateVenue(venueForm.id, venueForm)
    else await createVenue(venueForm)
    ElMessage.success('场地已保存')
    venueDialogVisible.value = false
    await loadVenues()
  } catch (e) {
    // 拦截器统一提示
  } finally {
    saving.value = false
  }
}

async function toggleVenue(row) {
  try {
    await updateVenue(row.id, { enabled: row.enabled ? 0 : 1 })
    ElMessage.success(row.enabled ? '场地已停用' : '场地已启用')
    await loadVenues()
  } catch (e) {
    // 拦截器统一提示
  }
}

function openSlotDialog(slot = null) {
  Object.keys(slotForm).forEach((k) => delete slotForm[k])
  Object.assign(slotForm, slot ? { ...slot } : {
    venueId: venues.find((v) => v.enabled)?.id || null,
    startTime: '', endTime: '', sortOrder: slots.value.length + 1,
  })
  slotDialogVisible.value = true
}

async function saveSlot() {
  const valid = await slotFormRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    if (slotForm.id) await updateSlot(slotForm.id, slotForm)
    else await createSlot(selectedEventId.value, slotForm)
    ElMessage.success('候选时段已保存')
    slotDialogVisible.value = false
    await loadSlots()
  } catch (e) {
    // 拦截器统一提示
  } finally {
    saving.value = false
  }
}

async function deleteSlotConfirm(row) {
  try {
    await ElMessageBox.confirm('确定删除该候选时段吗？', '删除确认', { type: 'warning' })
    await deleteSlot(row.id)
    ElMessage.success('候选时段已删除')
    await loadSlots()
  } catch (e) {
    // 取消或失败
  }
}

async function loadVenues() {
  loading.value = true
  try {
    const data = await listVenues()
    venues.value = Array.isArray(data) ? data : data?.records || []
  } catch (e) {
    venues.value = []
  } finally {
    loading.value = false
  }
}

async function loadSlots() {
  if (!selectedEventId.value) { slots.value = []; return }
  slotLoading.value = true
  try {
    const data = await listSlots(selectedEventId.value)
    slots.value = Array.isArray(data) ? data : data?.records || []
  } catch (e) {
    slots.value = []
  } finally {
    slotLoading.value = false
  }
}

onMounted(async () => {
  loadVenues()
  if (!appStore.currentMeetId) await appStore.loadMeets(true)
  if (!appStore.currentMeetId) return
  try {
    const data = await listEvents(appStore.currentMeetId)
    events.value = Array.isArray(data) ? data : data?.records || []
    if (events.value.length) {
      selectedEventId.value = events.value[0].id
      loadSlots()
    }
  } catch (e) {
    events.value = []
  }
})
</script>
