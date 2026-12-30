<template>
  <div class="bind-page">
    <div class="brand">
      <div class="brand-icon">＋</div>
      <h1>造口术后随访</h1>
      <p>重庆医科大学附属第一医院 · 胃肠外科/造口门诊</p>
    </div>

    <div class="card bind-card">
      <h2>绑定您的随访档案</h2>
      <p class="muted bind-tip">请输入医护人员提供的 <b>6 位绑定码</b> 和预留手机号，绑定后可在手机上查看随访计划、填写随访问卷、在线咨询。</p>

      <label class="field-label" for="bindCode">绑定码</label>
      <div class="code-input-wrap">
        <input id="bindCode" v-model.trim="form.bindCode" class="big-input code-input" inputmode="numeric" autocomplete="one-time-code"
               maxlength="6" placeholder="6 位绑定码" @input="onCodeInput" />
      </div>

      <label class="field-label" for="phone">预留手机号</label>
      <input id="phone" v-model.trim="form.phone" class="big-input" type="tel" inputmode="numeric" autocomplete="tel"
             maxlength="11" placeholder="请输入 11 位手机号" @input="onPhoneInput" />

      <label class="field-label" for="patientName">姓名 <span class="muted small">（选填，首次建档请填写）</span></label>
      <input id="patientName" v-model.trim="form.patientName" class="big-input" maxlength="30" placeholder="请输入患者姓名" />

      <p v-if="errorMsg" class="form-error" role="alert">{{ errorMsg }}</p>

      <button class="btn-primary bind-btn" :disabled="loading" @click="submit">
        {{ loading ? '绑定中，请稍候…' : '绑定并进入' }}
      </button>

      <button v-if="hasDevice" class="link-btn auto-link" :disabled="loading" @click="autoEnter">
        本机已绑定过？使用本机绑定记录自动登录
      </button>
    </div>

    <div class="privacy-note">
      <p>· 绑定码仅限本人使用，请勿转发他人。</p>
      <p>· 您的手机号仅用于身份核验与随访联系，系统全程加密存储。</p>
      <p>· 如绑定码过期或遗失，请联系主管医护人员重新生成。</p>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showSuccessToast, showToast } from 'vant'
import request, { KEYS } from '../../utils/request'
import { usePatientAuthStore } from '../../stores/patientAuth'

const router = useRouter()
const auth = usePatientAuthStore()
const form = reactive({ bindCode: '', phone: '', patientName: '' })
const loading = ref(false)
const errorMsg = ref('')
const hasDevice = ref(Boolean(localStorage.getItem(KEYS.device)))

function digitsOnly(e, max) {
  e.target.value = e.target.value.replace(/\D/g, '').slice(0, max)
  return e.target.value
}
function onCodeInput(e) { form.bindCode = digitsOnly(e, 6) }
function onPhoneInput(e) { form.phone = digitsOnly(e, 11) }

async function submit() {
  errorMsg.value = ''
  if (!/^\d{6}$/.test(form.bindCode)) { errorMsg.value = '请输入 6 位数字绑定码'; return }
  if (!/^1\d{10}$/.test(form.phone)) { errorMsg.value = '请输入正确的 11 位手机号'; return }
  loading.value = true
  try {
    const body = { bindCode: form.bindCode, phone: form.phone }
    if (form.patientName) body.patientName = form.patientName
    const data = await request.post('/public/patient/bind', body, { skipAuth: true, silent: true })
    auth.setSession(data)
    showSuccessToast('绑定成功')
    router.replace('/home')
  } catch (e) {
    errorMsg.value = e.message || '绑定失败，请核对后重试'
  } finally {
    loading.value = false
  }
}

async function autoEnter() {
  loading.value = true
  try {
    await auth.autoLogin()
    router.replace('/home')
  } catch (e) {
    showToast(e.message || '本机绑定已失效，请输入绑定码')
    auth.clearSession()
    hasDevice.value = false
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.bind-page {
  min-height: 100vh;
  padding: 2.2rem 1rem 2rem;
  background: linear-gradient(180deg, #e5f4ef 0%, #f3f7f5 42%);
}
.brand { text-align: center; margin-bottom: 1.2rem; }
.brand-icon {
  width: 3.6rem; height: 3.6rem; margin: 0 auto .6rem;
  border-radius: 1.1rem;
  background: linear-gradient(135deg, #149581, #0b6659);
  color: #fff; font-size: 2rem; font-weight: 700; line-height: 3.6rem;
  box-shadow: 0 .35rem .9rem rgba(15,123,108,.28);
}
.brand h1 { margin: 0; font-size: 1.5rem; letter-spacing: .04em; color: #0d3f37; }
.brand p { margin: .35rem 0 0; font-size: .82rem; color: var(--muted); }
.bind-card { padding: 1.2rem 1.05rem 1.1rem; }
.bind-card h2 { margin: 0 0 .35rem; font-size: 1.16rem; }
.bind-tip { font-size: .86rem; line-height: 1.65; margin-bottom: 1rem; }
.bind-tip b { color: var(--primary-dark); }
.field-label { display: block; margin: .75rem 0 .35rem; font-size: .9rem; font-weight: 700; color: #36464c; }
.big-input {
  width: 100%;
  height: 3.15rem;
  padding: 0 .9rem;
  border: 1.5px solid #cfdcd7;
  border-radius: .8rem;
  background: #fbfdfc;
  font-size: 1.16rem;
  color: var(--text);
  outline: none;
}
.big-input:focus { border-color: var(--primary); background: #fff; box-shadow: 0 0 0 .18rem rgba(15,123,108,.12); }
.code-input { text-align: center; letter-spacing: .35em; font-size: 1.5rem; font-weight: 700; padding-left: 1.2rem; }
.form-error {
  margin: .8rem 0 0; padding: .55rem .75rem;
  background: var(--danger-soft); color: #b32323;
  border-radius: .6rem; font-size: .88rem; line-height: 1.5;
}
.bind-btn { margin-top: 1.15rem; }
.auto-link { display: block; width: 100%; margin-top: .9rem; text-align: center; font-size: .88rem; }
.privacy-note { margin-top: 1.1rem; padding: 0 .35rem; color: #6c7d83; font-size: .78rem; line-height: 1.85; }
</style>