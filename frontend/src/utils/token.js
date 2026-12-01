/**
 * 令牌工具类：JWT 仅存 sessionStorage，按《接口说明》约定 Authorization: Bearer <token>
 * 不从 Cookie / URL / body 取令牌。
 */
const TOKEN_KEY = 'yuesai_token'

/** 读取令牌 */
export function getToken() {
  return sessionStorage.getItem(TOKEN_KEY) || ''
}

/** 写入令牌 */
export function setToken(token) {
  if (token) {
    sessionStorage.setItem(TOKEN_KEY, token)
  }
}

/** 清除令牌 */
export function clearToken() {
  sessionStorage.removeItem(TOKEN_KEY)
}

/** 是否存在令牌 */
export function hasToken() {
  return Boolean(getToken())
}
