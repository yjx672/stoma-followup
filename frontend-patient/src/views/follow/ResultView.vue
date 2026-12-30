<template>
  <div class="page result-page">
    <div class="top-nav">
      <button class="back-btn" aria-label="返回" @click="$router.replace('/plan')"><van-icon name="arrow-left" /></button>
      <span class="nav-title">随访结果</span>
      <button class="nav-action" @click="auth.toggleFontLarge()">{{ auth.fontLarge ? '标准字' : '大字版' }}</button>
    </div>

    <div v-if="loading" class="loading-box">正在加载随访结果…</div>
    <div v-else-if="errorMsg" class="card empty-box">
      <span class="emoji">📋</span>
      <p>{{ errorMsg }}</p>
      <button class="btn-outline" style="margin-top:.8rem" @click="$router.replace('/plan')">返回随访计划</button>
    </div>

    <template v-else>
      <div class="score-card" :class="riskClass(record.riskLevel)">
        <p class="score-scale">{{ record.scaleName || '随访问卷' }} · {{ record.timepointName }}</p>
        <div class="score-main">
          <span class="score-num">{{ record.totalScore ?? '—' }}</span>
          <span class="score-unit">总分</span>
        </div>
        <span class="risk-badge">{{ riskLabel(record.riskLevel) }}</span>
        <p class="score-time">提交时间：{{ fmtDateTime(record.submitTime) }} · {{ timelinessLabel(record.timelinessStatus) }}</p>
      </div>

      <div v-if="record.suggestHuman === 1 || record.riskLevel === 'HIGH'" class="danger-card">
        <p class="danger-title">请关注您的随访结果</p>
        <p class="danger-text">{{ record.tipText || record.tipTextSnap || '本次结果提示需要医护人员进一步评估，建议及时联系主管医护。' }}</p>
        <button class="btn-danger-outline" @click="$router.push('/consult')">去咨询主管医护</button>
      </div>
      <div v-else class="card tip-card">
        <p class="tip-title">健康提示</p>
        <p class="tip-text">{{ record.tipText || record.tipTextSnap || '请继续按照计划做好造口护理，按时完成下一次随访。' }}</p>
      </div>

      <template v-if="dimensions.length">
        <div class="section-title">各维度得分</div>
        <div class="card dim-card">
          <div v-for="[name, score] in dimensions" :key="name" class="dim-row">
            <span>{{ name }}</span><b>{{ score }}</b>
          </div>
        </div>
      </template>

      <div class="section-title">答题明细</div>
      <div class="card answer-card">
        <div v-for="(a, i) in (record.answers || [])" :key="a.id || i" class="answer-item">
          <p class="answer-q">{{ i + 1 }}. {{ a.questionText || '题目' }}</p>
          <p class="answer-a">
            <span class="muted">您的回答：</span>{{ a.optionTextSnap || a.textAnswer || '—' }}
            <span v-if="a.score !== null && a.score !== undefined" class="score-chip">{{ a.score }} 分</span>
          </p>
        </div>
        <div v-if="!(record.answers || []).length" class="empty-box small">暂无答题明细</div>
      </div>

      <div class="warm-note">
        <span>ⓘ</span>
        <p>以上结果仅用于造口术后健康管理参考，不能替代医生诊断。如有腹痛加重、造口出血或颜色异常等情况，请立即就医或拨打 120。</p>
      </div>

      <div class="result-actions">
        <button class="btn-outline" @click="$router.replace('/plan')">返回随访计划</button>
        <button class="btn-primary" @click="$router.replace('/home')">回到首页</button>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import request from '../../utils/request'
import { usePatientAuthStore } from '../../stores/patientAuth'
import { fmtDateTime, riskClass, riskLabel, timelinessLabel } from '../../utils/format'

const route = useRoute()
const auth = usePatientAuthStore()
const loading = ref(true)
const errorMsg = ref('')
const record = ref({})

