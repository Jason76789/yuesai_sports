import axios from 'axios'
import { ElMessage } from 'element-plus'
import { getToken, clearToken } from '@/utils/token'

/**
 * 统一请求封装：
 * - baseURL = /api，由 Vite 开发代理转发到后端 8080
 * - 请求拦截器注入 Authorization: Bearer <token>
 * - 响应拦截器解包后端统一响应 {code,message,data}
 * - 401 清令牌跳登录；503 提示稍后重试；其余错误提示 message 并抛出
 */
const request = axios.create({
  baseURL: '/api',
  timeout: 20000,
})

request.interceptors.request.use(
  (config) => {
    const token = getToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

/** 从响应体或错误体提取提示文案 */
function resolveMessage(payload, fallback) {
  if (payload && typeof payload === 'object') {
    return payload.message || fallback
  }
  return fallback
}

request.interceptors.response.use(
  (response) => {
    const config = response.config || {}
    // 文件流导出：直接返回二进制数据
    if (config.responseType === 'blob' || config.responseType === 'arraybuffer') {
      return response.data
    }
    const payload = response.data
    if (payload && payload.code === 200) {
      return payload.data
    }
    const message = resolveMessage(payload, '请求失败')
    if (!config.silentError) ElMessage.error(message)
    return Promise.reject(new Error(message))
  },
  (error) => {
    const config = error.config || {}
    const status = error.response?.status
    const message = resolveMessage(error.response?.data, error.message || '网络异常，请稍后重试')

    if (status === 401) {
      clearToken()
      sessionStorage.removeItem('yuesai_user')
      if (!config.silentError) ElMessage.error('登录已失效，请重新登录')
      // 整页跳转，确保 Pinia 展示态与路由守卫同步清空
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
    } else if (status === 503) {
      if (!config.silentError) ElMessage.error('服务暂不可用，请稍后重试')
    } else if (!config.silentError) {
      ElMessage.error(message)
    }
    return Promise.reject(error)
  }
)

/** GET 请求：params 为查询参数，config 可传 silentError 等 axios 配置 */
export function get(url, params = {}, config = {}) {
  return request.get(url, { ...config, params })
}

/** POST 请求 */
export function post(url, data = {}, config = {}) {
  return request.post(url, data, config)
}

/** PUT 请求 */
export function put(url, data = {}, config = {}) {
  return request.put(url, data, config)
}

/** DELETE 请求 */
export function del(url, config = {}) {
  return request.delete(url, config)
}

/**
 * 下载文件流（如秩序册导出）。失败时后端仍返回 JSON，此处做兼容解析。
 * @param {string} url 接口路径（相对 /api）
 * @param {object} params 查询参数
 * @param {string} filename 保存文件名
 */
export async function download(url, params = {}, filename = 'export.xlsx') {
  try {
    const blob = await request.get(url, { params, responseType: 'blob' })
    // 若后端失败返回 JSON，blob.type 为 application/json，需解析出 message
    if (blob instanceof Blob && blob.type.includes('json')) {
      const text = await blob.text()
      const payload = JSON.parse(text)
      ElMessage.error(payload.message || '导出失败')
      return false
    }
    const objectUrl = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = objectUrl
    link.download = filename
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    URL.revokeObjectURL(objectUrl)
    return true
  } catch (e) {
    return false
  }
}

export default request
