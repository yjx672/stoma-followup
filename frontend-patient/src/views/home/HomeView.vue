<template>
  <div class="page home-page">
    <div class="hero">
      <div class="hero-top">
        <div>
          <p class="hello">您好，{{ profile.patientName || '患者朋友' }}</p>
          <p class="hero-sub">{{ profile.deptName || '胃肠外科/造口门诊' }} · {{ profile.hospitalName || '重医附一院' }}</p>
        </div>
        <button class="font-toggle" @click="auth.toggleFontLarge()">{{ auth.fontLarge ? '标准字' : '大字版' }}</button>
      </div>
      <div class="hero-tags">
        <span v-if="postOpDay !== null && postOpDay >= 0" class="hero-tag">术后第 {{ postOpDay }} 天</span>
        <span v-else-if="profile.dischargeDate" class="hero-tag">出院日期 {{ fmtDate(profile.dischargeDate) }}</span>
        <span v-if="profile.ownerStaffName" class="hero-tag">主管医护：{{ profile.ownerStaffName }}</span>
      </div>
    </div>

    <div v-if="loading" class="loading-box">正在加载您的随访信息…</div>

    <template v-else>
      <div v-if="errorMsg" class="card flat err-card">
        <p>{{ errorMsg }}</p>
        <button class="link-btn" @click="loadAll">点击重试</button>
      </div>

      <!-- 最近待随访 -->
      <div v-if="nextPlan" class="card next-card" :class="{ overdue: nextPlan.isOverdue }">
        <div class="next-head">
          <span class="next-label">{{ nextPlan.isOverdue ? '已逾期，请尽快联系医护' : '最近一次随访' }}</span>
          <span class="tag" :class="nextPlan.isOverdue ? 'danger' : ''">{{ nextPlan.isOverdue ? '已逾期' : '待填写' }}</span>
        </div>
        <h2>{{ nextPlan.timepointName }}</h2>
        <p class="next-meta">计划日期：{{ fmtDate(nextPlan.planDate) }}<template v-if="nextPlan.scaleName"> · {{ nextPlan.scaleName }}</template></p>
        <p v-if="nextPlan.isOverdue" class="overdue-tip">已超过计划日期，如有不适请及时联系主管医护；逾期后可能需要医护协助补录。</p>
        <button v-if="nextPlan.canSubmit" class="btn-primary" @click="goFollow(nextPlan)">开始填写随访</button>
        <button v-else class="btn-outline" @click="$router.push('/plan')">查看随访计划</button>
      </div>
      <div v-else class="card all-done">
        <div class="done-icon">✓</div>
        <h2>当前没有待填写的随访</h2>
        <p class="muted small">请按计划日期留意首页提醒，保持电话畅通。</p>
        <button class="btn-outline" @click="$router.push('/plan')">查看全部随访计划</button>
      </div>

      <div class="stat-row">
        <div class="stat-card">
          <strong>{{ pendingCount }}</strong><span>待随访</span>
        </div>
        <div class="stat-card">
          <strong>{{ completedCount }}</strong><span>已完成</span>
        </div>
        <div class="stat-card">
          <strong>{{ surveyCount }}</strong><span>待填问卷</span>
        </div>
      </div>

      <div class="section-title">常用服务</div>
      <div class="grid">
        <button v-for="item in entries" :key="item.path" class="grid-item" @click="$router.push(item.path)">
          <span class="grid-icon" :style="{ background: item.bg }">{{ item.icon }}</span>
          <span class="grid-label">{{ item.label }}</span>
          <span v-if="item.badge" class="grid-badge">{{ item.badge }}</span>
        </button>
      </div>

      <div class="section-title">
        <span>站内消息</span>
        <router-link to="/messages" class="more">查看全部</router-link>
      </div>
      <div class="card flat msg-card">
        <template v-if="messages.length">
          <div v-for="m in messages" :key="m.id" class="msg-item" @click="openMessage(m)">
            <div class="msg-top">
              <span class="msg-title">
                <i v-if="!m.isRead" class="unread-dot"></i>{{ m.title }}
              </span>
              <span class="msg-time">{{ fmtDateTime(m.createTime) }}</span>
            </div>
            <p class="msg-content" :class="{ expanded: expandedId === m.id }">{{ m.content }}</p>
          </div>
        </template>
        <div v-else class="empty-box small">暂无消息，随访提醒和通知会显示在这里</div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import request from '../../utils/request'
