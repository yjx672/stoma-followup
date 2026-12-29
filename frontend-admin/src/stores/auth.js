import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('stoma_admin_token') || '')
  const userName = ref(localStorage.getItem('stoma_admin_name') || '')

  function setLogin(newToken, name = '医护用户') {
    token.value = newToken
    userName.value = name
    localStorage.setItem('stoma_admin_token', newToken)
    localStorage.setItem('stoma_admin_name', name)
  }

  function logout() {
    token.value = ''
    userName.value = ''
    localStorage.removeItem('stoma_admin_token')
    localStorage.removeItem('stoma_admin_name')
  }

  return { token, userName, setLogin, logout }
})