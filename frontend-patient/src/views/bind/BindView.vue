<template>
  <div class="bind-page">
    <van-nav-bar title="绑定随访档案" :border="false" />

    <div class="bind-content">
      <div class="welcome">
        <h1>您好，欢迎使用造口术后随访</h1>
        <p>请输入医护人员提供的绑定码和手机号，完成档案绑定。</p>
      </div>

      <div class="card">
        <van-field
          v-model="code"
          label="绑定码"
          placeholder="请输入 6 位绑定码"
          maxlength="6"
          type="digit"
        />
        <van-field
          v-model="phone"
          label="手机号"
          placeholder="请输入手机号"
          maxlength="11"
          type="tel"
        />
        <van-button class="bind-button" type="primary" block round @click="handleBind">
          绑定并进入
        </van-button>
      </div>

      <p class="disclaimer">
        本系统仅用于术后健康管理辅助，不能替代医生面诊和诊断。如出现剧烈腹痛、大量出血、造口严重异常等紧急情况，请立即前往医院或拨打 120。
      </p>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { NavBar, Field, Button, showToast } from 'vant'
import { usePatientAuthStore } from '../../stores/patientAuth'

const router = useRouter()
const auth = usePatientAuthStore()
const code = ref('')
const phone = ref('')

function handleBind() {
  if (!/^\d{6}$/.test(code.value)) {
    showToast('请输入 6 位绑定码')
    return
  }
  if (!/^1\d{10}$/.test(phone.value)) {
    showToast('请输入正确的手机号')
    return
  }
  auth.setBinding('demo-patient-token')
  showToast('绑定成功')
  router.replace('/home')
}
</script>

<style scoped>
.bind-page {
  min-height: 100vh;
}

.bind-content {
  padding: 16px;
}

.welcome {
  padding: 8px 4px 16px;
}

.welcome h1 {
  margin: 0 0 8px;
  font-size: 21px;
  line-height: 1.4;
  color: #17252a;
}

.welcome p {
  margin: 0;
  font-size: 15px;
  line-height: 1.7;
  color: #63747b;
}

.card :deep(.van-field) {
  padding-left: 0;
  padding-right: 0;
  font-size: 16px;
}

.bind-button {
  margin-top: 18px;
}
</style>