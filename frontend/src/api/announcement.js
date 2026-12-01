import { get, post, put } from './request'

/** 通用：已发布公告（首页抽屉） */
export function publishedAnnouncements(meetId) {
  return get(`/meets/${meetId}/announcements`)
}

/** 管理员：公告列表（含草稿/撤回） */
export function adminAnnouncements(meetId) {
  return get(`/admin/meets/${meetId}/announcements`)
}

/** 管理员：新建公告 */
export function createAnnouncement(meetId, data) {
  return post(`/admin/meets/${meetId}/announcements`, data)
}

/** 管理员：修改 / 发布 / 撤回公告 */
export function updateAnnouncement(id, data) {
  return put(`/admin/announcements/${id}`, data)
}
