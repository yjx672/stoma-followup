import axios from 'axios'
import { showToast } from 'vant'

export const KEYS = {
  jwt: 'stoma_patient_jwt',
  device: 'stoma_patient_device',
  profile: 'stoma_patient_profile',
  fontLarge: 'stoma_patient_font_large',
  sessionKey: 'stoma_patient_ai_session'
}

const service = axios.create({ baseURL: '/api', timeout: 30000 })

service.interceptors.request.use((config) => {
  if (!config.skipAuth) {
    const jwt = localStorage.getItem(KEYS.jwt)
    if (jwt) config.headers.Authorization = `Bearer ${jwt}`
    const device = localStorage.getItem(KEYS.device)
    if (device && !config.headers['X-Patient-Token']) config.headers['X-Patient-Token'] = device
  }
  return config
})

function handleInvalidSession(silent) {
  localStorage.removeItem(KEYS.jwt)
  localStorage.removeItem(KEYS.profile)
  if (!silent) showToast('登录已失效，正在尝试重新进入')
  window.dispatchEvent(new CustomEvent('patient-session-invalid'))
}

service.interceptors.response.use(
  (res) => {
    if (res.config.responseType === 'blob') return res
    const body = res.data
    if (body && body.code === 200) return body.data
    const err = new Error(body?.message || '请求失败，请稍后重试')
    err.code = body?.code
    if (!res.config.silent) showToast(err.message)
    return Promise.reject(err)
  },
  (error) => {
    const status = error.response?.status
    let body = error.response?.data
    if (body instanceof Blob) {
      // blob 请求出错时，响应体可能被包装为 JSON Blob
      setTimeout(() => {}, 0)
    }
    const code = body && typeof body === 'object' ? body.code : undefined
    if (status === 401 || code === 40101) {
      handleInvalidSession(error.config?.silent)
    }
    const msg = (body && body.message) || (status === 401 ? '登录已失效，请重新绑定' : '网络异常，请稍后重试')
    if (!error.config?.silent) showToast(msg)
    const err = new Error(msg)
    err.code = code || status
    err.status = status
    return Promise.reject(err)
  }
)

export async function downloadWithAuth(url, filename) {
  const res = await service.get(url, { responseType: 'blob' })
  const blob = new Blob([res.data], { type: 'application/pdf' })
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = filename || 'download.pdf'
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  setTimeout(() => URL.revokeObjectURL(link.href), 3000)
}

export default service