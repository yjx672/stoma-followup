<template>
  <div class="page follow-page">
    <div class="top-nav">
      <button class="back-btn" aria-label="返回" @click="goBack"><van-icon name="arrow-left" /></button>
      <span class="nav-title">{{ scale.scaleName || '随访问卷' }}</span>
      <button class="nav-action" @click="auth.toggleFontLarge()">{{ auth.fontLarge ? '标准字' : '大字版' }}</button>
    </div>

    <div v-if="loading" class="loading-box">正在准备问卷…</div>

    <div v-else-if="fatalMsg" class="card empty-box">
      <span class="emoji">📋</span>
      <p>{{ fatalMsg }}</p>
      <button class="btn-outline" style="margin-top:.8rem" @click="$router.replace('/plan')">返回随访计划</button>
    </div>

    <template v-else-if="items.length">
      <div class="progress-wrap">
        <div class="progress-info">
          <span class="progress-count">第 <b>{{ currentIndex + 1 }}</b> / {{ items.length }} 题</span>
          <span class="progress-pct">{{ progressPct }}%</span>
        </div>
        <div class="progress-track"><div class="progress-fill" :style="{ width: progressPct + '%' }"></div></div>
        <div class="plan-brief">
          <span>{{ plan.timepointName }}</span>
          <span>计划日期 {{ fmtDate(plan.planDate) }}</span>
          <span v-if="draftRestored" class="draft-badge">已恢复草稿</span>
        </div>
      </div>

      <div class="q-area" :key="currentItem.id">
        <div class="q-meta">
          <span v-if="currentItem.dimensionName" class="tag">{{ currentItem.dimensionName }}</span>
          <span v-if="currentItem.requiredFlag === 1 || currentItem.requiredFlag === true" class="required">* 必答题</span>
          <span v-else class="muted tiny">选填</span>
        </div>
        <h1 class="q-title">{{ currentItem.questionText }}</h1>

        <div v-if="currentItem.options && currentItem.options.length" class="options" role="radiogroup">
          <button v-for="opt in currentItem.options" :key="opt.id" class="option-card"
                  :class="{ selected: isSelected(opt) }" role="radio" :aria-checked="isSelected(opt)"
                  @click="choose(opt)">
            <span class="radio-dot" :class="{ on: isSelected(opt) }"></span>
            <span class="option-text">{{ opt.optionText }}</span>
          </button>
        </div>
        <div v-else class="text-answer">
          <textarea v-model="textValue" class="q-textarea" maxlength="500" rows="4"
                    placeholder="请在此输入您的回答（最多 500 字）" @input="onTextInput"></textarea>
          <div class="text-count">{{ textValue.length }} / 500</div>
        </div>

        <div v-if="savedTip" class="saved-tip">{{ savedTip }}</div>
      </div>

      <div class="follow-actions">
        <button class="btn-ghost prev-btn" :disabled="currentIndex === 0" @click="prev">上一题</button>
        <button v-if="!isLast" class="btn-primary next-btn" :disabled="savingDraft" @click="next">下一题</button>
        <button v-else class="btn-primary next-btn" :disabled="submitting" @click="submit">
          {{ submitting ? '提交中…' : '提交问卷' }}
        </button>
      </div>
      <p class="draft-hint">答案会自动暂存为草稿（保留 7 天），中途退出不会丢失已填内容；提交后不可修改。</p>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { onBeforeRouteLeave, useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast, showToast } from 'vant'
import request from '../../utils/request'
import { usePatientAuthStore } from '../../stores/patientAuth'
import { fmtDate } from '../../utils/format'

const route = useRoute()
const router = useRouter()
const auth = usePatientAuthStore()
const planId = route.params.planId

const loading = ref(true)
const fatalMsg = ref('')
const savingDraft = ref(false)
const submitting = ref(false)
const draftRestored = ref(false)
const savedTip = ref('')
const plan = ref({})
const scale = ref({})
const items = ref([])
const currentIndex = ref(0)
const answers = reactive({})
const textValue = ref('')
const leavingIntentionally = ref(false)

const currentItem = computed(() => items.value[currentIndex.value] || {})
const isLast = computed(() => currentIndex.value >= items.value.length - 1)
const progressPct = computed(() => items.value.length ? Math.round(((currentIndex.value + 1) / items.value.length) * 100) : 0)

function sameId(a, b) { return a !== null && a !== undefined && b !== null && b !== undefined && String(a) === String(b) }
function ansOf(itemId) { return answers[itemId] || null }
function isSelected(opt) {
  const a = ansOf(currentItem.value.id)
  return Boolean(a && sameId(a.optionId, opt.id))
}
function isAnswered(item) {
  const a = ansOf(item.id)
  if (!a) return false
  if (item.options && item.options.length) return a.optionId !== null && a.optionId !== undefined
  return Boolean(a.textAnswer && String(a.textAnswer).trim())
}

function syncTextValue() {
  const a = ansOf(currentItem.value.id)
  textValue.value = a?.textAnswer || ''
}

