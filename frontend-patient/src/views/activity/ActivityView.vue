<template>
  <div class="page activity-page">
    <div class="top-nav">
      <button class="back-btn" aria-label="返回" @click="$router.back()"><van-icon name="arrow-left" /></button>
      <span class="nav-title">公益活动</span>
      <button class="nav-action" @click="auth.toggleFontLarge()">{{ auth.fontLarge ? '标准字' : '大字版' }}</button>
    </div>

    <div class="warm-note">
      <span>🎈</span>
      <p>科室定期举办造口护理讲座与病友交流活动，报名成功后请按时参加；如不能参加请提前取消报名，把名额留给其他病友。</p>
    </div>

    <div v-if="loading" class="loading-box">正在加载活动…</div>
    <template v-else>
      <div v-if="!activities.length" class="card empty-box">
        <span class="emoji">🎈</span>暂无公益活动，敬请关注科室通知
      </div>
      <div v-for="a in activities" :key="a.id" class="card act-card" :class="{ cancelled: a.status === 'CANCELLED' }">
        <div class="act-top">
          <span class="tag" :class="a.status === 'PUBLISHED' ? 'green' : 'gray'">{{ a.status === 'PUBLISHED' ? '报名中' : '已取消' }}</span>
          <span v-if="a.myRegistrationStatus === 'REGISTERED' && a.status === 'PUBLISHED'" class="tag blue">已报名</span>
          <span v-if="a.status === 'PUBLISHED' && a.remainingQuota <= 0" class="tag danger">名额已满</span>
        </div>
        <h2>{{ a.title }}</h2>
        <div class="act-info">
          <p><span class="info-icon">🕒</span>{{ fmtDateTime(a.activityTime) }}</p>
          <p><span class="info-icon">📍</span>{{ a.location }}</p>
          <p><span class="info-icon">👥</span>名额 {{ a.quota }} 人 · 已报名 {{ a.enrolledCount }} 人 · 剩余 {{ a.remainingQuota }} 个</p>
        </div>
        <p v-if="a.intro" class="act-intro pre-line">{{ a.intro }}</p>
        <p v-if="a.status === 'CANCELLED' && a.cancelReason" class="cancel-reason">取消原因：{{ a.cancelReason }}</p>

        <div class="act-actions">
          <button v-if="a.canRegister" class="btn-primary" @click="openRegister(a)">立即报名</button>
          <button v-else-if="a.canCancel" class="btn-danger-outline" :disabled="cancellingId === a.id" @click="cancelRegistration(a)">
            {{ cancellingId === a.id ? '取消中…' : '取消报名' }}
          </button>
          <span v-else-if="a.myRegistrationStatus === 'REGISTERED' && a.status !== 'PUBLISHED'" class="muted small">活动已取消，无需操作</span>
          <span v-else-if="a.status === 'PUBLISHED' && a.remainingQuota <= 0" class="muted small">名额已满，可留意后续活动</span>
        </div>
      </div>
    </template>

    <van-popup v-model:show="registerVisible" position="bottom" round :style="{ maxWidth: '480px', left: '50%', transform: 'translateX(-50%)', width: '100%' }">
      <div class="reg-sheet">
        <h3>活动报名</h3>
        <p class="muted small reg-sub">{{ current?.title }}</p>
        <label class="field-label">报名姓名 <span class="req">*</span></label>
        <input v-model.trim="regForm.applicantName" class="sheet-input" maxlength="30" placeholder="请输入参加人姓名" />
        <label class="field-label">联系手机号 <span class="req">*</span></label>
        <input v-model.trim="regForm.phone" class="sheet-input" type="tel" inputmode="numeric" maxlength="11" placeholder="请输入 11 位手机号" />
        <p v-if="regError" class="reg-error">{{ regError }}</p>
        <div class="sheet-actions">
          <button class="btn-outline" @click="registerVisible = false">取消</button>
          <button class="btn-primary" :disabled="registering" @click="submitRegister">{{ registering ? '提交中…' : '确认报名' }}</button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { showConfirmDialog, showSuccessToast, showToast } from 'vant'
import request from '../../utils/request'
import { usePatientAuthStore } from '../../stores/patientAuth'
import { fmtDateTime } from '../../utils/format'

