import { defineStore } from 'pinia'
import request, { KEYS } from '../utils/request'

function readProfile() {
  try { return JSON.parse(localStorage.getItem(KEYS.profile) || 'null') } catch { return null }
}

export const usePatientAuthStore = defineStore('patientAuth', {
  state: () => ({
    jwt: localStorage.getItem(KEYS.jwt) || '',
    deviceToken: localStorage.getItem(KEYS.device) || '',
    profile: readProfile(),
    fontLarge: localStorage.getItem(KEYS.fontLarge) === '1'
  }),
  actions: {
    setSession(data) {
      if (data?.jwt) {
        this.jwt = data.jwt
        localStorage.setItem(KEYS.jwt, data.jwt)
      }
      if (data?.patientDeviceToken) {
        this.deviceToken = data.patientDeviceToken
        localStorage.setItem(KEYS.device, data.patientDeviceToken)
      }
      if (data?.patientSummary) this.setProfile(data.patientSummary)
    },
    setProfile(summary) {
      this.profile = summary || null
      if (summary) localStorage.setItem(KEYS.profile, JSON.stringify(summary))
      else localStorage.removeItem(KEYS.profile)
    },
    toggleFontLarge() {
      this.fontLarge = !this.fontLarge
      localStorage.setItem(KEYS.fontLarge, this.fontLarge ? '1' : '0')
    },
    async autoLogin() {
      const device = this.deviceToken || localStorage.getItem(KEYS.device)
      if (!device) throw new Error('未找到本机绑定凭证')
      const data = await request.post('/public/patient/auto-login', null, {
        headers: { 'X-Patient-Token': device },
        skipAuth: true,
        silent: true
      })
      this.deviceToken = device
      localStorage.setItem(KEYS.device, device)
      this.setSession(data)
      return data
    },
    clearSession() {
      this.jwt = ''
      this.deviceToken = ''
      this.profile = null
      localStorage.removeItem(KEYS.jwt)
      localStorage.removeItem(KEYS.device)
      localStorage.removeItem(KEYS.profile)
    }
  }
})