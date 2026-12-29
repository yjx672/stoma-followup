<template>
  <div class="login-page">
    <div class="login-card">
      <div class="brand-tag">STOMA FOLLOW-UP</div>
      <h1>医护工作台登录</h1>
      <p class="subtitle">重医附一院肠外科造口术后随访系统</p>

      <el-form @submit.prevent="handleLogin">
        <el-form-item label="账号">
          <el-input v-model="username" size="large" placeholder="请输入工号 / 账号" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input
            v-model="password"
            size="large"
            type="password"
            show-password
            placeholder="请输入密码"
          />
        </el-form-item>
        <el-button class="login-button" type="primary" size="large" native-type="submit">
          登录
        </el-button>
      </el-form>

      <p class="tip">当前为骨架占位登录，后续接入 POST /api/auth/login。</p>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const username = ref('')
const password = ref('')

function handleLogin() {
  if (!username.value.trim() || !password.value.trim()) {
    ElMessage.warning('请输入账号和密码')
    return
  }
  auth.setLogin('demo-admin-token', username.value.trim())
  ElMessage.success('骨架登录成功')
  router.replace('/workbench')
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #e8f2ee 0%, #f4f7f9 52%, #e6eef7 100%);
}

.login-card {
  width: 420px;
  padding: 36px 36px 24px;
  background: #ffffff;
  border-radius: 12px;
  box-shadow: 0 16px 40px rgba(23, 62, 50, 0.12);
}

.brand-tag {
  font-size: 12px;
  letter-spacing: 1.5px;
  font-weight: 600;
  color: #0f7b6c;
}

h1 {
  margin: 12px 0 6px;
  font-size: 24px;
  color: #17252a;
}

.subtitle {
  margin: 0 0 24px;
  font-size: 14px;
  color: #6b7a82;
}

.login-button {
  width: 100%;
  margin-top: 8px;
}

.tip {
  margin: 18px 0 0;
  font-size: 12px;
  color: #8a969c;
  text-align: center;
}
</style>