const auth = usePatientAuthStore()
const loading = ref(true)
const activities = ref([])
const registerVisible = ref(false)
const registering = ref(false)
const cancellingId = ref(null)
const current = ref(null)
const regError = ref('')
const regForm = reactive({ applicantName: '', phone: '' })

async function load() {
  loading.value = true
  try {
    const data = await request.get('/patient/activities', { silent: true })
    activities.value = Array.isArray(data) ? data : []
  } catch (e) {
    activities.value = []
  } finally { loading.value = false }
}

function openRegister(a) {
  current.value = a
  regError.value = ''
  regForm.applicantName = auth.profile?.patientName || ''
  regForm.phone = ''
  registerVisible.value = true
}

async function submitRegister() {
  regError.value = ''
  if (!regForm.applicantName) { regError.value = '请填写报名姓名'; return }
  if (!/^1\d{10}$/.test(regForm.phone)) { regError.value = '请输入正确的 11 位手机号'; return }
  registering.value = true
  try {
    await request.post(`/patient/activities/${current.value.id}/register`, {
      applicantName: regForm.applicantName, phone: regForm.phone
    }, { silent: true })
    registerVisible.value = false
    showSuccessToast('报名成功')
    await load()
  } catch (e) {
    regError.value = e.message || '报名失败，请稍后重试'
  } finally { registering.value = false }
}

async function cancelRegistration(a) {
  try {
    await showConfirmDialog({ title: '取消报名', message: `确认取消「${a.title}」的报名吗？`, confirmButtonText: '确认取消', cancelButtonText: '暂不取消' })
  } catch { return }
  cancellingId.value = a.id
  try {
    await request.post(`/patient/activities/${a.id}/cancel`)
    showSuccessToast('已取消报名')
    await load()
  } catch { /* 拦截器已提示 */ } finally { cancellingId.value = null }
}

onMounted(load)
</script>

<style scoped>
.act-card { padding: 1rem; }
.act-card.cancelled { opacity: .82; }
.act-top { display: flex; flex-wrap: wrap; gap: .4rem; margin-bottom: .4rem; }
.act-card h2 { margin: 0 0 .55rem; font-size: 1.12rem; line-height: 1.45; }
.act-info { display: flex; flex-direction: column; gap: .3rem; margin-bottom: .55rem; }
.act-info p { display: flex; align-items: flex-start; gap: .4rem; font-size: .9rem; color: #3e5258; line-height: 1.55; }
.info-icon { flex: none; font-size: .92rem; margin-top: .05rem; }
.act-intro { margin: 0 0 .6rem; padding: .6rem .7rem; background: #f7faf9; border-radius: .7rem; font-size: .88rem; color: #4b5f65; line-height: 1.65; }
.cancel-reason { margin: 0 0 .5rem; font-size: .84rem; color: #8c5c5c; background: #fff3f3; padding: .4rem .55rem; border-radius: .5rem; }
.act-actions { margin-top: .55rem; }
.act-actions .btn-primary, .act-actions .btn-danger-outline { width: 100%; }
.reg-sheet { padding: 1.1rem 1rem calc(1.1rem + env(safe-area-inset-bottom, 0px)); }
.reg-sheet h3 { margin: 0 0 .2rem; font-size: 1.15rem; }
.reg-sub { margin: 0 0 .6rem; line-height: 1.5; }
.field-label { display: block; margin: .7rem 0 .35rem; font-size: .9rem; font-weight: 700; color: #36464c; }
.req { color: #c0392b; }
.sheet-input {
  width: 100%; height: 3rem; padding: 0 .85rem; border: 1.5px solid #cfdcd7; border-radius: .8rem;
  background: #fbfdfc; font-size: 1.05rem; outline: none; color: var(--text);
}
.sheet-input:focus { border-color: var(--primary); background: #fff; }
.reg-error { margin: .65rem 0 0; padding: .5rem .7rem; background: var(--danger-soft); color: #b32323; border-radius: .6rem; font-size: .86rem; }
.sheet-actions { display: grid; grid-template-columns: 1fr 1.4fr; gap: .7rem; margin-top: 1rem; }
</style>