<template>
  <div class="login-page">
    <div class="login-shell">
      <section class="intro">
        <div class="intro-badge">STOMA CARE · 规范化随访</div>
        <h1>造口术后随访<br />一体化管理平台</h1>
        <p class="intro-text">连接医院、医护与患者，覆盖术后 180 天全程随访、智能问答、人工咨询、健康宣教与康复报告。</p>
        <div class="feature-list">
          <div class="feature"><span>01</span><div><strong>全程随访计划</strong><p>D0 / D7 / D30 / D90 / D180 五时点自动生成与调整审批</p></div></div>
          <div class="feature"><span>02</span><div><strong>智能问答与急症拦截</strong><p>急症词优先识别，自动转人工工单，普通咨询基于院内知识库</p></div></div>
          <div class="feature"><span>03</span><div><strong>配置生效与可追溯</strong><p>量表、模板、规则经确认后生效，全流程留痕与隐私保护</p></div></div>
        </div>
        <div class="hospital">重庆医科大学附属第一医院 · 胃肠外科 / 造口门诊</div>
      </section>

      <section class="panel">
        <div class="panel-head">
          <div class="panel-logo">愈</div>
          <div>
            <h2>医护工作台登录</h2>
            <p>请使用科室分配的账号登录</p>
          </div>
        </div>
        <el-form :model="form" label-position="top" @submit.prevent="submit">
          <el-form-item label="账号">
            <el-input v-model.trim="form.username" size="large" placeholder="请输入工号 / 账号" autocomplete="username" @keyup.enter="submit" />
          </el-form-item>
          <el-form-item label="密码">
            <el-input v-model="form.password" type="password" size="large" show-password placeholder="请输入密码" autocomplete="current-password" @keyup.enter="submit" />
          </el-form-item>
          <el-button class="submit-btn" type="primary" size="large" :loading="loading" @click="submit">登 录</el-button>
        </el-form>
        <div class="demo-tip">
          <strong>演示账号</strong>
          <span>管理员：admin / Admin@123</span>
          <span>医生：doctor / Doctor@123（首次登录需修改密码）</span>
        </div>
        <div class="foot-note">仅限院内授权人员使用，操作全程留痕审计</div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../../stores/auth'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const loading = ref(false)
const form = reactive({ username: '', password: '' })

async function submit() {
  if (!form.username || !form.password) return ElMessage.warning('请输入账号和密码')
  loading.value = true
  try {
    const data = await auth.login(form.username, form.password)
    if (data.pwdMustChange) ElMessage.warning('您正在使用初始密码，请登录后尽快修改密码')
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/workbench'
    router.replace(redirect.startsWith('/') ? redirect : '/workbench')
  } catch {
    // 错误提示由请求拦截器统一展示
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh; display: flex; align-items: center; justify-content: center; padding: 28px;
  background:
    radial-gradient(circle at 12% 18%, rgba(76, 201, 176, .26), transparent 34%),
    radial-gradient(circle at 88% 82%, rgba(47, 143, 255, .28), transparent 38%),
    linear-gradient(135deg, #071a35 0%, #0c2e5b 46%, #123f76 100%);
}
.login-shell { width: min(1080px, 100%); display: grid; grid-template-columns: 1.08fr .92fr; background: #fff; border-radius: 24px; overflow: hidden; box-shadow: 0 30px 80px rgba(2, 15, 38, .45); min-height: 590px; }
.intro { padding: 46px 42px; background: linear-gradient(160deg, #0c2c56 0%, #104685 62%, #0e5f8f 100%); color: #fff; display: flex; flex-direction: column; }
.intro-badge { display: inline-block; align-self: flex-start; padding: 6px 12px; border: 1px solid rgba(147, 214, 255, .4); border-radius: 999px; font-size: 12px; letter-spacing: 1.4px; color: #bde4ff; }
.intro h1 { font-size: 34px; line-height: 1.32; margin: 26px 0 14px; font-weight: 800; letter-spacing: .5px; }
.intro-text { color: #b9d4f1; line-height: 1.8; font-size: 14px; margin: 0 0 30px; max-width: 430px; }
.feature-list { display: flex; flex-direction: column; gap: 16px; }
.feature { display: flex; gap: 14px; align-items: flex-start; }
.feature > span { width: 34px; height: 34px; border-radius: 10px; background: rgba(255,255,255,.12); display: flex; align-items: center; justify-content: center; font-weight: 700; font-size: 12px; color: #8fe2ff; flex-shrink: 0; }
.feature strong { font-size: 14px; }
.feature p { margin: 4px 0 0; color: #9fbde0; font-size: 12.5px; line-height: 1.6; }
.hospital { margin-top: auto; padding-top: 28px; font-size: 12px; color: #8eb2d9; border-top: 1px solid rgba(255,255,255,.1); }
.panel { padding: 52px 44px 36px; display: flex; flex-direction: column; background: #fff; }
.panel-head { display: flex; align-items: center; gap: 14px; margin-bottom: 30px; }
.panel-logo { width: 48px; height: 48px; border-radius: 14px; background: linear-gradient(135deg, #1677ff, #0e9f8a); color: #fff; font-weight: 800; font-size: 22px; display: flex; align-items: center; justify-content: center; box-shadow: 0 8px 18px rgba(22,119,255,.25); }
.panel-head h2 { margin: 0 0 4px; font-size: 22px; color: #111827; }
.panel-head p { margin: 0; font-size: 13px; color: #6b7280; }
.panel :deep(.el-form-item__label) { color: #374151; font-weight: 600; padding-bottom: 6px; }
.panel :deep(.el-input__wrapper) { border-radius: 10px; padding: 4px 12px; }
.submit-btn { width: 100%; height: 46px; font-size: 16px; font-weight: 600; border-radius: 10px; margin-top: 8px; background: linear-gradient(90deg, #1677ff, #0e8ee8); border: none; letter-spacing: 2px; }
.demo-tip { margin-top: 22px; padding: 12px 14px; background: #f4f8fd; border: 1px dashed #cfdff3; border-radius: 10px; display: flex; flex-direction: column; gap: 5px; font-size: 12.5px; color: #4b5f79; }
.demo-tip strong { color: #1f4f8a; }
.foot-note { margin-top: auto; padding-top: 24px; text-align: center; color: #9ca3af; font-size: 12px; }
@media (max-width: 860px) {
  .login-shell { grid-template-columns: 1fr; }
  .intro { display: none; }
  .panel { padding: 36px 26px 26px; min-height: 520px; }
}
</style>