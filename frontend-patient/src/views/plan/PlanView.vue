<template>
  <div class="page plan-page">
    <div class="page-head">
      <div>
        <h1>我的随访计划</h1>
        <p>按计划日期完成随访问卷，帮助医护了解您的恢复情况</p>
      </div>
      <button class="nav-action" @click="load">刷新</button>
    </div>

    <div class="filter-tabs" role="tablist">
      <button v-for="t in tabs" :key="t.key" class="filter-tab" :class="{ active: activeTab === t.key }" @click="activeTab = t.key">
        {{ t.label }}<span class="count">{{ countOf(t.key) }}</span>
      </button>
    </div>

    <div v-if="loading" class="loading-box">正在加载随访计划…</div>
    <template v-else>
      <div v-if="!filtered.length" class="card empty-box">
        <span class="emoji">📅</span>
        {{ activeTab === 'all' ? '暂无随访计划，医护生成后会在这里显示' : '该分类下暂无随访计划' }}
      </div>
      <div v-for="p in filtered" :key="p.id" class="card plan-card" :class="{ overdue: p.isOverdue, done: p.planStatus === 'COMPLETED' }">
        <div class="plan-top">
          <div class="plan-title-wrap">
            <span class="plan-dot" :class="dotClass(p)"></span>
            <h2>{{ p.timepointName }}</h2>
          </div>
          <span class="tag" :class="statusClass(p)">{{ planStatusLabel(p.planStatus) }}</span>
        </div>
        <div class="plan-meta">
          <span>计划日期：<b>{{ fmtDate(p.planDate) }}</b></span>
          <span v-if="p.scaleName">量表：{{ p.scaleName }}</span>
          <span v-if="p.adjustCount > 0">已调整 {{ p.adjustCount }} 次</span>
        </div>

        <div v-if="p.planStatus === 'COMPLETED'" class="plan-foot">
          <span class="muted small">{{ timelinessLabel(p.timelinessStatus) || '已完成填写' }} · {{ fmtDate(p.completedAt) }}</span>
          <button v-if="p.recordId" class="btn-outline" @click="$router.push(`/result/${p.recordId}`)">查看结果</button>
        </div>
        <div v-else-if="p.planStatus === 'ADJUST_PENDING_APPROVAL'" class="plan-foot">
          <span class="muted small">医护已提交计划日期调整申请，等待科室负责人审批，请耐心等待。</span>
        </div>
        <div v-else-if="p.planStatus === 'OVERDUE_UNVISITED'" class="plan-foot">
          <span class="danger-text small">该随访已逾期，请联系主管医护进行补录。</span>
          <button class="btn-outline" @click="$router.push('/consult')">联系医护</button>
        </div>
        <div v-else-if="p.canSubmit" class="plan-foot">
          <span class="muted small">{{ p.isOverdue ? '已超过计划日期，请尽快填写' : '问卷大约需要 2–3 分钟' }}</span>
          <button class="btn-primary small-btn" @click="$router.push(`/follow/${p.id}`)">{{ p.isOverdue ? '立即填写' : '开始填写' }}</button>
        </div>
        <div v-else class="plan-foot">
          <span class="muted small">当前暂不可填写，请联系主管医护确认量表配置。</span>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import request from '../../utils/request'
import { fmtDate, planStatusLabel, timelinessLabel } from '../../utils/format'

const loading = ref(true)
const plans = ref([])
const activeTab = ref('all')
const tabs = [
  { key: 'pending', label: '待随访' },
  { key: 'done', label: '已完成' },
  { key: 'all', label: '全部' }
]

const filtered = computed(() => {
  const list = [...plans.value]
  if (activeTab.value === 'pending') return list.filter((p) => ['PENDING', 'OVERDUE_UNVISITED', 'ADJUST_PENDING_APPROVAL'].includes(p.planStatus))
  if (activeTab.value === 'done') return list.filter((p) => p.planStatus === 'COMPLETED')
  return list
})
function countOf(key) {
  if (key === 'pending') return plans.value.filter((p) => ['PENDING', 'OVERDUE_UNVISITED', 'ADJUST_PENDING_APPROVAL'].includes(p.planStatus)).length
  if (key === 'done') return plans.value.filter((p) => p.planStatus === 'COMPLETED').length
  return plans.value.length
}
function statusClass(p) {
  if (p.planStatus === 'COMPLETED') return 'green'
  if (p.isOverdue || p.planStatus === 'OVERDUE_UNVISITED') return 'danger'
  if (p.planStatus === 'PENDING') return 'warn'
  return 'gray'
}
function dotClass(p) {
  if (p.planStatus === 'COMPLETED') return 'dot-done'
  if (p.isOverdue || p.planStatus === 'OVERDUE_UNVISITED') return 'dot-overdue'
  return 'dot-pending'
}

async function load() {
  loading.value = true
  try {
    const data = await request.get('/patient/plans')
    plans.value = Array.isArray(data) ? data : []
  } catch { plans.value = [] } finally { loading.value = false }
}
onMounted(load)
</script>

<style scoped>
.page-head { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: .85rem; }
.page-head h1 { margin: 0; font-size: 1.3rem; }
.page-head p { margin: .25rem 0 0; font-size: .82rem; color: var(--muted); line-height: 1.5; }
.nav-action { border: 1px solid var(--line); background: #fff; color: var(--primary-dark); border-radius: 999px; padding: .32rem .8rem; font-size: .82rem; font-weight: 600; }
.filter-tabs { display: flex; gap: .5rem; margin-bottom: .9rem; }
.filter-tab {
  flex: 1; display: inline-flex; align-items: center; justify-content: center; gap: .3rem;
  min-height: 2.55rem; border: 1.5px solid var(--line); border-radius: 999px; background: #fff;
  color: #4c5c62; font-size: .9rem; font-weight: 600;
}
.filter-tab.active { background: var(--primary); border-color: var(--primary); color: #fff; }
.filter-tab .count { font-size: .78rem; opacity: .9; }
.plan-card { padding: .95rem 1rem; }
.plan-card.overdue { border: 1.5px solid #f0b8b8; }
.plan-top { display: flex; justify-content: space-between; align-items: center; gap: .5rem; margin-bottom: .45rem; }
.plan-title-wrap { display: flex; align-items: center; gap: .5rem; min-width: 0; }
.plan-title-wrap h2 { margin: 0; font-size: 1.08rem; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.plan-dot { width: .55rem; height: .55rem; border-radius: 50%; flex: none; }
.dot-pending { background: #e9a123; }
.dot-done { background: #2e9e5b; }
.dot-overdue { background: #d43c3c; }
.plan-meta { display: flex; flex-wrap: wrap; gap: .3rem .9rem; font-size: .84rem; color: var(--muted); margin-bottom: .65rem; }
.plan-meta b { color: var(--text); }
.plan-foot { display: flex; align-items: center; justify-content: space-between; gap: .6rem; padding-top: .65rem; border-top: 1px dashed #e4ece9; }
.small-btn { width: auto; min-width: 6.5rem; min-height: 2.45rem; padding: .3rem 1rem; font-size: .92rem; }
.danger-text { color: #b32323; }
</style>