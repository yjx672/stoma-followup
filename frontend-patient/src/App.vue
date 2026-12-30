<template>
  <div class="app-shell" :class="{ 'has-tab': showTab }">
    <router-view />
    <TabBar v-if="showTab" />
    <DisclaimerBar :above-tab="showTab" />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, watchEffect } from 'vue'
import { useRoute } from 'vue-router'
import DisclaimerBar from './components/DisclaimerBar.vue'
import TabBar from './components/TabBar.vue'
import { usePatientAuthStore } from './stores/patientAuth'

const route = useRoute()
const auth = usePatientAuthStore()
const showTab = computed(() => route.meta?.tab === true)

watchEffect(() => {
  document.documentElement.classList.toggle('font-large', auth.fontLarge)
})

let recovering = false
async function onSessionInvalid() {
  if (recovering) return
  recovering = true
  try {
    await auth.autoLogin()
    recovering = false
    window.location.reload()
  } catch {
    auth.clearSession()
    recovering = false
    if (route.name !== 'bind') window.location.hash = '#/bind'
  }
}
onMounted(() => window.addEventListener('patient-session-invalid', onSessionInvalid))
onBeforeUnmount(() => window.removeEventListener('patient-session-invalid', onSessionInvalid))
</script>