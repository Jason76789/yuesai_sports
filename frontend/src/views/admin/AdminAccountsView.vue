<template>
  <div class="page-content">
    <PageHeader title="账号与院系" description="维护院系与账号；管理员不归属院系，安全资料变更会使旧令牌失效">
      <el-button type="primary" :icon="Plus" @click="openUserDialog()">新建账号</el-button>
    </PageHeader>

    <!-- 角色数量 KPI -->
    <el-row :gutter="16" class="mb-4">
      <el-col :span="6"><div class="kpi-card">
        <span class="kpi-label">运动员</span><span class="kpi-value">{{ counts.ATHLETE ?? 0 }}</span><span class="kpi-hint">启用账号数</span>
      </div></el-col>
      <el-col :span="6"><div class="kpi-card">
        <span class="kpi-label">领队</span><span class="kpi-value">{{ counts.LEADER ?? 0 }}</span><span class="kpi-hint">每院 1 名</span>
      </div></el-col>
      <el-col :span="6"><div class="kpi-card">
        <span class="kpi-label">管理员</span><span class="kpi-value">{{ counts.ADMIN ?? 0 }}</span><span class="kpi-hint">系统管理员</span>
      </div></el-col>
      <el-col :span="6"><div class="kpi-card">
        <span class="kpi-label">启用 / 停用</span>
        <span class="kpi-value" style="font-size:22px">{{ counts.enabled ?? 0 }} / {{ counts.disabled ?? 0 }}</span>
        <span class="kpi-hint">全部账号</span>
      </div></el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :span="17">
        <div class="app-card">
          <div class="toolbar">
            <h3 class="section-title" style="margin:0">账号列表</h3>
            <div class="spacer"></div>
            <el-select v-model="filters.role" placeholder="角色筛选" clearable style="width: 130px">
              <el-option label="运动员" value="ATHLETE" /><el-option label="领队" value="LEADER" /><el-option label="管理员" value="ADMIN" />
            </el-select>
            <el-button :icon="Refresh" @click="loadUsers">刷新</el-button>
          </div>
          <el-table :data="filteredUsers" v-loading="loading" border style="width: 100%">
            <el-table-column prop="username" label="账号" min-width="120" />
            <el-table-column prop="realName" label="姓名" min-width="110" />
            <el-table-column label="角色" width="100" align="center">
              <template #default="{ row }">{{ roleText(row.role) }}</template>
            </el-table-column>
            <el-table-column label="学号" min-width="120">
              <template #default="{ row }">{{ row.role === 'ATHLETE' ? (row.studentNo || '—') : '—' }}</template>
            </el-table-column>
            <el-table-column label="性别" width="70" align="center">
              <template #default="{ row }">{{ row.role === 'ATHLETE' ? genderText(row.gender) : '—' }}</template>
            </el-table-column>
            <el-table-column label="院系" min-width="120">
              <template #default="{ row }">{{ row.role === 'ADMIN' ? '—' : (row.departmentName || '—') }}</template>
            </el-table-column>
            <el-table-column prop="phone" label="手机号" min-width="130">
              <template #default="{ row }">{{ row.phone || '—' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="90" align="center">
              <template #default="{ row }">
                <el-tag :type="row.enabled ? 'success' : 'info'" effect="light">{{ row.enabled ? '启用' : '停用' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="200" align="right" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link @click="openUserDialog(row)">编辑</el-button>
                <el-button type="warning" link @click="resetPwd(row)">重置密码</el-button>
                <el-button :type="row.enabled ? 'danger' : 'success'" link @click="toggleUser(row)">
                  {{ row.enabled ? '停用' : '启用' }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          <EmptyState v-if="!loading && !filteredUsers.length" description="暂无账号" />
          <el-pagination v-if="total > 0" v-model:current-page="filters.page" v-model:page-size="filters.size"
            :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" />
        </div>
      </el-col>

      <el-col :span="7">
        <div class="app-card">
          <div class="toolbar">
            <h3 class="section-title" style="margin:0">院系设置</h3>
            <div class="spacer"></div>
            <el-button type="primary" plain :icon="Plus" @click="openDeptDialog()">新增院系</el-button>
          </div>
          <el-table :data="departments" v-loading="deptLoading" border style="width: 100%">
            <el-table-column prop="code" label="编码" min-width="100" />
            <el-table-column prop="name" label="名称" min-width="110" />
            <el-table-column label="状态" width="80" align="center">
              <template #default="{ row }">
                <el-tag :type="row.enabled ? 'success' : 'info'" effect="light" size="small">{{ row.enabled ? '启用' : '停用' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="110" align="right">
              <template #default="{ row }">
                <el-button type="primary" link @click="openDeptDialog(row)">编辑</el-button>
                <el-button :type="row.enabled ? 'danger' : 'success'" link @click="toggleDept(row)">{{ row.enabled ? '停用' : '启用' }}</el-button>
              </template>
            </el-table-column>
          </el-table>
          <EmptyState v-if="!deptLoading && !departments.length" description="暂无院系" />
        </div>
      </el-col>
    </el-row>

    <!-- 账号弹窗 -->
    <el-dialog v-model="userDialogVisible" :title="userForm.id ? '编辑账号' : '新建账号'" width="520px">
      <el-form ref="userFormRef" :model="userForm" :rules="userRules" label-width="90px">
        <el-form-item label="账号" prop="username"><el-input v-model="userForm.username" :disabled="!!userForm.id" /></el-form-item>
        <el-form-item label="姓名" prop="realName"><el-input v-model="userForm.realName" /></el-form-item>
        <el-form-item label="角色" prop="role">
          <el-select v-model="userForm.role" style="width:100%">
            <el-option label="运动员" value="ATHLETE" /><el-option label="领队" value="LEADER" /><el-option label="管理员" value="ADMIN" />
          </el-select>
        </el-form-item>
        <el-form-item label="学号"><el-input v-model="userForm.studentNo" placeholder="非运动员可留空" /></el-form-item>
        <el-form-item label="性别">
          <el-select v-model="userForm.gender" clearable style="width:100%">
            <el-option label="男" value="MALE" /><el-option label="女" value="FEMALE" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="userForm.role !== 'ADMIN'" label="院系">
          <el-select v-model="userForm.departmentId" clearable style="width:100%">
            <el-option v-for="d in departments.filter(d => d.enabled)" :key="d.id" :label="d.name" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="手机号"><el-input v-model="userForm.phone" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="userDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveUser">保存</el-button>
      </template>
    </el-dialog>

    <!-- 院系弹窗 -->
    <el-dialog v-model="deptDialogVisible" :title="deptForm.id ? '编辑院系' : '新增院系'" width="440px">
      <el-form ref="deptFormRef" :model="deptForm" :rules="deptRules" label-width="80px">
        <el-form-item label="编码" prop="code"><el-input v-model="deptForm.code" /></el-form-item>
        <el-form-item label="名称" prop="name"><el-input v-model="deptForm.name" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="deptDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveDept">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { Plus, Refresh } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import { listUsers, createUser, updateUser, resetPassword, listDepartments, createDepartment, updateDepartment } from '@/api/admin'
import { roleText, genderText } from '@/utils/format'

const loading = ref(false)
const deptLoading = ref(false)
const saving = ref(false)
const users = ref([])
const departments = ref([])
const total = ref(0)

const filters = reactive({ role: '', page: 1, size: 10 })

const filteredUsers = computed(() => users.value)

const counts = computed(() => {
  const c = { ATHLETE: 0, LEADER: 0, ADMIN: 0, enabled: 0, disabled: 0 }
  users.value.forEach((u) => {
    if (c[u.role] !== undefined) c[u.role] += 1
    if (u.enabled) c.enabled += 1
    else c.disabled += 1
  })
  return c
})

const userDialogVisible = ref(false)
const userFormRef = ref(null)
const userForm = reactive({})
const userRules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }],
}

const deptDialogVisible = ref(false)
const deptFormRef = ref(null)
const deptForm = reactive({})
const deptRules = {
  code: [{ required: true, message: '请输入编码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }],
}

function openUserDialog(user = null) {
  Object.keys(userForm).forEach((k) => delete userForm[k])
  Object.assign(userForm, user ? { ...user } : {
    username: '', realName: '', role: 'ATHLETE', studentNo: '', gender: '', departmentId: null, phone: '',
  })
  userDialogVisible.value = true
}

async function saveUser() {
  const valid = await userFormRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    const payload = { ...userForm }
    if (payload.role === 'ADMIN') {
      payload.departmentId = null
      payload.studentNo = ''
      payload.gender = null
    }
    if (!payload.studentNo) payload.studentNo = null
    if (!payload.gender) payload.gender = null
    if (payload.id) await updateUser(payload.id, payload)
    else await createUser(payload)
    ElMessage.success('账号已保存')
    userDialogVisible.value = false
    await loadUsers()
  } catch (e) {
    // 拦截器统一提示
  } finally {
    saving.value = false
  }
}

async function toggleUser(row) {
  try {
    await updateUser(row.id, { enabled: row.enabled ? 0 : 1 })
    ElMessage.success(row.enabled ? '账号已停用' : '账号已启用')
    await loadUsers()
  } catch (e) {
    // 拦截器统一提示
  }
}

async function resetPwd(row) {
  try {
    await ElMessageBox.confirm(`确定重置「${row.realName}」的密码为初始密码吗？重置后旧令牌将失效。`, '重置密码', {
      type: 'warning', confirmButtonText: '确定重置', cancelButtonText: '取消',
    })
    await resetPassword(row.id)
    ElMessage.success('密码已重置')
  } catch (e) {
    // 取消或失败
  }
}

function openDeptDialog(dept = null) {
  Object.keys(deptForm).forEach((k) => delete deptForm[k])
  Object.assign(deptForm, dept ? { ...dept } : { code: '', name: '' })
  deptDialogVisible.value = true
}

async function saveDept() {
  const valid = await deptFormRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    if (deptForm.id) await updateDepartment(deptForm.id, deptForm)
    else await createDepartment(deptForm)
    ElMessage.success('院系已保存')
    deptDialogVisible.value = false
    await loadDepartments()
  } catch (e) {
    // 拦截器统一提示
  } finally {
    saving.value = false
  }
}

async function toggleDept(row) {
  try {
    await updateDepartment(row.id, { enabled: row.enabled ? 0 : 1 })
    ElMessage.success(row.enabled ? '院系已停用' : '院系已启用')
    await loadDepartments()
  } catch (e) {
    // 拦截器统一提示
  }
}

async function loadUsers() {
  loading.value = true
  try {
    const params = { page: filters.page, size: filters.size }
    if (filters.role) params.role = filters.role
    const data = await listUsers(params)
    users.value = Array.isArray(data) ? data : data?.records || []
    total.value = data?.total || users.value.length
  } catch (e) {
    users.value = []
  } finally {
    loading.value = false
  }
}

async function loadDepartments() {
  deptLoading.value = true
  try {
    const data = await listDepartments()
    departments.value = Array.isArray(data) ? data : data?.records || []
  } catch (e) {
    departments.value = []
  } finally {
    deptLoading.value = false
  }
}

onMounted(() => { loadUsers(); loadDepartments() })
</script>
