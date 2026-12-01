/**
 * 通用格式化工具：时间、参赛号、成绩、状态文案，全部纯函数、无第三方依赖。
 */

/** 状态字符串 → 中文文案（覆盖赛事/报名/成绩/公告/赛程/成绩状态） */
const STATUS_TEXT = {
  // 赛事状态
  DRAFT: '草稿',
  REGISTRATION: '报名中',
  CLOSED: '报名结束',
  RUNNING: '比赛中',
  FINISHED: '已结束',
  // 报名状态
  PENDING_LEADER: '待院系审核',
  PENDING_ADMIN: '待管理员复核',
  APPROVED: '已通过',
  REJECTED: '已驳回',
  WITHDRAWN: '已撤回',
  // 成绩状态 / 成绩记录状态
  PUBLISHED: '已发布',
  NOT_REQUIRED: '无需编排',
  NORMAL: '正常',
  DNS: '弃权',
  FOUL: '犯规',
  // 赛程状态
  NONE: '未编排',
  // 审核决定
  APPROVE: '通过',
  REJECT: '驳回',
}

/** 角色文案 */
const ROLE_TEXT = { ATHLETE: '运动员', LEADER: '领队', ADMIN: '管理员' }

/** 性别文案 */
const GENDER_TEXT = { MALE: '男', FEMALE: '女' }

/** 项目类别文案 */
const EVENT_TYPE_TEXT = { TRACK: '径赛', FIELD: '田赛' }

/** 成绩单位文案 */
const SCORE_UNIT_TEXT = { SECOND: '秒', METER: '米' }

/**
 * 格式化日期时间为 yyyy-MM-dd HH:mm:ss；兼容 'T' 分隔的 ISO 串与时间戳。
 * @param {string|number|null|undefined} value
 * @returns {string}
 */
export function formatDateTime(value) {
  if (value === null || value === undefined || value === '') return '—'
  if (typeof value === 'number') value = new Date(value)
  if (value instanceof Date) {
    const p = (n) => String(n).padStart(2, '0')
    return `${value.getFullYear()}-${p(value.getMonth() + 1)}-${p(value.getDate())} ${p(value.getHours())}:${p(value.getMinutes())}:${p(value.getSeconds())}`
  }
  const text = String(value).replace('T', ' ')
  // 去掉毫秒与时区后缀，保留 "yyyy-MM-dd HH:mm:ss"
  return text.replace(/\.\d+/, '').replace(/Z$/, '').slice(0, 19)
}

/**
 * 格式化为 yyyy-MM-dd。
 * @param {string|Date|null|undefined} value
 * @returns {string}
 */
export function formatDate(value) {
  const text = formatDateTime(value)
  return text === '—' ? '—' : text.slice(0, 10)
}

/**
 * 参赛号：由报名 ID 格式化为 R%06d。
 * @param {number|string|null|undefined} id
 * @returns {string}
 */
export function participantNo(id) {
  if (id === null || id === undefined || id === '') return '—'
  return `R${String(id).padStart(6, '0')}`
}

/** 状态文案 */
export function statusText(status) {
  if (!status) return '—'
  return STATUS_TEXT[status] || status
}

/** 角色文案 */
export function roleText(role) {
  return ROLE_TEXT[role] || '未知角色'
}

/** 性别文案 */
export function genderText(gender) {
  if (!gender) return '—'
  return GENDER_TEXT[gender] || gender
}

/** 项目类别文案 */
export function eventTypeText(type) {
  return EVENT_TYPE_TEXT[type] || '—'
}

/** 成绩单位文案 */
export function scoreUnitText(unit) {
  return SCORE_UNIT_TEXT[unit] || '—'
}

/**
 * 成绩展示：后端以字符串返回，前端直显不参与计算。
 * @param {string|number|null|undefined} score
 * @returns {string}
 */
export function scoreText(score) {
  if (score === null || score === undefined || score === '') return '—'
  return String(score)
}

/**
 * 顶栏角色标签：姓名（角色），领队附院系名。
 * @param {{realName?:string, role?:string, departmentName?:string}} user
 * @returns {string}
 */
export function roleLabel(user = {}) {
  const name = user.realName || user.username || '用户'
  if (user.role === 'LEADER') {
    const dept = user.departmentName || '本院'
    return `${name}（${dept}领队）`
  }
  if (user.role === 'ADMIN') return `${name}（系统管理员）`
  return `${name}（运动员）`
}
