<template>
  <div class="page-content">
    <PageHeader title="操作日志" description="按届次查询业务日志，追溯成绩更正的 UNPUBLISH / UPDATE / PUBLISH 三步记录" />

    <div class="app-card">
      <div class="toolbar">
        <el-select v-model="meetId" placeholder="选择届次" filterable style="width: 240px" @change="loadLogs">
          <el-option v-for="m in meets" :key="m.id" :label="m.name" :value="m.id" />
        </el-select>
        <el-select v-model="filters.businessType" placeholder="业务类型" clearable style="width: 150px" @change="loadLogs">
          <el-option label="报名" value="REGISTRATION" />
          <el-option label="赛程" value="SCHEDULE" />
          <el-option label="成绩" value="RESULT" />
          <el-option label="项目" value="EVENT" />
        </el-select>
        <el-select v-model="filters.action" placeholder="操作类型" clearable style="width: 160px" @change="loadLogs">
          <el-option label="撤销发布 UNPUBLISH" value="UNPUBLISH" />
          <el-option label="修改 UPDATE" value="UPDATE" />
          <el-option label="发布 PUBLISH" value="PUBLISH" />
          <el-option label="提交 SUBMIT" value="SUBMIT" />
          <el-option label="撤回 WITHDRAW" value="WITHDRAW" />
          <el-option label="生成 GENERATE" value="GENERATE" />
        </el-select>
        <div class="spacer"></div>
        <el-button :icon="Refresh" @click="loadLogs">刷新</el-button>
      </div>

      <el-table :data="logs" v-loading="loading" border style="width: 100%">
        <el-table-column label="操作类型" width="130" align="center">
          <template #default="{ row }">
            <el-tag :type="actionTagType(row.action)" effect="light" size="small">{{ actionLabel(row.action) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="业务类型" width="100" align="center">
          <template #default="{ row }">{{ businessTypeLabel(row.businessType) }}</template>
        </el-table-column>
        <el-table-column label="操作说明" min-width="200">
          <template #default="{ row }">{{ actionDescribe(row) }}</template>
        </el-table-column>
        <el-table-column prop="reason" label="原因" min-width="200">
          <template #default="{ row }">{{ row.reason || '—' }}</template>
        </el-table-column>
        <el-table-column label="操作人" width="120">
          <template #default="{ row }">{{ row.operatorName || ('#' + row.operatorId) || '—' }}</template>
        </el-table-column>
        <el-table-column label="操作时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="变更内容" width="100" align="right">
          <template #default="{ row }">
            <el-button v-if="row.beforeData || row.afterData" type="primary" link @click="viewDetail(row)">查看</el-button>
            <span v-else class="helper-text">—</span>
          </template>
        </el-table-column>
      </el-table>

      <EmptyState v-if="!loading && !logs.length" description="该届次暂无操作日志" />

      <el-pagination v-if="total > 0" v-model:current-page="filters.page" v-model:page-size="filters.size"
        :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="loadLogs" />
    </div>

    <el-dialog v-model="detailVisible" title="变更详情" width="600px">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="操作说明">{{ actionDescribe(detailRow) }}</el-descriptions-item>
        <el-descriptions-item label="原因">{{ detailRow.reason || '—' }}</el-descriptions-item>
      </el-descriptions>
      <h4 class="section-title mt-4">变更前</h4>
      <pre class="data-block">{{ pretty(detailRow.beforeData) }}</pre>
      <h4 class="section-title">变更后</h4>
      <pre class="data-block">{{ pretty(detailRow.afterData) }}</pre>
      <template #footer><el-button @click="detailVisible = false">关闭</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import { adminListMeets } from '@/api/meet'
import { operationLogs } from '@/api/admin'
import { formatDateTime } from '@/utils/format'

const ACTION_TEXT = {
  SUBMIT: '提交', WITHDRAW: '撤回', LEADER_APPROVE: '院系通过', LEADER_REJECT: '院系驳回',
  ADMIN_APPROVE: '管理员通过', ADMIN_REJECT: '管理员驳回', GENERATE: '生成赛程',
  UPDATE: '修改', PUBLISH: '发布', UNPUBLISH: '撤销发布',
}
const BUSINESS_TEXT = { REGISTRATION: '报名', SCHEDULE: '赛程', RESULT: '成绩', EVENT: '项目' }

const loading = ref(false)
const meets = ref([])
const meetId = ref(null)
const logs = ref([])
const total = ref(0)
const filters = reactive({ businessType: '', action: '', page: 1, size: 10 })

const detailVisible = ref(false)
const detailRow = ref({})

function actionLabel(action) {
  return ACTION_TEXT[action] || action || '—'
}

function businessTypeLabel(type) {
  return BUSINESS_TEXT[type] || type || '—'
}

function actionTagType(action) {
  if (action === 'UNPUBLISH' || action === 'ADMIN_REJECT' || action === 'LEADER_REJECT') return 'danger'
  if (action === 'PUBLISH' || action === 'ADMIN_APPROVE' || action === 'LEADER_APPROVE') return 'success'
  if (action === 'UPDATE' || action === 'GENERATE') return 'warning'
  return 'info'
}

function actionDescribe(row) {
  const prefix = businessTypeLabel(row.businessType)
  const businessId = row.businessId ? `（业务 #${row.businessId}）` : ''
  return `${prefix} · ${actionLabel(row.action)}${businessId}`
}

function pretty(text) {
  if (!text) return '—'
  try {
    return JSON.stringify(JSON.parse(text), null, 2)
  } catch (e) {
    return String(text)
  }
}

function viewDetail(row) {
  detailRow.value = row
  detailVisible.value = true
}

async function loadLogs() {
  if (!meetId.value) { logs.value = []; return }
  loading.value = true
  try {
    const params = { page: filters.page, size: filters.size }
    if (filters.businessType) params.businessType = filters.businessType
    if (filters.action) params.action = filters.action
    const data = await operationLogs(meetId.value, params)
    logs.value = Array.isArray(data) ? data : data?.records || []
    total.value = data?.total || logs.value.length
  } catch (e) {
    logs.value = []
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  try {
    const data = await adminListMeets()
    meets.value = Array.isArray(data) ? data : data?.records || []
    meetId.value = meets.value[0]?.id || null
    if (meetId.value) loadLogs()
  } catch (e) {
    meets.value = []
  }
})
</script>

<style scoped>
.data-block {
  background: var(--color-bg-page);
  border: 1px solid var(--color-divider);
  border-radius: var(--radius-small);
  padding: 12px;
  font-size: 12px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-all;
  max-height: 200px;
  overflow: auto;
}
</style>
