import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { getToken, setToken, clearToken } from '@/utils/token'
import { login as loginApi, logout as logoutApi, me as meApi } from '@/api/auth'

const USER_CACHE_KEY = 'yuesai_user'

/** 从 sessionStorage 还原展示态用户资料（非权限依据，权限以后端为准） */
function readCache() {
  try {
    const raw = sessionStorage.getItem(USER_CACHE_KEY)
    return raw ? JSON.parse(raw) : null
  } catch (e) {
    return null
  }
}

/**
 * 用户展示态：资料 / 角色 / 令牌。角色仅用于菜单与路由的展示控制，
 * 真实权限完全由后端依据数据库判定（架构文档 §8.4）。
 */
export const useUserStore = defineStore('user', () => {
  const token = ref(getToken())
  const user = ref(readCache())
  const loading = ref(false)

  const role = computed(() => user.value?.role || '')
  const realName = computed(() => user.value?.realName || '')
  const departmentName = computed(() => user.value?.departmentName || '')
  const isLoggedIn = computed(() => Boolean(token.value))

  function setUser(nextUser) {
    user.value = nextUser || null
    if (nextUser) {
      sessionStorage.setItem(USER_CACHE_KEY, JSON.stringify(nextUser))
    } else {
      sessionStorage.removeItem(USER_CACHE_KEY)
    }
  }

  /** 登录：写令牌并缓存登录响应内的用户资料 */
  async function login(username, password) {
    loading.value = true
    try {
      const data = await loginApi({ username, password })
      token.value = data.token
      setToken(data.token)
      setUser(data.user || null)
      return data
    } finally {
      loading.value = false
    }
  }

  /** 退出：尽力通知后端删除 Redis 登录键，本地令牌无论如何都清除 */
  async function logout() {
    try {
      if (token.value) await logoutApi()
    } catch (e) {
      // 503 等异常不影响本地退出
    } finally {
      token.value = ''
      clearToken()
      setUser(null)
    }
  }

  /** 刷新当前用户资料（静默失败用于启动恢复） */
  async function fetchMe(silent = false) {
    try {
      const data = await meApi({ silentError: silent })
      setUser(data)
      return data
    } catch (e) {
      return null
    }
  }

  /** 更新本地缓存的资料（如个人中心修改手机号后） */
  function patchUser(patch) {
    setUser({ ...(user.value || {}), ...patch })
  }

  return {
    token,
    user,
    loading,
    role,
    realName,
    departmentName,
    isLoggedIn,
    login,
    logout,
    fetchMe,
    setUser,
    patchUser,
  }
})