function choose(opt) {
  const item = currentItem.value
  answers[item.id] = { itemId: item.id, optionId: opt.id, textAnswer: null }
  savedTip.value = ''
  scheduleDraftSave()
}

function onTextInput() {
  const item = currentItem.value
  answers[item.id] = { itemId: item.id, optionId: null, textAnswer: textValue.value }
  savedTip.value = ''
  scheduleDraftSave()
}

let draftTimer = null
function scheduleDraftSave() {
  clearTimeout(draftTimer)
  draftTimer = setTimeout(() => { saveDraft(true) }, 900)
}

function buildAnswers() {
  const out = []
  for (const item of items.value) {
    const a = ansOf(item.id)
    if (!a) continue
    if (item.options && item.options.length) {
      if (a.optionId !== null && a.optionId !== undefined) out.push({ itemId: item.id, optionId: a.optionId, textAnswer: null })
    } else if (a.textAnswer && String(a.textAnswer).trim()) {
      out.push({ itemId: item.id, optionId: null, textAnswer: String(a.textAnswer).trim() })
    }
  }
  return out
}

async function saveDraft(quiet) {
  clearTimeout(draftTimer)
  clearTimeout(savedTipTimer)
  savingDraft.value = true
  try {
    await request.put(`/patient/follow/plans/${planId}/draft`, {
      answers: buildAnswers(),
      currentItemNo: currentIndex.value + 1
    }, { silent: true })
    savedTip.value = '草稿已自动保存'
    savedTipTimer = setTimeout(() => { savedTip.value = '' }, 2000)
  } catch (e) {
    if (!quiet) showToast(e.message || '草稿保存失败')
  } finally {
    savingDraft.value = false
  }
}
let savedTipTimer = null

function prev() {
  if (currentIndex.value === 0) return
  currentIndex.value -= 1
  syncTextValue()
  saveDraft(true)
}

function next() {
  const item = currentItem.value
  const required = item.requiredFlag === 1 || item.requiredFlag === true
  if (required && !isAnswered(item)) {
    showToast(item.options && item.options.length ? '请先选择一个答案' : '请先填写您的回答')
    return
  }
  currentIndex.value += 1
  syncTextValue()
  saveDraft(true)
}

async function submit() {
  const missing = items.value.filter((it) => (it.requiredFlag === 1 || it.requiredFlag === true) && !isAnswered(it)).length
  const message = missing > 0
    ? `您还有 ${missing} 道必答题未填写，提交后不可修改，确认仍然提交吗？`
    : '请确认所有答案与您的实际情况一致，提交后不可修改。'
  try {
    await showConfirmDialog({ title: '提交问卷', message, confirmButtonText: '确认提交', cancelButtonText: '再检查一下' })
  } catch { return }
  submitting.value = true
  try {
    const data = await request.post(`/patient/follow/plans/${planId}/submit`, { answers: buildAnswers() })
    leavingIntentionally.value = true
    showSuccessToast('问卷已提交')
    router.replace(`/result/${data.recordId}`)
  } catch (e) {
    if (e.code !== 401) {
      // 常见：已逾期/已完成/需补录，给出提示并回到计划页
      showToast(e.message || '提交失败')
    }
  } finally {
    submitting.value = false
  }
}

async function goBack() {
  try {
    if (buildAnswers().length > 0) {
      await showConfirmDialog({ title: '退出答题', message: '已填内容会自动保存为草稿（保留 7 天），确定退出吗？', confirmButtonText: '退出', cancelButtonText: '继续答题' })
    }
    await saveDraft(true)
    leavingIntentionally.value = true
    router.replace('/plan')
  } catch { /* stay */ }
}

onBeforeRouteLeave(async (to) => {
  if (leavingIntentionally.value) return true
  if (buildAnswers().length > 0) {
    await saveDraft(true)
  }
  return true
})

