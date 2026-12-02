<template>
  <div class="page-content" v-loading="loading">
    <div class="link-back" @click="router.push('/events')">
      <el-icon><ArrowLeft /></el-icon> 返回项目列表
    </div>
    <PageHeader :title="event.name || '项目详情'" description="项目规则、报名情况与报名须知" />

    <el-row :gutter="16">
      <el-col :span="16">
        <div class="app-card mb-4">
          <h3 class="section-title">项目信息</h3>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="项目名称">{{ event.name || '—' }}</el-descriptions-item>
            <el-descriptions-item label="组别">{{ genderText(event.genderGroup) }}</el-descriptions-item>
            <el-descriptions-item label="类别">{{ eventTypeText(event.type) }}</el-descriptions-item>
            <el-descriptions-item label="成绩单位">{{ scoreUnitText(event.scoreUnit) }}</el-descriptions-item>
            <el-descriptions-item label="预计开始">{{ formatDateTime(event.expectedStart) }}</el-descriptions-item>
            <el-descriptions-item label="预计结束">{{ formatDateTime(event.expectedEnd) }}</el-descriptions-item>
            <el-descriptions-item label="总名额">{{ event.totalLimit ?? '—' }} 人</el-descriptions-item>
            <el-descriptions-item label="本院名额">{{ event.departmentLimit ?? '—' }} 人</el-descriptions-item>
            <el-descriptions-item label="每组人数">{{ event.groupCapacity ?? '—' }} 人</el-descriptions-item>
            <el-descriptions-item label="排名方向">{{ event.rankingDirection === 'ASC' ? '用时越短越优' : '成绩越大越优' }}</el-descriptions-item>
          </el-descriptions>
        </div>

        <div class="app-card">
          <h3 class="section-title">报名须知</h3>
          <ol class="notice-list">
            <li>限{{ genderText(event.genderGroup) }}组运动员报名。</li>
            <li>报名截止后不可新增或撤回，请在报名期内确认项目与时段。</li>
            <li>提交后进入院系初审，初审通过后由管理员复核，最终以审核结果为准。</li>
          </ol>
        </div>
      </el-col>

      <el-col :span="8">
        <div class="app-card mb-4">
          <h3 class="section-title">报名情况</h3>
          <div class="stat-row"><span>本院已报</span><b>{{ event.deptRegisteredCount ?? 0 }} / {{ event.departmentLimit ?? '—' }} 人</b></div>
          <div class="stat-row"><span>项目已报</span><b>{{ event.registeredCount ?? 0 }} / {{ event.totalLimit ?? '—' }} 人</b></div>
          <div class="stat-row"><span>个人兼项</span><b>{{ myValidCount }} / {{ maxEvents }}</b></div>
          <div class="divider"></div>
          <el-button
            type="primary"
            size="large"
            style="width: 100%"
            :disabled="buttonState.disabled"
            :loading="submitting"
            @click="submit"
          >
            {{ buttonState.text }}
          </el-button>
          <p v-if="rejectReason" class="reject-reason">上次驳回原因：{{ rejectReason }}</p>
        </div>
        <div class="app-card">
          <h3 class="section-title">审核流程</h3>
          <el-steps direction="vertical" :active="1" finish-status="success">
            <el-step title="提交报名" description="运动员本人提交" />
            <el-step title="院系初审" description="本院领队审核" />
            <el-step title="管理员复核" description="确认报名资格" />
          </el-steps>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import { getEvent } from '@/api/event'
import { submitRegistration, myRegistrations } from '@/api/registration'
import { useAppStore } from '@/stores/app'
import { genderText, eventTypeText, scoreUnitText, formatDateTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()

const loading = ref(false)
const submitting = ref(false)
const event = ref({})
const myList = ref([])

const myValidCount = computed(() => myList.value.filter((r) => ['PENDING_LEADER', 'PENDING_ADMIN', 'APPROVED'].includes(r.status)).length)
const maxEvents = computed(() => appStore.currentMeet?.maxEventsPerAthlete || 2)

const alreadyRegistered = computed(() => myList.value.some((r) => r.eventId === Number(route.params.id) && ['PENDING_LEADER', 'PENDING_ADMIN', 'APPROVED'].includes(r.status)))
const rejectReason = computed(() => myList.value.find((r) => r.eventId === Number(route.params.id) && r.status === 'REJECTED')?.rejectReason || '')

const buttonState = computed(() => {
  if (alreadyRegistered.value) return { text: '已报名', disabled: true }
  const full = (event.value.totalLimit && event.value.registeredCount >= event.value.totalLimit) ||
    (event.value.departmentLimit && event.value.deptRegisteredCount >= event.value.departmentLimit)
  if (full) return { text: '名额已满', disabled: true }
  if (event.value.canRegister === false) return { text: '时间冲突', disabled: true }
  return { text: '立即报名', disabled: false }
})

async function submit() {
  submitting.value = true
  try {
    await submitRegistration(route.params.id)
    ElMessage.success('报名成功，等待院系审核')
    await loadData()
  } catch (e) {
    // 拦截器统一提示
  } finally {
    submitting.value = false
  }
}

async function loadData() {
  loading.value = true
  try {
    const [eventData, mineData] = await Promise.all([
      getEvent(route.params.id),
      myRegistrations().catch(() => []),
    ])
    event.value = eventData || {}
    myList.value = Array.isArray(mineData) ? mineData : mineData?.records || []
  } catch (e) {
    event.value = {}
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.stat-row {
  display: flex;
  justify-content: space-between;
  padding: 8px 0;
  font-size: 14px;
}
.stat-row b {
  color: var(--color-primary);
}
.notice-list {
  padding-left: 20px;
  line-height: 2;
  color: var(--color-text-primary);
}
.reject-reason {
  margin-top: 12px;
  font-size: 13px;
  color: var(--color-danger);
}
</style>
