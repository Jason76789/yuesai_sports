<template>
  <div class="page-content">
    <PageHeader title="公告与统计" description="维护赛事公告并查看本届报名统计；两块面板独立展示，互不遮挡" />

    <!-- 上面板：公告管理 -->
    <div class="app-card mb-4">
      <div class="toolbar">
        <h3 class="section-title" style="margin:0">公告管理</h3>
        <div class="spacer"></div>
        <el-button type="primary" :icon="Plus" @click="openAnnouncementDialog()">新建公告</el-button>
      </div>
      <el-table :data="announcements" v-loading="loading" border style="width: 100%">
        <el-table-column prop="title" label="标题" min-width="180" />
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }"><StatusTag :value="row.status" /></template>
        </el-table-column>
        <el-table-column label="发布时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.publishedAt) }}</template>
        </el-table-column>
        <el-table-column prop="content" label="内容摘要" min-width="220" show-overflow-tooltip />
        <el-table-column label="操作" width="240" align="right" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="viewAnnouncement(row)">查看</el-button>
            <el-button type="primary" link @click="openAnnouncementDialog(row)">编辑</el-button>
            <el-button v-if="row.status !== 'PUBLISHED'" type="success" link @click="changeStatus(row, 'PUBLISHED')">发布</el-button>
            <el-button v-else type="warning" link @click="changeStatus(row, 'DRAFT')">取消发布</el-button>
          </template>
        </el-table-column>
      </el-table>
      <EmptyState v-if="!loading && !announcements.length" description="暂无公告，点击右上角新建" />
    </div>

    <!-- 下面板：赛事统计 -->
    <div class="app-card">
      <div class="toolbar">
        <h3 class="section-title" style="margin:0">赛事统计</h3>
        <div class="spacer"></div>
        <el-button :icon="Refresh" @click="loadStatistics">刷新统计</el-button>
      </div>
      <el-row :gutter="16">
        <el-col :span="8"><div class="kpi-card">
          <span class="kpi-label">报名总人数</span><span class="kpi-value">{{ statistics.totalRegistrations ?? 0 }}</span>
        </div></el-col>
        <el-col :span="8"><div class="kpi-card">
          <span class="kpi-label">待审核</span><span class="kpi-value">{{ pendingTotal }}</span>
        </div></el-col>
        <el-col :span="8"><div class="kpi-card">
          <span class="kpi-label">已通过</span><span class="kpi-value">{{ statistics.approved ?? 0 }}</span>
        </div></el-col>
      </el-row>
      <div class="divider"></div>
      <el-row :gutter="16">
        <el-col :span="12">
          <h4 class="section-title">审核状态分布</h4>
          <el-descriptions :column="1" border>
            <el-descriptions-item v-for="item in distribution" :key="item.key" :label="item.label">{{ item.value }}</el-descriptions-item>
          </el-descriptions>
        </el-col>
        <el-col :span="12">
          <h4 class="section-title">本届概况</h4>
          <el-descriptions :column="1" border>
            <el-descriptions-item label="赛事名称">{{ appStore.currentMeetName }}</el-descriptions-item>
            <el-descriptions-item label="赛事状态">{{ statusText(appStore.currentMeetStatus) }}</el-descriptions-item>
            <el-descriptions-item label="已发布积分项目">{{ statistics.publishedEvents ?? 0 }}</el-descriptions-item>
          </el-descriptions>
        </el-col>
      </el-row>
    </div>

    <!-- 公告表单弹窗 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑公告' : '新建公告'" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="标题" prop="title"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="内容" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="6" placeholder="请输入公告正文（纯文本）" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio value="DRAFT">草稿</el-radio>
            <el-radio value="PUBLISHED">发布</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveAnnouncement">保存</el-button>
      </template>
    </el-dialog>

    <!-- 查看弹窗 -->
    <el-dialog v-model="viewVisible" :title="viewing.title || '公告详情'" width="560px">
      <p class="announcement-content">{{ viewing.content }}</p>
      <template #footer><el-button @click="viewVisible = false">关闭</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { Plus, Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import StatusTag from '@/components/common/StatusTag.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import { adminAnnouncements, createAnnouncement, updateAnnouncement } from '@/api/announcement'
import { meetStatistics } from '@/api/statistics'
import { useAppStore } from '@/stores/app'
import { formatDateTime, statusText } from '@/utils/format'

const appStore = useAppStore()

const loading = ref(false)
const saving = ref(false)
const announcements = ref([])
const statistics = reactive({})

const pendingTotal = computed(() => (statistics.pendingLeader || 0) + (statistics.pendingAdmin || 0))
const distribution = computed(() => [
  { key: 'PENDING_LEADER', label: '待院系审核', value: statistics.pendingLeader || 0 },
  { key: 'PENDING_ADMIN', label: '待管理员复核', value: statistics.pendingAdmin || 0 },
  { key: 'APPROVED', label: '已通过', value: statistics.approved || 0 },
  { key: 'REJECTED', label: '已驳回', value: statistics.rejected || 0 },
])

const dialogVisible = ref(false)
const formRef = ref(null)
const form = reactive({})
const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入内容', trigger: 'blur' }],
}

const viewVisible = ref(false)
const viewing = ref({})

function openAnnouncementDialog(row = null) {
  Object.keys(form).forEach((k) => delete form[k])
  Object.assign(form, row ? { ...row } : { title: '', content: '', status: 'DRAFT' })
  dialogVisible.value = true
}

function viewAnnouncement(row) {
  viewing.value = row
  viewVisible.value = true
}

async function saveAnnouncement() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    if (form.id) await updateAnnouncement(form.id, { title: form.title, content: form.content, status: form.status })
    else await createAnnouncement(appStore.currentMeetId, { title: form.title, content: form.content, status: form.status })
    ElMessage.success('公告已保存')
    dialogVisible.value = false
    await loadAnnouncements()
  } catch (e) {
    // 拦截器统一提示
  } finally {
    saving.value = false
  }
}

async function changeStatus(row, status) {
  try {
    await updateAnnouncement(row.id, { status })
    ElMessage.success(status === 'PUBLISHED' ? '公告已发布' : '公告已取消发布')
    await loadAnnouncements()
  } catch (e) {
    // 拦截器统一提示
  }
}

async function loadAnnouncements() {
  if (!appStore.currentMeetId) return
  loading.value = true
  try {
    const data = await adminAnnouncements(appStore.currentMeetId)
    announcements.value = Array.isArray(data) ? data : data?.records || []
  } catch (e) {
    announcements.value = []
  } finally {
    loading.value = false
  }
}

async function loadStatistics() {
  if (!appStore.currentMeetId) return
  try {
    const data = await meetStatistics(appStore.currentMeetId)
    Object.assign(statistics, data || {})
  } catch (e) {
    // 静默
  }
}

watch(() => appStore.currentMeetId, (id) => { if (id) { loadAnnouncements(); loadStatistics() } })
onMounted(async () => {
  if (!appStore.currentMeetId) await appStore.loadMeets(true)
  if (!appStore.currentMeetId) return
  loadAnnouncements()
  loadStatistics()
})
</script>

<style scoped>
.announcement-content {
  white-space: pre-wrap;
  line-height: 1.8;
  color: var(--color-text-primary);
}
</style>
