import { get } from './request'

/** 通用报名统计、已发布积分；审核分布由后端按角色过滤 */
export function meetStatistics(meetId) {
  return get(`/meets/${meetId}/statistics`)
}

/** 院系列会积分（按已发布项目汇总） */
export function standings(meetId) {
  return get(`/meets/${meetId}/standings`)
}
