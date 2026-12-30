<template>
  <div class="page mine-page">
    <div class="profile-banner">
      <div class="avatar">{{ (profile.patientName || '患').slice(0, 1) }}</div>
      <div class="profile-main">
        <h1>{{ profile.patientName || '患者朋友' }}</h1>
        <p>{{ genderLabel(profile.gender) }}<template v-if="profile.birthYm"> · {{ profile.birthYm }}</template></p>
        <p class="phone">{{ profile.phoneMasked || '手机号已加密' }}</p>
      </div>
    </div>

    <div class="card info-card">
      <div class="kv-grid">
        <div class="kv-item"><span class="k">就诊医院</span><span class="v">{{ profile.hospitalName || '重医附一院' }}</span></div>
        <div class="kv-item"><span class="k">科室</span><span class="v">{{ profile.deptName || '胃肠外科' }}</span></div>
        <div class="kv-item"><span class="k">主管医护</span><span class="v">{{ profile.ownerStaffName || '—' }}<template v-if="profile.ownerStaffTitle">（{{ profile.ownerStaffTitle }}）</template></span></div>
        <div class="kv-item"><span class="k">出院日期</span><span class="v">{{ fmtDate(profile.dischargeDate) }}</span></div>
        <div class="kv-item"><span class="k">住院号</span><span class="v">{{ profile.admissionNo || '—' }}</span></div>
        <div class="kv-item"><span class="k">病种</span><span class="v">{{ diseaseLabel(profile.diseaseCode) }}</span></div>
      </div>
    </div>

    <div class="card menu-card">
      <button class="menu-row" @click="auth.toggleFontLarge()">
        <span class="menu-icon">🔠</span>
        <span class="menu-label">大字版（1.3 倍字号）</span>
        <van-switch :model-value="auth.fontLarge" size="22" active-color="#0f7b6c" @click.stop="auth.toggleFontLarge()" />
      </button>
      <button class="menu-row" @click="$router.push('/messages')">
        <span class="menu-icon">🔔</span><span class="menu-label">站内消息</span>
        <span v-if="unreadCount" class="menu-badge">{{ unreadCount }}</span>
        <van-icon name="arrow" color="#a6b4b8" />
      </button>
      <button class="menu-row" @click="$router.push('/report')">
        <span class="menu-icon">📋</span><span class="menu-label">我的康复报告</span><van-icon name="arrow" color="#a6b4b8" />
      </button>
      <button class="menu-row" @click="$router.push('/edu')">
        <span class="menu-icon">📖</span><span class="menu-label">健康宣教</span><van-icon name="arrow" color="#a6b4b8" />
      </button>
      <button class="menu-row" @click="$router.push('/activity')">
        <span class="menu-icon">🎈</span><span class="menu-label">公益活动</span><van-icon name="arrow" color="#a6b4b8" />
      </button>
      <button class="menu-row" @click="$router.push('/survey')">
        <span class="menu-icon">📝</span><span class="menu-label">满意度调查</span><van-icon name="arrow" color="#a6b4b8" />
      </button>
    </div>

    <div class="card danger-zone">
      <div class="section-title" style="margin-top:0"><span>账号与数据</span></div>
      <p class="zone-desc">注销账号需经科室负责人审批；审批通过并执行匿名化后，您的姓名、手机号等身份信息将被清除且不可恢复。</p>
      <div v-if="activeRequest" class="request-status">
        <span>当前注销申请：</span>
        <span class="tag" :class="activeRequest.status === 'APPROVED' ? 'blue' : 'warn'">{{ cancelStatusLabel(activeRequest.status) }}</span>
        <span class="muted tiny">提交于 {{ fmtDateTime(activeRequest.createTime) }}</span>
      </div>
      <button v-else class="btn-danger-outline full-btn" :disabled="profile.accountStatus === 'ANONYMIZED'" @click="openCancel">
        {{ profile.accountStatus === 'ANONYMIZED' ? '账号已注销' : '申请注销账号' }}
      </button>

      <template v-if="requests.length">
        <div class="history-title">申请记录</div>
        <div v-for="r in requests" :key="r.id" class="req-item">
          <div class="req-head">
            <span class="tag" :class="{ PENDING: 'warn', APPROVED: 'blue', REJECTED: 'danger', ANONYMIZED: 'gray' }[r.status] || 'gray'">{{ cancelStatusLabel(r.status) }}</span>
            <span class="muted tiny">{{ fmtDateTime(r.createTime) }}</span>
          </div>
          <p class="req-reason">原因：{{ r.reason }}</p>
        </div>
      </template>
    </div>

    <button class="btn-ghost logout-btn" @click="logout">退出登录</button>
    <p class="logout-tip">退出后本机仍保留绑定凭证，下次打开可自动登录；如需完全解除绑定请联系主管医护重置。</p>

    <van-popup v-model:show="cancelVisible" position="bottom" round :style="{ maxWidth: '480px', left: '50%', transform: 'translateX(-50%)', width: '100%' }">
      <div class="cancel-sheet">
        <h3>申请注销账号</h3>
        <div class="cancel-warn">
          提交后需经科室负责人审批；审批通过并完成匿名化后，姓名、手机号等身份信息将被清除，账号立即失效，<b>该操作不可恢复</b>。随访相关的医疗记录将按法规要求以匿名方式留存。
        </div>
        <label class="field-label">注销原因 <span class="req">*</span></label>
        <textarea v-model="cancelReason" class="sheet-textarea" rows="3" maxlength="200" placeholder="请填写注销原因（最多 200 字）"></textarea>
        <label class="check-row">
          <van-checkbox v-model="cancelAgree" checked-color="#0f7b6c" icon-size="20px" />
          <span>我已阅读并理解上述注销后果，确认申请注销</span>
        </label>
        <div class="sheet-actions">
          <button class="btn-outline" @click="cancelVisible = false">取消</button>
          <button class="btn-primary danger-btn" :disabled="cancelSubmitting || !cancelAgree || !cancelReason.trim()" @click="submitCancel">
            {{ cancelSubmitting ? '提交中…' : '提交注销申请' }}
          </button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast } from 'vant'
