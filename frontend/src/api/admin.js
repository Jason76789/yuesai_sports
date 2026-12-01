import { get, post, put } from './request'

/** 院系列表 */
export function listDepartments() {
  return get('/admin/departments')
}

/** 新建院系 */
export function createDepartment(data) {
  return post('/admin/departments', data)
}

/** 编辑 / 停用院系 */
export function updateDepartment(id, data) {
  return put(`/admin/departments/${id}`, data)
}

/** 账号列表（支持 page / size / role / deptId / enabled 筛选） */
export function listUsers(params = {}) {
  return get('/admin/users', params)
}

/** 创建账号 */
export function createUser(data) {
  return post('/admin/users', data)
}

/** 编辑 / 停用账号 */
export function updateUser(id, data) {
  return put(`/admin/users/${id}`, data)
}

/** 重置密码 */
export function resetPassword(id) {
  return post(`/admin/users/${id}/reset-password`)
}

/** 查询本届业务日志（支持 businessType / action 筛选） */
export function operationLogs(meetId, params = {}) {
  return get(`/admin/meets/${meetId}/operation-logs`, params)
}
