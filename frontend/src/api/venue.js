import { get, post, put } from './request'

/** 场地列表 */
export function listVenues() {
  return get('/admin/venues')
}

/** 新建场地 */
export function createVenue(data) {
  return post('/admin/venues', data)
}

/** 编辑 / 停用场地（无删除接口） */
export function updateVenue(id, data) {
  return put(`/admin/venues/${id}`, data)
}
