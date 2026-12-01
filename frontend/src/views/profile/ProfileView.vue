<template>
  <div class="page-content">
    <PageHeader title="个人中心" description="查看基本信息、维护联系方式与登录密码" />

    <el-row :gutter="16">
      <el-col :span="10">
        <div class="app-card">
          <h3 class="section-title">基本信息</h3>
          <el-descriptions :column="1" border>
            <el-descriptions-item label="账号">{{ user.username || '—' }}</el-descriptions-item>
            <el-descriptions-item label="姓名">{{ user.realName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="角色">{{ roleText(user.role) }}</el-descriptions-item>
            <el-descriptions-item label="院系">{{ user.departmentName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="学号">{{ user.studentNo || '—' }}</el-descriptions-item>
            <el-descriptions-item label="性别">{{ genderText(user.gender) }}</el-descriptions-item>
          </el-descriptions>
        </div>
      </el-col>

      <el-col :span="14">
        <div class="app-card mb-4">
          <h3 class="section-title">联系方式</h3>
          <el-form :model="profileForm" label-width="90px" style="max-width: 420px">
            <el-form-item label="手机号">
              <el-input v-model="profileForm.phone" placeholder="请输入手机号" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="profileLoading" @click="saveProfile">保存修改</el-button>
            </el-form-item>
          </el-form>
        </div>

        <div class="app-card">
          <h3 class="section-title">修改密码</h3>
          <el-alert
            type="warning"
            :closable="false"
            show-icon
            title="修改密码成功后旧登录态将失效，系统将跳转登录页重新登录"
            class="mb-4"
          />
          <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-width="90px" style="max-width: 420px">
            <el-form-item label="原密码" prop="oldPassword">
              <el-input v-model="pwdForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="请输入新密码" />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input v-model="pwdForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="pwdLoading" @click="changePwd">确认修改</el-button>
            </el-form-item>
          </el-form>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import { useUserStore } from '@/stores/user'
import { updateProfile, changePassword } from '@/api/auth'
import { roleText, genderText } from '@/utils/format'

const router = useRouter()
const userStore = useUserStore()
const user = computed(() => userStore.user || {})

const profileForm = reactive({ phone: '' })
const profileLoading = ref(false)

const pwdFormRef = ref(null)
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })
const pwdLoading = ref(false)

const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码至少 6 位', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== pwdForm.newPassword) callback(new Error('两次密码输入不一致'))
        else callback()
      },
      trigger: 'blur',
    },
  ],
}

onMounted(() => {
  profileForm.phone = user.value.phone || ''
})

async function saveProfile() {
  profileLoading.value = true
  try {
    await updateProfile({ phone: profileForm.phone })
    userStore.patchUser({ phone: profileForm.phone })
    ElMessage.success('联系方式已更新')
  } catch (e) {
    // 拦截器统一提示
  } finally {
    profileLoading.value = false
  }
}

async function changePwd() {
  const valid = await pwdFormRef.value.validate().catch(() => false)
  if (!valid) return
  pwdLoading.value = true
  try {
    await changePassword({ oldPassword: pwdForm.oldPassword, newPassword: pwdForm.newPassword })
    ElMessage.success('密码修改成功，请使用新密码重新登录')
    await userStore.logout()
    router.push('/login')
  } catch (e) {
    // 拦截器统一提示
  } finally {
    pwdLoading.value = false
  }
}
</script>