onMounted(async () => {
  loading.value = true
  try {
    const [plans, draft] = await Promise.all([
      request.get('/patient/plans', { silent: true }),
      request.get(`/patient/follow/plans/${planId}/draft`, { silent: true })
    ])
    const list = Array.isArray(plans) ? plans : []
    plan.value = list.find((p) => String(p.id) === String(planId)) || {}
    if (!plan.value.id) { fatalMsg.value = '未找到该随访计划'; return }
    if (!plan.value.canSubmit) {
      fatalMsg.value = plan.value.planStatus === 'COMPLETED'
        ? '该随访计划已完成，无需重复填写。'
        : plan.value.planStatus === 'OVERDUE_UNVISITED'
          ? '该随访计划已逾期，请联系主管医护进行补录。'
          : plan.value.planStatus === 'ADJUST_PENDING_APPROVAL'
            ? '该随访计划正在调整审批中，请等待审批结果。'
            : '当前随访计划暂不可填写，请联系主管医护。'
      return
    }
    const scaleId = draft?.scaleId || plan.value.scaleId
    if (!scaleId) { fatalMsg.value = '该随访时点未配置随访问卷，请联系主管医护'; return }
    const detail = await request.get(`/scale/scales/${scaleId}/detail`, { silent: true })
    scale.value = detail || {}
    items.value = Array.isArray(detail?.items) ? detail.items : []
    if (!items.value.length) { fatalMsg.value = '问卷题目尚未配置，请联系主管医护'; return }

    if (draft?.hasDraft && Array.isArray(draft.answers)) {
      draft.answers.forEach((a) => {
        if (a && a.itemId !== undefined && a.itemId !== null) {
          answers[a.itemId] = { itemId: a.itemId, optionId: a.optionId ?? null, textAnswer: a.textAnswer ?? null }
        }
      })
      const savedNo = Number(draft.currentItemNo || 1)
      currentIndex.value = Math.min(Math.max(savedNo - 1, 0), items.value.length - 1)
      draftRestored.value = draft.answers.length > 0
    } else {
      currentIndex.value = 0
    }
    syncTextValue()
  } catch (e) {
    fatalMsg.value = e?.message || '加载问卷失败，请稍后重试'
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.follow-page { display: flex; flex-direction: column; }
.progress-wrap { margin-bottom: .9rem; }
.progress-info { display: flex; justify-content: space-between; align-items: baseline; margin-bottom: .35rem; }
.progress-count { font-size: .9rem; color: #3d4e54; }
.progress-count b { font-size: 1.1rem; color: var(--primary-dark); }
.progress-pct { font-size: .85rem; font-weight: 700; color: var(--primary-dark); }
.progress-track { height: .5rem; background: #dcebe6; border-radius: 999px; overflow: hidden; }
.progress-fill { height: 100%; background: linear-gradient(90deg, #149581, #56c2a9); border-radius: 999px; transition: width .25s ease; }
.plan-brief { display: flex; flex-wrap: wrap; align-items: center; gap: .3rem .8rem; margin-top: .5rem; font-size: .8rem; color: var(--muted); }
.draft-badge { background: #e8f4ff; color: #2359a8; border-radius: 999px; padding: .1rem .5rem; font-size: .72rem; font-weight: 600; }

.q-area { flex: 1; background: #fff; border-radius: 1.1rem; padding: 1.05rem 1rem 1rem; box-shadow: 0 .12rem .7rem rgba(24,70,58,.06); }
.q-meta { display: flex; align-items: center; gap: .5rem; margin-bottom: .55rem; }
.required { color: #c0392b; font-size: .78rem; font-weight: 700; }
.q-title { margin: 0 0 1rem; font-size: 1.3rem; line-height: 1.6; font-weight: 800; color: #172b31; letter-spacing: .01em; }

.options { display: flex; flex-direction: column; gap: .65rem; }
.option-card {
  display: flex; align-items: center; gap: .7rem; width: 100%;
  min-height: 3.55rem; padding: .75rem .9rem;
  border: 1.5px solid #d7e3df; border-radius: .9rem; background: #fbfdfc;
  text-align: left; font-size: 1.04rem; line-height: 1.5; color: #26363c; cursor: pointer;
  transition: border-color .15s, background .15s, box-shadow .15s;
}
.option-card.selected { border-color: var(--primary); background: var(--primary-soft); box-shadow: 0 0 0 .15rem rgba(15,123,108,.1); }
.radio-dot {
  flex: none; width: 1.35rem; height: 1.35rem; border-radius: 50%;
  border: 2px solid #b5c7c1; background: #fff; position: relative;
}
.radio-dot.on { border-color: var(--primary); background: var(--primary); }
.radio-dot.on::after {
  content: ''; position: absolute; left: 50%; top: 50%; width: .42rem; height: .42rem;
  border-radius: 50%; background: #fff; transform: translate(-50%, -50%);
}
.option-text { flex: 1; word-break: break-word; }

.text-answer { position: relative; }
.q-textarea {
  width: 100%; padding: .8rem .9rem 1.5rem; border: 1.5px solid #d7e3df; border-radius: .9rem;
  background: #fbfdfc; font-size: 1.02rem; line-height: 1.6; color: var(--text); resize: vertical; min-height: 8rem;
  font-family: inherit; outline: none;
}
.q-textarea:focus { border-color: var(--primary); background: #fff; }
.text-count { position: absolute; right: .75rem; bottom: .5rem; font-size: .72rem; color: #93a3a8; }

.saved-tip { margin-top: .75rem; font-size: .78rem; color: #2b8a62; text-align: right; }
.follow-actions { display: flex; gap: .7rem; margin-top: 1rem; }
.prev-btn { flex: 0 0 28%; min-height: 2.85rem; border-radius: 999px; font-size: .95rem; font-weight: 600; color: #4b5c62; }
.prev-btn:disabled { opacity: .4; }
.next-btn { flex: 1; }
.draft-hint { margin: .65rem .2rem 0; font-size: .75rem; color: #7e8f95; line-height: 1.55; text-align: center; }
</style>