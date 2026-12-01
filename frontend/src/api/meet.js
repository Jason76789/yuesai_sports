import { get, post, put } from './request'

/** 赛事列表（非管理员不显示草稿） */
export function listMeets(params = {}, config = {}) {
  return get('/meets', params, config)
}

/** 赛事详情 */
export function getMeet(id) {
  return get(`/meets/${id}`)
}

/** 管理员：全部赛事列表（含草稿，供往届 Tab） */
export function adminListMeets(params = {}) {
  return get('/admin/meets', params)
}

/** 管理员：创建草稿赛事 */
export function createMeet(data) {
  return post('/admin/meets', data)
}

/** 管理员：更新可编辑规则 */
export function updateMeet(id, data) {
  return put(`/admin/meets/${id}`, data)
}

/** 管理员：状态流转 { targetStatus } */
export function transitionMeet(id, targetStatus) {
  return post(`/admin/meets/${id}/transition`, { targetStatus })
}
