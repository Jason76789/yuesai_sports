/**
 * 表单校验规则集合：驳回原因必填、成绩三位小数、账号字段等。
 * 与《接口说明》DTO 校验保持一致。
 */

/** 驳回原因必填（仅驳回时由页面动态挂载） */
export const requiredReasonRule = [
  { required: true, message: '请填写驳回原因', trigger: 'blur' },
  { max: 200, message: '原因不超过 200 字', trigger: 'blur' },
]

/** 成绩：正常成绩 > 0 且最多三位小数 */
export function scoreRule(statusField) {
  return [
    {
      validator: (_rule, value, callback) => {
        if (value === null || value === undefined || value === '') {
          callback(new Error('请填写成绩'))
          return
        }
        const text = String(value)
        if (!/^\d+(\.\d{1,3})?$/.test(text)) {
          callback(new Error('成绩须为正数且最多三位小数'))
          return
        }
        if (Number(text) <= 0) {
          callback(new Error('成绩须大于 0'))
          return
        }
        callback()
      },
      trigger: 'blur',
    },
  ]
}

/** 手机号（可空） */
export const phoneRule = [
  { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' },
]

/** 账号必填 */
export const requiredUsernameRule = [
  { required: true, message: '请输入账号', trigger: 'blur' },
  { min: 3, max: 50, message: '账号长度 3-50 位', trigger: 'blur' },
]

/** 院系名称必填 */
export const requiredNameRule = [{ required: true, message: '请输入名称', trigger: 'blur' }]
