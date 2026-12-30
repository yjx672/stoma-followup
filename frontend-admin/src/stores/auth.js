import { defineStore } from 'pinia'
import request from '../utils/request'

function readJson(key, fallback) {
  try {
    const raw = localStorage.getItem(key)
    return raw ? JSON.parse(raw) : fallback
  } catch {
    return fallback
  }
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('stoma_admin_token') || '',
    user: readJson('stoma_admin_user', null),
    menus: readJson('stoma_admin_menus', [])
  }),
  getters: {
    isAdmin: (s) => s.user?.role === 'DEPT_ADMIN',
    roleLabel: (s) => s.user?.roleName || (s.user?.role === 'DEPT_ADMIN' ? '科室负责人' : '医护人员')
  },
  actions: {
    async login(username, password) {
      const data = await request.post('/auth/staff/login', { username, password })
      this.token = data.jwt
      this.user = data.user
      this.menus = Array.isArray(data.menus) ? data.menus : []
      localStorage.setItem('stoma_admin_token', data.jwt)
      localStorage.setItem('stoma_admin_user', JSON.stringify(data.user))
      localStorage.setItem('stoma_admin_menus', JSON.stringify(this.menus))
      return data
    },
    async refreshMe() {
      const data = await request.get('/auth/me')
      this.user = data.user || data
      localStorage.setItem('stoma_admin_user', JSON.stringify(this.user))
      return data
    },
    async logout() {
      try {
        await request.post('/auth/staff/logout', null, { silent: true })
      } catch {
        // 即使后端登出失败也清理本地会话
      }
      this.clear()
    },
    clear() {
      this.token = ''
      this.user = null
      this.menus = []
      localStorage.removeItem('stoma_admin_token')
      localStorage.removeItem('stoma_admin_user')
      localStorage.removeItem('stoma_admin_menus')
    }
  }
})