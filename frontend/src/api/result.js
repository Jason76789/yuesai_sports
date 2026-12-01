import { get, post, put } from './request'

/** 通用：已发布项目成绩 */
export function publishedResults(eventId) {
  return get(`/events/${eventId}/results`)
}

/** 管理员：参赛名单和成绩草稿 */
export function adminResults(eventId) {
  return get(`/admin/events/${eventId}/results`)
}

/** 管理员：批量保存草稿 { items: [{registrationId,status,score}] } */
export function saveResults(eventId, items) {
  return put(`/admin/events/${eventId}/results`, { items })
}

/** 管理员：发布成绩 */
export function publishResults(eventId) {
  return post(`/admin/events/${eventId}/results/publish`)
}

/** 管理员：撤销发布 { reason } */
export function unpublishResults(eventId, reason) {
  return post(`/admin/events/${eventId}/results/unpublish`, { reason })
}
