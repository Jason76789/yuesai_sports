import { get, post, put, download } from './request'

/** 通用：已发布赛程（支持日期、场地、项目筛选） */
export function publishedSchedule(meetId, params = {}) {
  return get(`/meets/${meetId}/schedule`, params)
}

/** 管理员：草稿/正式赛程及未安排信息、scheduleVersion */
export function adminSchedule(meetId) {
  return get(`/admin/meets/${meetId}/schedule`)
}

/** 管理员：生成初稿 { scheduleVersion } */
export function generateSchedule(meetId, scheduleVersion) {
  return post(`/admin/meets/${meetId}/schedule/generate`, { scheduleVersion })
}

/** 管理员：单组调整 { scheduleVersion, slotId, members } */
export function adjustGroup(id, data) {
  return put(`/admin/schedule-groups/${id}`, data)
}

/** 管理员：发布（携带 scheduleVersion） */
export function publishSchedule(meetId, scheduleVersion) {
  return post(`/admin/meets/${meetId}/schedule/publish`, { scheduleVersion })
}

/** 管理员：撤销发布（携带 scheduleVersion） */
export function unpublishSchedule(meetId, scheduleVersion) {
  return post(`/admin/meets/${meetId}/schedule/unpublish`, { scheduleVersion })
}

/** 管理员：导出秩序册（文件流） */
export function exportSchedule(meetId, filename = '秩序册.xlsx') {
  return download(`/admin/meets/${meetId}/schedule/export`, {}, filename)
}
