import { get, post, put } from './request'

/** 账号密码登录 */
export function login(data) {
  return post('/auth/login', data)
}

/** 退出登录（删除 Redis 登录键） */
export function logout() {
  return post('/auth/logout')
}

/** 当前用户资料 */
export function me(config = {}) {
  return get('/auth/me', {}, config)
}

/** 修改本人联系方式 { phone } */
export function updateProfile(data) {
  return put('/auth/profile', data)
}

/** 修改密码 { oldPassword, newPassword } */
export function changePassword(data) {
  return put('/auth/password', data)
}
