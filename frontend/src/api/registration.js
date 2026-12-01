import { get, post } from './request'

/** 运动员：本人报名 / 重提 */
export function submitRegistration(eventId) {
  return post(`/events/${eventId}/registration`)
}

/** 运动员：我的报名（可按 meetId / status 筛选） */
export function myRegistrations(params = {}) {
  return get('/registrations/mine', params)
}

/** 运动员：撤回报名 */
export function withdrawRegistration(id) {
  return post(`/registrations/${id}/withdraw`)
}

/** 领队：本院报名列表 */
export function leaderRegistrations(params = {}) {
  return get('/leader/registrations', params)
}

/** 领队：报名详情与审核历史 */
export function leaderRegistrationDetail(id) {
  return get(`/leader/registrations/${id}`)
}

/** 领队：初审 { decision, reason } */
export function leaderReview(id, data) {
  return post(`/leader/registrations/${id}/review`, data)
}

/** 管理员：全部报名列表 */
export function adminRegistrations(params = {}) {
  return get('/admin/registrations', params)
}

/** 管理员：报名详情与历史 */
export function adminRegistrationDetail(id) {
  return get(`/admin/registrations/${id}`)
}

/** 管理员：复核 { decision, reason } */
export function adminReview(id, data) {
  return post(`/admin/registrations/${id}/review`, data)
}
