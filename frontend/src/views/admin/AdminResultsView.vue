<template>
  <div class="page-content">
    <PageHeader title="成绩管理" description="按项目批量录入成绩草稿，发布后只读；更正须先填写原因撤销发布">
      <el-select v-model="selectedEventId" placeholder="比赛项目" filterable style="width: 240px" @change="loadResults">
        <el-option v-for="e in events" :key="e.id" :label="e.name" :value="e.id" />
      </el-select>
    </PageHeader>

    <div class="app-card">
      <div class="toolbar">
        <h3 class="section-title" style="margin:0">成绩录入</h3>
        <StatusTag :value="resultStatus" />
        <div class="spacer"></div>
        <el-button :icon="Refresh" :disabled="!selectedEventId" @click="loadResults">刷新</el-button>
        <el-button type="primary" :disabled="!selectedEventId || isPublished" :loading="saving" @click="saveBatch">保存草稿</el-button>
        <ConfirmButton v-if="!isPublished" button-text="发布成绩" button-type="warning"
          title="发布成绩" message="发布前需全体参赛者状态齐全，发布后将自动计算排名、积分与破纪录。确定发布吗？"
          :disabled="!selectedEventId || !items.length" :action="doPublish" />
        <el-button v-else type="danger" :disabled="!selectedEventId" @click="openUnpublish">撤销发布</el-button>
      </div>

      <el-alert v-if="isPublished" type="info" :closable="false" show-icon class="mb-4"
        title="成绩已发布，当前为只读状态。如需更正，请先填写原因撤销发布后再编辑。" />

      <el-table :data="items" v-loading="loading" border style="width: 100%">
        <el-table-column label="参赛号" min-width="120">
          <template #default="{ row }">{{ row.participantNo || participantNo(row.registrationId) }}</template>
        </el-table-column>
        <el-table-column prop="realName" label="姓名" min-width="110" />
        <el-table-column prop="departmentName" label="院系" min-width="130" />
        <el-table-column label="成绩状态" width="150" align="center">
          <template #default="{ row }">
            <el-select v-if="!isPublished" v-model="row.status" size="small" style="width: 120px">
              <el-option label="正常" value="NORMAL" />
              <el-option label="弃权 DNS" value="DNS" />
              <el-option label="犯规 FOUL" value="FOUL" />
            </el-select>
            <StatusTag v-else :value="row.status" />
          </template>
        </el-table-column>
        <el-table-column label="成绩" min-width="150">
          <template #default="{ row }">
            <el-input v-if="!isPublished && row.status === 'NORMAL'" v-model="row.score" size="small" placeholder="如 12.350" />
            <span v-else-if="row.status === 'NORMAL'">{{ row.score || '—' }}</span>
            <span v-else class="helper-text">—</span>
          </template>
        </el-table-column>
        <el-table-column label="名次" width="80" align="center">
          <template #default="{ row }">{{ row.rankNo ?? '—' }}</template>
        </el-table-column>
        <el-table-column label="积分" width="90" align="center">
          <template #default="{ row }">{{ row.points ?? '—' }}</template>
        </el-table-column>
      </el-table>
      <EmptyState v-if="!loading && !items.length" description="该项目暂无参赛名单" />
      <p v-if="items.length" class="helper-text mt-4">共 {{ items.length }} 条（包含全部参赛者及异常记录）</p>
    </div>

    <!-- 撤销发布弹窗 -->
    <el-dialog v-model="unpublishVisible" title="撤销成绩发布" width="480px">
      <el-alert type="warning" :closable="false" show-icon class="mb-4"
        title="撤销后成绩将从对外成绩与团体积分中移除，并保留本次撤销原因用于追溯。" />
      <el-form label-position="top">
        <el-form-item label="撤销原因（必填）">
          <el-input v-model="unpublishReason" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="如：核对现场成绩单后发现录入错误" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="unpublishVisible = false">取消</el-button>
        <el-button type="danger" :loading="unpublishing" @click="doUnpublish">确认撤销</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import StatusTag from '@/components/common/StatusTag.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import ConfirmButton from '@/components/common/ConfirmButton.vue'
import { listEvents } from '@/api/event'
import { adminResults, saveResults, publishResults, unpublishResults } from '@/api/result'
import { useAppStore } from '@/stores/app'
import { participantNo } from '@/utils/format'

const appStore = useAppStore()

const loading = ref(false)
const saving = ref(false)
const unpublishing = ref(false)
const events = ref([])
const selectedEventId = ref(null)
const items = ref([])
const resultStatus = ref('DRAFT')

const unpublishVisible = ref(false)
const unpublishReason = ref('')

const isPublished = computed(() => resultStatus.value === 'PUBLISHED')

async function loadEvents() {
  if (!appStore.currentMeetId) return
  try {
    const data = await listEvents(appStore.currentMeetId)
    events.value = Array.isArray(data) ? data : data?.records || []
    if (!selectedEventId.value && events.value.length) {
      selectedEventId.value = events.value[0].id
      await loadResults()
    }
  } catch (e) {
    events.value = []
  }
}

async function loadResults() {
  if (!selectedEventId.value) return
  loading.value = true
  try {
    const data = await adminResults(selectedEventId.value)
    items.value = Array.isArray(data) ? data : data?.records || []
    // 后端可在响应中给出 resultStatus；否则取项目上的状态
    const event = events.value.find((e) => e.id === selectedEventId.value)
    resultStatus.value = data?.resultStatus || event?.resultStatus || 'DRAFT'
  } catch (e) {
    items.value = []
  } finally {
    loading.value = false
  }
}

async function saveBatch() {
  saving.value = true
  try {
    const payload = items.value.map((row) => ({
      registrationId: row.registrationId,
      status: row.status,
      score: row.status === 'NORMAL' ? (row.score || null) : null,
    }))
    await saveResults(selectedEventId.value, payload)
    ElMessage.success('成绩草稿已保存')
    await loadResults()
  } catch (e) {
    // 拦截器统一提示
  } finally {
    saving.value = false
  }
}

async function doPublish() {
  await publishResults(selectedEventId.value)
  ElMessage.success('成绩已发布')
  await loadResults()
}

function openUnpublish() {
  unpublishReason.value = ''
  unpublishVisible.value = true
}

async function doUnpublish() {
  if (!unpublishReason.value.trim()) {
    ElMessage.warning('请填写撤销原因')
    return
  }
  unpublishing.value = true
  try {
    await unpublishResults(selectedEventId.value, unpublishReason.value.trim())
    ElMessage.success('成绩发布已撤销，可重新编辑')
    unpublishVisible.value = false
    await loadResults()
  } catch (e) {
    // 拦截器统一提示
  } finally {
    unpublishing.value = false
  }
}

watch(() => appStore.currentMeetId, (id) => { if (id) loadEvents() })
onMounted(async () => {
  if (!appStore.currentMeetId) await appStore.loadMeets(true)
  if (!appStore.currentMeetId) return
  loadEvents()
})
</script>
