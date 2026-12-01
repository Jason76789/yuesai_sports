<template>
  <div class="page-content">
    <PageHeader title="我的报名" description="查看报名审核进度与驳回原因，可在报名期内撤回或重新提交" />

    <div class="app-card">
      <div class="toolbar">
        <el-select v-model="statusFilter" placeholder="审核状态" clearable style="width: 180px">
          <el-option label="待院系审核" value="PENDING_LEADER" />
          <el-option label="待管理员复核" value="PENDING_ADMIN" />
          <el-option label="已通过" value="APPROVED" />
          <el-option label="已驳回" value="REJECTED" />
          <el-option label="已撤回" value="WITHDRAWN" />
        </el-select>
        <div class="spacer"></div>
        <el-button :icon="Refresh" @click="loadData">刷新</el-button>
      </div>

      <el-table :data="filteredList" v-loading="loading" border style="width: 100%">
        <el-table-column prop="eventName" label="项目名称" min-width="150" />
        <el-table-column label="参赛号" min-width="120">
          <template #default="{ row }">{{ participantNo(row.id) }}</template>
        </el-table-column>
        <el-table-column label="审核状态" width="130" align="center">
          <template #default="{ row }"><StatusTag :value="row.status" /></template>
        </el-table-column>
        <el-table-column label="审核进度" min-width="300">
          <template #default="{ row }">
            <el-steps :active="progressOf(row.status)" align-center finish-status="success" simple>
              <el-step title="提交" />
              <el-step title="院系初审" />
              <el-step title="管理员复核" />
            </el-steps>
          </template>
        </el-table-column>
        <el-table-column label="驳回原因" min-width="180">
          <template #default="{ row }">
            <span v-if="row.rejectReason" class="reject-reason">{{ row.rejectReason }}</span>
            <span v-else class="helper-text">—</span>
          </template>
        </el-table-column>
        <el-table-column label="提交时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.submittedAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150" align="right" fixed="right">
          <template #default="{ row }">
            <el-button v-if="canWithdraw(row)" type="danger" link @click="withdraw(row)">撤回</el-button>
            <el-button v-if="row.status === 'REJECTED'" type="primary" link @click="resubmit(row)">重新提交</el-button>
            <span v-if="!canWithdraw(row) && row.status !== 'REJECTED'" class="helper-text">—</span>
          </template>
        </el-table-column>
      </el-table>

      <EmptyState v-if="!loading && !filteredList.length" description="暂无报名记录" />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Refresh } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import StatusTag from '@/components/common/StatusTag.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import { myRegistrations, withdrawRegistration, submitRegistration } from '@/api/registration'
import { participantNo, formatDateTime } from '@/utils/format'

const router = useRouter()

const loading = ref(false)
const list = ref([])
const statusFilter = ref('')

const filteredList = computed(() => statusFilter.value ? list.value.filter((r) => r.status === statusFilter.value) : list.value)

function progressOf(status) {
  if (status === 'PENDING_LEADER') return 1
  if (status === 'PENDING_ADMIN') return 2
  if (status === 'APPROVED') return 3
  return 0
}

function canWithdraw(row) {
  return ['PENDING_LEADER', 'PENDING_ADMIN', 'APPROVED'].includes(row.status)
}

async function withdraw(row) {
  try {
    await ElMessageBox.confirm(`确定撤回「${row.eventName}」的报名吗？撤回后名额将释放。`, '撤回确认', {
      type: 'warning', confirmButtonText: '确定撤回', cancelButtonText: '取消',
    })
    await withdrawRegistration(row.id)
    ElMessage.success('已撤回报名')
    loadData()
  } catch (e) {
    // 取消或失败
  }
}

async function resubmit(row) {
  try {
    await ElMessageBox.confirm(`重新提交「${row.eventName}」将再次进入院系初审，是否继续？`, '重新提交', {
      type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消',
    })
    await submitRegistration(row.eventId)
    ElMessage.success('已重新提交，等待院系审核')
    loadData()
  } catch (e) {
    // 取消或失败
  }
}

async function loadData() {
  loading.value = true
  try {
    const data = await myRegistrations()
    list.value = Array.isArray(data) ? data : data?.records || []
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.reject-reason {
  color: var(--color-danger);
  font-size: 13px;
}
</style>