import { usePatientAuthStore } from '../../stores/patientAuth'
import { daysSince, fmtDate, fmtDateTime } from '../../utils/format'

const router = useRouter()
const auth = usePatientAuthStore()
const loading = ref(true)
const errorMsg = ref('')
const profile = ref(auth.profile || {})
const plans = ref([])
const surveyCount = ref(0)
const messageData = ref({ records: [], unreadCount: 0 })
const expandedId = ref(null)

const postOpDay = computed(() => daysSince(profile.value.dischargeDate))
const pendingPlans = computed(() => plans.value.filter((p) => p.planStatus === 'PENDING' || p.planStatus === 'OVERDUE_UNVISITED'))
const pendingCount = computed(() => pendingPlans.value.length)
const completedCount = computed(() => plans.value.filter((p) => p.planStatus === 'COMPLETED').length)
const nextPlan = computed(() => {
  const list = pendingPlans.value
  if (!list.length) return null
  const submittable = list.find((p) => p.canSubmit)
  if (submittable) return submittable
  return list.find((p) => p.planStatus === 'PENDING') || list[0]
})
const messages = computed(() => (messageData.value.records || []).slice(0, 3))
const entries = computed(() => [
  { label: '健康宣教', icon: '📖', path: '/edu', bg: '#e6f4ef' },
  { label: '公益活动', icon: '🎈', path: '/activity', bg: '#fff1e2' },
  { label: '满意度调查', icon: '📝', path: '/survey', bg: '#eef0ff', badge: surveyCount.value > 0 ? surveyCount.value : '' },
  { label: '康复报告', icon: '📋', path: '/report', bg: '#e8f1ff' },
  { label: '站内消息', icon: '🔔', path: '/messages', bg: '#fff5e0', badge: messageData.value.unreadCount > 0 ? messageData.value.unreadCount : '' },
  { label: '我的档案', icon: '👤', path: '/mine', bg: '#eaf5f6' }
])

function goFollow(plan) { router.push(`/follow/${plan.id}`) }

async function openMessage(m) {
  expandedId.value = expandedId.value === m.id ? null : m.id
  if (!m.isRead) {
    try {
      await request.put(`/messages/${m.id}/read`, null, { silent: true })
      m.isRead = 1
      if (messageData.value.unreadCount > 0) messageData.value.unreadCount -= 1
    } catch { /* ignore */ }
  }
}

async function loadAll() {
  loading.value = true
  errorMsg.value = ''
  const results = await Promise.allSettled([
    request.get('/patient/me/profile', { silent: true }),
    request.get('/patient/plans', { silent: true }),
    request.get('/patient/survey/pending', { silent: true }),
    request.get('/messages', { params: { pageNum: 1, pageSize: 3 }, silent: true })
  ])
  const [pRet, planRet, surveyRet, msgRet] = results
  if (pRet.status === 'fulfilled') {
    profile.value = pRet.value || {}
    auth.setProfile({ ...(auth.profile || {}), ...profile.value })
  }
  if (planRet.status === 'fulfilled') plans.value = Array.isArray(planRet.value) ? planRet.value : []
  if (surveyRet.status === 'fulfilled') surveyCount.value = Array.isArray(surveyRet.value) ? surveyRet.value.length : 0
  if (msgRet.status === 'fulfilled') messageData.value = { records: msgRet.value?.records || [], unreadCount: Number(msgRet.value?.unreadCount || 0) }
  if (pRet.status === 'rejected' && planRet.status === 'rejected') {
    errorMsg.value = '加载失败，请检查网络后重试'
  }
  loading.value = false
}

onMounted(loadAll)
</script>