import request from '../../utils/request'
import { usePatientAuthStore } from '../../stores/patientAuth'
import { cancelStatusLabel, fmtDate, fmtDateTime } from '../../utils/format'

const router = useRouter()
const auth = usePatientAuthStore()
const profile = ref(auth.profile || {})
const requests = ref([])
const unreadCount = ref(0)
const cancelVisible = ref(false)
const cancelReason = ref('')
const cancelAgree = ref(false)
const cancelSubmitting = ref(false)

const activeRequest = computed(() => requests.value.find((r) => ['PENDING', 'APPROVED'].includes(r.status)))
function genderLabel(g) { return { M: '男', F: '女' }[g] || '性别未登记' }
function diseaseLabel(code) {
  const key = String(code || '').toUpperCase()
  return { COLORECTAL: '结直肠疾病', COLORECTAL_CANCER: '结直肠癌', STOMACH: '胃部疾病', GASTRIC_CANCER: '胃癌', UROLOGY: '泌尿系统疾病', BLADDER_CANCER: '膀胱癌', OTHER: '其他' }[key] || code || '未登记'
}

async function load() {
  try {
    const p = await request.get('/patient/me/profile', { silent: true })
    profile.value = p || {}
    auth.setProfile({ ...(auth.profile || {}), ...profile.value })
  } catch { /* ignore */ }
  try {
    const list = await request.get('/patient/cancellation-requests/me', { silent: true })
    requests.value = Array.isArray(list) ? list : []
  } catch { requests.value = [] }
  try {
    const msg = await request.get('/messages', { params: { pageNum: 1, pageSize: 1 }, silent: true })
    unreadCount.value = Number(msg?.unreadCount || 0)
  } catch { unreadCount.value = 0 }
}

function openCancel() {
  cancelReason.value = ''
  cancelAgree.value = false
  cancelVisible.value = true
}
async function submitCancel() {
  if (!cancelReason.value.trim()) return
  if (!cancelAgree.value) return
  cancelSubmitting.value = true
  try {
    await request.post('/patient/cancellation-requests', { reason: cancelReason.value.trim() })
    cancelVisible.value = false
    showSuccessToast('注销申请已提交，等待科室审批')
    await load()
  } catch { /* 拦截器已提示 */ } finally { cancelSubmitting.value = false }
}

async function logout() {
  try {
    await showConfirmDialog({ title: '退出登录', message: '确认退出当前登录吗？本机绑定凭证将保留以便下次自动登录。', confirmButtonText: '确认退出', cancelButtonText: '取消' })
  } catch { return }
  auth.clearSession()
  router.replace('/bind')
}

