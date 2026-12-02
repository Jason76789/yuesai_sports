<template>
  <main class="login-page">
    <aside class="login-visual" aria-label="田径运动摄影">
      <img src="/images/athletics.jpg" alt="田径运动员在起跑线上准备出发" data-source="https://unsplash.com/photos/9HI8UJMSdZA" data-subject="athletics" />
      <a class="photo-credit" href="https://unsplash.com/photos/9HI8UJMSdZA" target="_blank" rel="noreferrer">Photography · Braden Collum / Unsplash</a>
    </aside>
    <section class="login-main">
      <a class="login-wordmark" href="/login" aria-label="跃赛首页">
        <img class="login-logo" src="/logo.svg" alt="跃赛" />
        <span>高校田径赛事管理系统</span>
      </a>
      <div class="login-box">
        <h1>登录跃赛</h1>
        <p class="login-hint">使用学校分配的账号，进入赛事工作台。</p>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @keyup.enter="onSubmit">
          <el-form-item label="账号" prop="username">
            <el-input
              v-model="form.username"
              size="large"
              placeholder="请输入账号"

              autocomplete="username"
            />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              size="large"
              type="password"
              placeholder="请输入密码"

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
              登录
            </el-button>
          </el-form-item>
        </el-form>
      </div>
      <p class="register-note">账号由管理员统一分配，暂不开放自主注册</p>
    </section>

  </main>
</template>
<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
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
.login-page { min-height: 100dvh; display: grid; grid-template-columns: 52% 48%; background: var(--color-bg-card); }
.login-main { display: flex; flex-direction: column; min-width: 0; padding: 48px 56px 32px; }
.login-wordmark { display: flex; align-items: center; gap: 20px; color: var(--color-text-primary); text-decoration: none; }
.login-logo { display: block; height: 40px; width: auto; max-width: 100%; }
.login-wordmark span { border-left: 1px solid var(--color-divider); padding-left: 20px; font-size: 12px; font-weight: 400; letter-spacing: 0; color: var(--color-text-muted); }
.login-box { width: min(100%, 360px); margin: auto; padding: 80px 0; }
h1 { font-size: 32px; font-weight: 500; letter-spacing: -1px; margin: 0; }
.login-hint { color: var(--color-text-muted); font-size: 13px; line-height: 1.8; margin: 12px 0 40px; }
.login-box :deep(.el-form-item) { margin-bottom: 24px; }
.login-box :deep(.el-input__wrapper) { min-height: 46px; box-shadow: 0 0 0 1px var(--color-divider) inset; border-radius: 6px; }
.login-box :deep(.el-form-item__label) { font-size: 13px; padding-bottom: 8px; }
.login-button { min-height: 46px !important; margin-top: 8px; border-radius: 6px; }
.register-note { text-align: center; color: var(--color-text-muted); font-size: 11px; line-height: 1.8; margin: 0; }
.login-visual { position: relative; min-width: 0; overflow: hidden; margin: 16px 0 16px 16px; border-radius: 8px; background: var(--color-primary); }
.login-visual img { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; object-position: 47% center; filter: saturate(.58) brightness(.78); }
.photo-credit { position: absolute; bottom: 24px; left: 48px; font-size: 10px; color: var(--color-on-dark); text-decoration: none; opacity: .8; }
@media(max-width:1024px) { .login-main { padding: 32px; } .login-wordmark { flex-wrap: wrap; gap: 12px; } .login-wordmark span { border: 0; padding: 0; width: 100%; } }
@media(max-width:640px) { .login-page { display: flex; flex-direction: column; } .login-main { min-height: 100dvh; padding: 32px 28px 24px; } .login-box { padding: 64px 0; } .login-visual { display: none; } .login-wordmark { flex-direction: row; align-items: center; gap: 12px; } .login-logo { height: 34px; } .login-wordmark span { width: auto; font-size: 11px; } }
</style>