<style scoped>
.hero {
  margin: 0 0 1rem;
  padding: 1.15rem 1rem 1.05rem;
  border-radius: 1.2rem;
  background: linear-gradient(135deg, #108c7a 0%, #0c6f62 62%, #0a5c55 100%);
  color: #fff;
  box-shadow: 0 .4rem 1rem rgba(12, 111, 98, .25);
}
.hero-top { display: flex; align-items: flex-start; justify-content: space-between; gap: .6rem; }
.hello { margin: 0; font-size: 1.32rem; font-weight: 800; letter-spacing: .01em; }
.hero-sub { margin: .3rem 0 0; font-size: .8rem; opacity: .88; line-height: 1.5; }
.font-toggle {
  flex: none; border: 1px solid rgba(255,255,255,.55); background: rgba(255,255,255,.14);
  color: #fff; border-radius: 999px; padding: .3rem .68rem; font-size: .78rem; font-weight: 600; cursor: pointer;
}
.hero-tags { display: flex; flex-wrap: wrap; gap: .4rem; margin-top: .75rem; }
.hero-tag { background: rgba(255,255,255,.18); border-radius: 999px; padding: .18rem .62rem; font-size: .78rem; font-weight: 600; }

.next-card { border: 1.5px solid #bfe3d9; padding: 1.05rem 1rem 1rem; }
.next-card.overdue { border-color: #f0b8b8; background: #fffafa; }
.next-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: .35rem; }
.next-label { font-size: .8rem; font-weight: 700; color: var(--primary-dark); }
.next-card.overdue .next-label { color: #b32323; }
.next-card h2 { margin: .15rem 0 .25rem; font-size: 1.25rem; }
.next-meta { margin: 0 0 .8rem; font-size: .88rem; color: var(--muted); }
.overdue-tip { margin: 0 0 .75rem; font-size: .82rem; line-height: 1.6; color: #a43131; background: var(--danger-soft); border-radius: .6rem; padding: .5rem .65rem; }

.all-done { text-align: center; padding: 1.3rem 1rem 1.1rem; }
.done-icon {
  width: 2.8rem; height: 2.8rem; line-height: 2.8rem; margin: 0 auto .5rem;
  border-radius: 50%; background: var(--primary-soft); color: var(--primary-dark); font-size: 1.5rem; font-weight: 800;
}
.all-done h2 { margin: 0 0 .3rem; font-size: 1.08rem; }
.all-done .btn-outline { margin-top: .75rem; }

.stat-row { display: grid; grid-template-columns: repeat(3, 1fr); gap: .6rem; margin-bottom: 1rem; }
.stat-card {
  background: #fff; border-radius: .9rem; padding: .75rem .4rem; text-align: center;
  box-shadow: 0 .1rem .5rem rgba(24,70,58,.05);
}
.stat-card strong { display: block; font-size: 1.45rem; line-height: 1.2; color: var(--primary-dark); }
.stat-card span { font-size: .78rem; color: var(--muted); }

.grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: .65rem; margin-bottom: 1rem; }
.grid-item {
  position: relative; display: flex; flex-direction: column; align-items: center; gap: .4rem;
  padding: .85rem .3rem .75rem; background: #fff; border: none; border-radius: .95rem;
  box-shadow: 0 .1rem .5rem rgba(24,70,58,.05); cursor: pointer; min-height: 6rem;
}
.grid-icon { width: 2.5rem; height: 2.5rem; border-radius: .8rem; display: inline-flex; align-items: center; justify-content: center; font-size: 1.25rem; }
.grid-label { font-size: .85rem; font-weight: 600; color: #2f3e44; }
.grid-badge {
  position: absolute; top: .4rem; right: .45rem; min-width: 1.15rem; height: 1.15rem; padding: 0 .25rem;
  border-radius: 999px; background: #e04a3a; color: #fff; font-size: .68rem; font-weight: 700;
  display: inline-flex; align-items: center; justify-content: center;
}

.msg-card { padding: .3rem 1rem; }
.msg-item { padding: .7rem 0; border-bottom: 1px solid #eef3f1; cursor: pointer; }
.msg-item:last-child { border-bottom: none; }
.msg-top { display: flex; justify-content: space-between; align-items: center; gap: .5rem; }
.msg-title { display: inline-flex; align-items: center; gap: .35rem; font-size: .92rem; font-weight: 700; min-width: 0; }
.unread-dot { width: .45rem; height: .45rem; border-radius: 50%; background: #e04a3a; flex: none; }
.msg-time { flex: none; font-size: .72rem; color: #8d9ba0; }
.msg-content { margin: .3rem 0 0; font-size: .84rem; color: var(--muted); line-height: 1.6; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.msg-content.expanded { display: block; -webkit-line-clamp: unset; }
.err-card { color: #b32323; font-size: .9rem; text-align: center; }
.empty-box.small { padding: 1.1rem 0; font-size: .84rem; }
</style>