onMounted(load)
</script>

<style scoped>
.profile-banner {
  display: flex; align-items: center; gap: .85rem; padding: 1.15rem 1rem; margin-bottom: .85rem;
  border-radius: 1.15rem; background: linear-gradient(135deg, #108c7a, #0a5c55); color: #fff;
  box-shadow: 0 .35rem .9rem rgba(12,111,98,.24);
}
.avatar {
  flex: none; width: 3.5rem; height: 3.5rem; border-radius: 50%; background: rgba(255,255,255,.22);
  border: 2px solid rgba(255,255,255,.5); font-size: 1.45rem; font-weight: 800;
  display: inline-flex; align-items: center; justify-content: center;
}
.profile-main { min-width: 0; }
.profile-main h1 { margin: 0; font-size: 1.26rem; }
.profile-main p { margin: .22rem 0 0; font-size: .82rem; opacity: .92; }
.phone { letter-spacing: .03em; }
.info-card { padding: 1rem; }
.menu-card { padding: .25rem .9rem; }
.menu-row {
  display: flex; align-items: center; gap: .65rem; width: 100%; min-height: 3.25rem; padding: .5rem 0;
  border: none; border-bottom: 1px solid #eef3f1; background: transparent; text-align: left;
  font-size: .98rem; color: #273a40;
}
.menu-row:last-child { border-bottom: none; }
.menu-icon { flex: none; font-size: 1.1rem; width: 1.6rem; text-align: center; }
.menu-label { flex: 1; }
.menu-badge {
  min-width: 1.25rem; height: 1.25rem; padding: 0 .3rem; border-radius: 999px; background: #e04a3a; color: #fff;
  font-size: .7rem; font-weight: 700; display: inline-flex; align-items: center; justify-content: center;
}
.danger-zone { padding: 1rem; }
.zone-desc { margin: 0 0 .7rem; font-size: .84rem; line-height: 1.65; color: #6d7f85; }
.full-btn { width: 100%; }
.request-status { display: flex; flex-wrap: wrap; align-items: center; gap: .45rem; padding: .6rem .7rem; background: #fff8ec; border-radius: .7rem; font-size: .86rem; color: #6f521d; }
.history-title { margin: .9rem 0 .4rem; font-size: .84rem; font-weight: 700; color: #3d5157; }
.req-item { padding: .55rem .65rem; margin-bottom: .45rem; background: #f7faf9; border-radius: .65rem; }
.req-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: .25rem; }
.req-reason { margin: 0; font-size: .84rem; color: #44585e; line-height: 1.55; word-break: break-word; }
.logout-btn { width: 100%; min-height: 2.85rem; border-radius: 999px; font-size: .98rem; font-weight: 600; }
.logout-tip { margin: .55rem .5rem 0; font-size: .74rem; color: #84959a; text-align: center; line-height: 1.55; }

.cancel-sheet { padding: 1.1rem 1rem calc(1.1rem + env(safe-area-inset-bottom, 0px)); }
.cancel-sheet h3 { margin: 0 0 .55rem; font-size: 1.15rem; }
.cancel-warn { padding: .65rem .75rem; background: #fff3f2; border: 1px solid #f0c0c0; border-radius: .7rem; color: #8d2a2a; font-size: .84rem; line-height: 1.65; }
.cancel-warn b { color: #b32323; }
.field-label { display: block; margin: .75rem 0 .35rem; font-size: .9rem; font-weight: 700; color: #36464c; }
.req { color: #c0392b; }
.sheet-textarea {
  width: 100%; padding: .7rem .8rem; border: 1.5px solid #cfdcd7; border-radius: .8rem; background: #fbfdfc;
  font-size: 1rem; line-height: 1.6; resize: vertical; font-family: inherit; color: var(--text); outline: none;
}
.sheet-textarea:focus { border-color: var(--primary); background: #fff; }
.check-row { display: flex; align-items: flex-start; gap: .5rem; margin: .75rem 0 .2rem; font-size: .84rem; color: #465a60; line-height: 1.5; }
.sheet-actions { display: grid; grid-template-columns: 1fr 1.5fr; gap: .7rem; margin-top: .85rem; }
.danger-btn { background: linear-gradient(135deg, #d65858, #b93a3a); box-shadow: 0 .25rem .7rem rgba(185,58,58,.2); }
.danger-btn:disabled { opacity: .45; box-shadow: none; }
</style>