const dimensions = computed(() => {
  const raw = record.value.dimensionScores
  if (!raw) return []
  let obj = raw
  if (typeof raw === 'string') {
    try { obj = JSON.parse(raw) } catch { obj = {} }
  }
  if (!obj || typeof obj !== 'object' || Array.isArray(obj)) return []
  return Object.entries(obj).filter(([, v]) => v !== null && v !== undefined && typeof v !== 'object')
})

onMounted(async () => {
  loading.value = true
  try {
    record.value = await request.get(`/patient/follow/records/${route.params.recordId}`, { silent: true })
  } catch (e) {
    errorMsg.value = e?.message || '未找到随访记录'
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.score-card { border-radius: 1.2rem; padding: 1.2rem 1rem 1rem; text-align: center; margin-bottom: .9rem; }
.score-card.risk-good { background: linear-gradient(160deg, #e9f8ee, #f8fdf9); color: #186b3a; border: 1.5px solid #c4e9d1; }
.score-card.risk-normal { background: linear-gradient(160deg, #ebf2ff, #f9fbff); color: #2359a8; border: 1.5px solid #c8d9f6; }
.score-card.risk-attention { background: linear-gradient(160deg, #fff5e0, #fffdf8); color: #8c5900; border: 1.5px solid #f0d79d; }
.score-card.risk-high { background: linear-gradient(160deg, #fff0f0, #fffafa); color: #a92626; border: 1.5px solid #efb9b9; }
.score-scale { margin: 0; font-size: .86rem; opacity: .9; }
.score-main { display: flex; align-items: baseline; justify-content: center; gap: .35rem; margin: .35rem 0 .3rem; }
.score-num { font-size: 2.8rem; font-weight: 800; line-height: 1.1; }
.score-unit { font-size: .88rem; font-weight: 600; }
.risk-badge { display: inline-block; padding: .2rem .85rem; border-radius: 999px; background: rgba(255,255,255,.75); font-size: .9rem; font-weight: 800; }
.score-time { margin: .6rem 0 0; font-size: .76rem; opacity: .8; }
.danger-card { background: #fff5f5; border: 1.5px solid #f0b8b8; border-radius: 1rem; padding: 1rem; margin-bottom: .9rem; }
.danger-title { margin: 0 0 .35rem; font-size: 1rem; font-weight: 800; color: #a92626; }
.danger-text { margin: 0 0 .75rem; font-size: .92rem; line-height: 1.65; color: #6f2a2a; }
.danger-card .btn-danger-outline { width: 100%; }
.tip-card { padding: .95rem 1rem; }
.tip-title { margin: 0 0 .3rem; font-size: .92rem; font-weight: 700; color: var(--primary-dark); }
.tip-text { margin: 0; font-size: .96rem; line-height: 1.7; color: #2b3c42; }
.dim-card { padding: .5rem 1rem; }
.dim-row { display: flex; justify-content: space-between; align-items: center; padding: .55rem 0; border-bottom: 1px dashed #e4ece9; font-size: .92rem; }
.dim-row:last-child { border-bottom: none; }
.dim-row b { color: var(--primary-dark); font-size: 1.02rem; }
.answer-card { padding: .3rem 1rem; }
.answer-item { padding: .75rem 0; border-bottom: 1px dashed #e4ece9; }
.answer-item:last-child { border-bottom: none; }
.answer-q { margin: 0 0 .25rem; font-size: .9rem; font-weight: 600; color: #2a3a40; line-height: 1.55; }
.answer-a { margin: 0; font-size: .88rem; color: #31454c; line-height: 1.6; }
.score-chip { display: inline-block; margin-left: .45rem; padding: .05rem .45rem; border-radius: 999px; background: var(--primary-soft); color: var(--primary-dark); font-size: .74rem; font-weight: 700; }
.result-actions { display: grid; grid-template-columns: 1fr 1fr; gap: .7rem; margin-top: .2rem; }
.empty-box.small { padding: 1rem 0; font-size: .84rem; }
</style>