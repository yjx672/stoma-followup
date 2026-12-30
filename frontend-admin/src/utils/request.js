import axios from 'axios'
import { ElMessage } from 'element-plus'

const service = axios.create({ baseURL: '/api', timeout: 30000 })

service.interceptors.request.use((config) => {
  const token = localStorage.getItem('stoma_admin_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

function redirectLogin() {
  localStorage.removeItem('stoma_admin_token')
  localStorage.removeItem('stoma_admin_user')
  localStorage.removeItem('stoma_admin_menus')
  if (!location.hash.startsWith('#/login')) location.hash = '#/login'
}

service.interceptors.response.use(
  (res) => {
    const newToken = res.headers['x-new-token']
    if (newToken) localStorage.setItem('stoma_admin_token', newToken)
    if (res.config.responseType === 'blob') return res
    const body = res.data
    if (body && body.code === 200) return body.data
    const err = new Error(body?.message || '请求失败')
    err.code = body?.code
    if (!res.config.silent) ElMessage.error(err.message)
    return Promise.reject(err)
  },
  (error) => {
    const status = error.response?.status
    const body = error.response?.data
    let msg = body?.message || error.message || '网络异常，请稍后重试'
    if (status === 401) {
      msg = body?.message || '登录已过期，请重新登录'
      redirectLogin()
    } else if (status === 403) {
      msg = body?.message || '无权执行该操作'
    }
    if (!error.config?.silent) ElMessage.error(msg)
    const err = new Error(msg)
    err.code = body?.code
    err.status = status
    return Promise.reject(err)
  }
)

export function request(config) {
  return service.request(config)
}

export async function downloadWithAuth(url, filename) {
  const res = await service.get(url, { responseType: 'blob' })
  const blob = res.data
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = filename || 'download'
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  setTimeout(() => URL.revokeObjectURL(link.href), 3000)
}

export default service