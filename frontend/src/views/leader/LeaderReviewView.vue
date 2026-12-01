<template>
  <div class="page-content">
    <PageHeader title="本院报名审核" description="筛选本院报名并初审；驳回时须填写原因，通过则等待管理员复核" />

    <el-row :gutter="16">
      <!-- 左：报名列表 -->
      <el-col :span="14">
        <div class="app-card" style="min-height: 560px">
          <div class="toolbar">
            <el-select v-model="statusFilter" placeholder="审核状态" style="width: 180px" @change="loadList">
              <el-option label="待院系审核" value="PENDING_LEADER" />
              <el-option label="待管理员复核" value="PENDING_ADMIN" />
              <el-option label="已通过" value="APPROVED" />
              <el-option label="已驳回" value="REJECTED" />
              <el-option label="全部" value="" />
            </el-select>
            <span class="helper-text">默认展示本院待初审报名</span>
            <div class="spacer"></div>
            <el-button :icon="Refresh" @click="loadList">刷新</el-button>
          </div>
          <el-table :data="list" v-loading="loading" border highlight-current-row
            :row-class-name="rowClass" @row-click="onSelectRow" style="width: 100%">
            <el-table-column prop="realName" label="姓名" min-width="100" />
            <el-table-column label="参赛号" min-width="120">
              <template #default="{ row }">{{ participantNo(row.id) }}</template>
            </el-table-column>
            <el-table-column prop="eventName" label="报名项目" min-width="140" />
            <el-table-column label="状态" width="130" align="center">
              <template #default="{ row }"><StatusTag :value="row.status" /></template>
            </el-table-column>
            <el-table-column label="提交时间" min-width="160">
              <template #default="{ row }">{{ formatDateTime(row.submittedAt) }}</template>
            </el-table-column>
          </el-table>
          <EmptyState v-if="!loading && !list.length" description="没有符合条件的报名记录" />
        </div>
      </el-col>

      <!-- 右：审核详情 -->
      <el-col :span="10">
        <div class="app-card" style="min-height: 560px">
          <h3 class="section-title">审核详情</h3>
          <template v-if="selected">
            <el-descriptions :column="1" border class="mb-4">
              <el-descriptions-item label="姓名">{{ selected.realName || '—' }}</el-descriptions-item>
              <el-descriptions-item label="学号">{{ selected.studentNo || '—' }}</el-descriptions-item>
              <el-descriptions-item label="院系">{{ selected.departmentName || '—' }}</el-descriptions-item>
              <el-descriptions-item label="项目">{{ selected.eventName || '—' }}</el-descriptions-item>
              <el-descriptions-item label="参赛号">{{ participantNo(selected.id) }}</el-descriptions-item>
              <el-descriptions-item label="当前状态"><StatusTag :value="selected.status" /></el-descriptions-item>
            </el-descriptions>

            <template v-if="selected.status === 'PENDING_LEADER'">
              <div class="divider"></div>
              <el-form label-position="top">
                <el-form-item label="初审决定">
                  <el-radio-group v-model="decision">
                    <el-radio value="APPROVE">通过</el-radio>
                    <el-radio value="REJECT">不通过</el-radio>
                  </el-radio-group>
                </el-form-item>
                <el-form-item v-if="decision === 'REJECT'" label="驳回原因（必填）">
                  <el-input v-model="reason" type="textarea" :rows="3" placeholder="请填写驳回原因" maxlength="200" show-word-limit />
                </el-form-item>
              </el-form>
              <el-button type="primary" style="width: 100%" :loading="submitting" @click="submitReview">提交审核</el-button>
            </template>

            <template v-else>
              <el-alert
                :type="selected.status === 'APPROVED' ? 'success' : selected.status === 'REJECTED' ? 'error' : 'info'"
                :closable="false"
                :title="readonlyHint"
                show-icon
              />
              <p v-if="selected.rejectReason" class="reject-reason mt-4">驳回原因：{{ selected.rejectReason }}</p>
            </template>
          </template>
          <EmptyState v-else description="请从左侧选择一条报名记录" />
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import StatusTag from '@/components/common/StatusTag.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import { leaderRegistrations, leaderRegistrationDetail, leaderReview } from '@/api/registration'
import { participantNo, formatDateTime } from '@/utils/format'

const loading = ref(false)
const submitting = ref(false)
const list = ref([])
const statusFilter = ref('PENDING_LEADER')
const selected = ref(null)
const decision = ref('APPROVE')
const reason = ref('')

const readonlyHint = computed(() => {
  if (selected.value?.status === 'PENDING_ADMIN') return '初审已通过，等待管理员复核'
  if (selected.value?.status === 'APPROVED') return '该报名已通过初审与管理员复核'
  if (selected.value?.status === 'REJECTED') return '该报名已被驳回'
  return '该记录当前不可审核'
})

function rowClass({ row }) {
  return selected.value?.id === row.id ? 'selected-row' : ''
}

async function onSelectRow(row) {
  selected.value = row
  decision.value = 'APPROVE'
  reason.value = ''
  try {
    const detail = await leaderRegistrationDetail(row.id)
    if (detail) selected.value = { ...selected.value, ...detail }
  } catch (e) {
    // 详情失败时仍保留列表行信息
  }
}

async function submitReview() {
  if (!selected.value) return
  if (decision.value === 'REJECT' && !reason.value.trim()) {
    ElMessage.warning('请填写驳回原因')
    return
  }
  submitting.value = true
  try {
    await leaderReview(selected.value.id, { decision: decision.value, reason: decision.value === 'REJECT' ? reason.value.trim() : undefined })
    ElMessage.success(decision.value === 'APPROVE' ? '初审通过，已提交管理员复核' : '已驳回该报名')
    selected.value = null
    await loadList()
  } catch (e) {
    // 拦截器统一提示
  } finally {
    submitting.value = false
  }
}

async function loadList() {
  loading.value = true
  try {
    const params = {}
    if (statusFilter.value) params.status = statusFilter.value
    const data = await leaderRegistrations(params)
    list.value = Array.isArray(data) ? data : data?.records || []
    if (selected.value && !list.value.some((r) => r.id === selected.value.id)) selected.value = null
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

onMounted(loadList)
</script>

<style scoped>
:deep(.selected-row) {
  background: var(--color-accent-soft) !important;
}
.reject-reason {
  color: var(--color-danger);
  font-size: 13px;
}
</style>
