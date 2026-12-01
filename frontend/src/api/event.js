import { get, post, put, del } from './request'

/** 项目列表（含组别筛选） */
export function listEvents(meetId, params = {}) {
  return get(`/meets/${meetId}/events`, params)
}

/** 项目详情（规则、预计时段、报名数） */
export function getEvent(id) {
  return get(`/events/${id}`)
}

/** 管理员：创建项目 */
export function createEvent(meetId, data) {
  return post(`/admin/meets/${meetId}/events`, data)
}

/** 管理员：编辑项目 */
export function updateEvent(id, data) {
  return put(`/admin/events/${id}`, data)
}

/** 管理员：删除草稿项目（无报名无赛程） */
export function deleteEvent(id) {
  return del(`/admin/events/${id}`)
}

/** 管理员：候选时段列表 */
export function listSlots(eventId) {
  return get(`/admin/events/${eventId}/slots`)
}

/** 管理员：新增候选时段 */
export function createSlot(eventId, data) {
  return post(`/admin/events/${eventId}/slots`, data)
}

/** 管理员：修改候选时段 */
export function updateSlot(id, data) {
  return put(`/admin/slots/${id}`, data)
}

/** 管理员：删除未被赛程引用的候选时段 */
export function deleteSlot(id) {
  return del(`/admin/slots/${id}`)
}
