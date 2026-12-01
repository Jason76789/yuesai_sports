<template>
  <div class="login-page">
    <div class="login-panel">
      <div class="brand-block">
        <div class="brand-logo">跃</div>
        <h1 class="brand-title">跃赛</h1>
        <p class="brand-subtitle">高校田径赛事报名管理系统</p>
        <div class="brand-desc">
          赛事报名 · 两级审核 · 赛程编排 · 成绩积分<br />
          让每一场校园赛事都有条不紊
        </div>
      </div>
      <div class="login-box">
        <h2 class="login-title">欢迎登录</h2>
        <p class="login-hint">请输入管理员分配的账号与密码</p>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @keyup.enter="onSubmit">
          <el-form-item label="账号" prop="username">
            <el-input
              v-model="form.username"
              size="large"
              placeholder="请输入账号"
              :prefix-icon="User"
              autocomplete="username"
            />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              size="large"
              type="password"
              placeholder="请输入密码"
              :prefix-icon="Lock"
              show-password
              autocomplete="current-password"
            />
          </el-form-item>
          <el-form-item>
            <el-button
              class="login-button"
              type="primary"
              size="large"
              style="width: 100%"
              :loading="userStore.loading"
              @click="onSubmit"
            >
              登 录
            </el-button>
          </el-form-item>
        </el-form>
        <p class="register-note">账号由管理员统一分配，暂不开放自主注册</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { User, Lock } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const formRef = ref(null)
const form = reactive({ username: '', password: '' })

const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

async function onSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  try {
    await userStore.login(form.username.trim(), form.password)
    ElMessage.success('登录成功')
    router.push('/home')
  } catch (e) {
    // 错误提示由 request 拦截器统一处理
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #eaf3f5 0%, #d5e6ea 100%);
  padding: 24px;
}
.login-panel {
  width: 860px;
  max-width: 100%;
  min-height: 470px;
  display: flex;
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 18px 50px rgba(13, 74, 84, 0.18);
  background: var(--color-bg-card);
}
.brand-block {
  width: 42%;
  background: linear-gradient(160deg, #0d4a54 0%, #0a3740 100%);
  color: #fff;
  padding: 48px 40px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.brand-logo {
  width: 52px;
  height: 52px;
  border-radius: 12px;
  background: var(--color-accent);
  font-size: 28px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 20px;
}
.brand-title {
  font-size: 38px;
  font-weight: 700;
  margin: 0;
  letter-spacing: 4px;
}
.brand-subtitle {
  font-size: 15px;
  color: #a8c6cd;
  margin: 8px 0 32px;
}
.brand-desc {
  font-size: 13px;
  color: #bcd4da;
  line-height: 2;
}
.login-box {
  flex: 1;
  padding: 48px 52px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.login-title {
  font-size: 24px;
  font-weight: 700;
  margin: 0;
  color: var(--color-text-primary);
}
.login-hint {
  font-size: 13px;
  color: var(--color-text-muted);
  margin: 8px 0 28px;
}
.login-button {
  letter-spacing: 4px;
}
.register-note {
  text-align: center;
  font-size: 12px;
  color: var(--color-text-muted);
  margin: 20px 0 0;
}

@media (max-width: 760px) {
  .login-panel {
    flex-direction: column;
  }
  .brand-block {
    width: 100%;
    padding: 28px;
  }
  .login-box {
    padding: 28px;
  }
}
</style>
