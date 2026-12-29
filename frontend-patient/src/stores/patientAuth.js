import { defineStore } from 'pinia'
import { ref } from 'vue'

export const usePatientAuthStore = defineStore('patientAuth', () => {
  const token = ref(localStorage.getItem('stoma_patient_token') || '')
  const patientName = ref(localStorage.getItem('stoma_patient_name') || '患者朋友')

  function setBinding(newToken, name = '患者朋友') {
    token.value = newToken
    patientName.value = name
    localStorage.setItem('stoma_patient_token', newToken)
    localStorage.setItem('stoma_patient_name', name)
  }

  function clearBinding() {
    token.value = ''
    patientName.value = '患者朋友'
    localStorage.removeItem('stoma_patient_token')
    localStorage.removeItem('stoma_patient_name')
  }

  return { token, patientName, setBinding, clearBinding }
})