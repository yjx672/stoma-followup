<template>
  <div class="page survey-page">
    <div class="top-nav">
      <button class="back-btn" aria-label="返回" @click="$router.back()"><van-icon name="arrow-left" /></button>
      <span class="nav-title">满意度调查</span>
      <button class="nav-action" @click="auth.toggleFontLarge()">{{ auth.fontLarge ? '标准字' : '大字版' }}</button>
    </div>

    <div v-if="loading" class="loading-box">正在加载问卷…</div>

    <template v-else>
      <div v-if="!current" class="card empty-box thanks-box">
        <div class="thanks-icon">✓</div>
        <h2>{{ justSubmitted ? '感谢您的宝贵反馈！' : '暂无待填写的满意度问卷' }}</h2>
        <p class="muted">您的意见将帮助我们持续改进医疗护理服务。</p>
        <button class="btn-outline" style="margin-top:.9rem" @click="$router.replace('/home')">返回首页</button>
      </div>

      <template v-else>
        <div class="intro-card">
          <h2>住院/就诊满意度调查</h2>
          <p>本次问卷共 5 题，采用<b>匿名方式</b>收集，不会记录您的姓名和身份信息，请根据真实感受放心填写。</p>
          <span v-if="pendingList.length > 1" class="pending-tip">您还有 {{ pendingList.length }} 份待填问卷，本次提交后继续下一份</span>
        </div>

        <div v-for="(q, idx) in questions" :key="q.key" class="card q-card" :class="{ missing: showMissing && !form[q.key] }" :id="`q-${idx}`">
          <div class="q-head"><span class="q-num">{{ idx + 1 }}</span><h3>{{ q.title }}</h3></div>
          <div class="opt-list" role="radiogroup">
            <button v-for="opt in options" :key="opt.value" class="opt-item" :class="{ selected: form[q.key] === opt.value }"
                    role="radio" :aria-checked="form[q.key] === opt.value" @click="select(q.key, opt.value)">
              <span class="radio-dot" :class="{ on: form[q.key] === opt.value }"></span>
              <span>{{ opt.label }}</span>
            </button>
          </div>
        </div>

        <div class="card q-card">
          <div class="q-head"><span class="q-num">💬</span><h3>您对科室工作的意见或建议（选填）</h3></div>
          <textarea v-model="form.suggestion" class="sug-textarea" rows="4" maxlength="512"
                    placeholder="欢迎写下您的建议，我们会认真听取（最多 512 字）"></textarea>
          <div class="sug-count">{{ form.suggestion.length }} / 512</div>
        </div>

        <p v-if="showMissing" class="missing-tip" role="alert">请先完成所有必答题（已标红的题目尚未选择）</p>
        <button class="btn-primary submit-btn" :disabled="submitting" @click="submit">
          {{ submitting ? '提交中…' : '匿名提交问卷' }}
        </button>
        <p class="anon-note">🔒 本问卷为匿名提交，无法追溯或修改，请确认后提交。</p>
      </template>
    </template>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { showConfirmDialog, showSuccessToast } from 'vant'
import request from '../../utils/request'
import { usePatientAuthStore } from '../../stores/patientAuth'

const auth = usePatientAuthStore()
const loading = ref(true)
const submitting = ref(false)
const pendingList = ref([])
const current = ref(null)
const justSubmitted = ref(false)
const showMissing = ref(false)

const questions = [
  { key: 'q1Option', title: '您对本次住院/就诊的整体满意度如何？' },
  { key: 'q2Option', title: '您对医护人员服务态度的满意度如何？' },
  { key: 'q3Option', title: '您对健康宣教与康复指导的满意度如何？' },
  { key: 'q4Option', title: '您对随访提醒及时性的满意度如何？' },
  { key: 'q5Option', title: '您对科室工作的总体认可度如何？' }
]
const options = [
  { value: 'A', label: '非常满意' },
  { value: 'B', label: '满意' },
  { value: 'C', label: '一般' },
  { value: 'D', label: '不满意' }
]
const form = reactive({ q1Option: '', q2Option: '', q3Option: '', q4Option: '', q5Option: '', suggestion: '' })

function resetForm() {
  Object.assign(form, { q1Option: '', q2Option: '', q3Option: '', q4Option: '', q5Option: '', suggestion: '' })
  showMissing.value = false
}
function select(key, value) { form[key] = value }

async function load() {
  loading.value = true
  try {
    const data = await request.get('/patient/survey/pending', { silent: true })
    pendingList.value = Array.isArray(data) ? data : []
    current.value = pendingList.value[0] || null
    resetForm()
  } catch { pendingList.value = []; current.value = null } finally { loading.value = false }
}

async function submit() {
  const missing = questions.filter((q) => !form[q.key])
  if (missing.length) {
    showMissing.value = true
    const idx = questions.findIndex((q) => q.key === missing[0].key)
    document.getElementById(`q-${idx}`)?.scrollIntoView({ behavior: 'smooth', block: 'center' })
    return
  }
  try {
    await showConfirmDialog({ title: '提交满意度问卷', message: '本问卷为匿名提交，提交后不可修改，确认提交吗？', confirmButtonText: '确认提交', cancelButtonText: '再检查一下' })
  } catch { return }
  submitting.value = true
  try {
    await request.post('/patient/survey/submit', {
      taskId: current.value.id,
      q1Option: form.q1Option, q2Option: form.q2Option, q3Option: form.q3Option, q4Option: form.q4Option, q5Option: form.q5Option,
      suggestion: form.suggestion.trim() || null
    })
    justSubmitted.value = true
    showSuccessToast('提交成功，感谢您的反馈')
    await load()
  } catch { /* 拦截器已提示 */ } finally { submitting.value = false }
}

onMounted(load)
</script>

<style scoped>
.intro-card {
  padding: 1rem; margin-bottom: .85rem; border-radius: 1rem;
  background: linear-gradient(150deg, #eaf7f2, #f8fcfa); border: 1px solid #cfe8df;
}
.intro-card h2 { margin: 0 0 .3rem; font-size: 1.12rem; color: #0d4b41; }
.intro-card p { margin: 0; font-size: .87rem; line-height: 1.65; color: #3b5c55; }
.intro-card b { color: var(--primary-dark); }
.pending-tip { display: inline-block; margin-top: .5rem; font-size: .78rem; font-weight: 600; color: #8a5900; background: #fff1d6; border-radius: 999px; padding: .15rem .6rem; }
.q-card { padding: 1rem; }
.q-card.missing { border: 1.5px solid #e99b9b; background: #fffafa; }
.q-head { display: flex; align-items: flex-start; gap: .5rem; margin-bottom: .7rem; }
.q-num {
  flex: none; width: 1.55rem; height: 1.55rem; border-radius: .5rem; background: var(--primary-soft); color: var(--primary-dark);
  font-size: .82rem; font-weight: 800; display: inline-flex; align-items: center; justify-content: center;
}
.q-head h3 { margin: .1rem 0 0; font-size: 1.02rem; line-height: 1.5; }
.opt-list { display: grid; grid-template-columns: 1fr 1fr; gap: .55rem; }
.opt-item {
  display: flex; align-items: center; gap: .45rem; min-height: 3rem; padding: .55rem .65rem;
  border: 1.5px solid #d6e3df; border-radius: .8rem; background: #fbfdfc; font-size: .95rem; font-weight: 600;
  color: #2e4147; text-align: left;
}
.opt-item.selected { border-color: var(--primary); background: var(--primary-soft); color: #0b4d43; }
.radio-dot { flex: none; width: 1.2rem; height: 1.2rem; border-radius: 50%; border: 2px solid #b5c7c1; background: #fff; position: relative; }
.radio-dot.on { border-color: var(--primary); background: var(--primary); }
.radio-dot.on::after { content: ''; position: absolute; left: 50%; top: 50%; width: .38rem; height: .38rem; border-radius: 50%; background: #fff; transform: translate(-50%, -50%); }
.sug-textarea {
  width: 100%; padding: .7rem .8rem 1.4rem; border: 1.5px solid #d6e3df; border-radius: .8rem; background: #fbfdfc;
  font-size: .98rem; line-height: 1.6; resize: vertical; font-family: inherit; color: var(--text); outline: none;
}
.sug-textarea:focus { border-color: var(--primary); background: #fff; }
.sug-count { text-align: right; margin-top: -.95rem; padding-right: .3rem; font-size: .72rem; color: #93a3a8; }
.missing-tip { margin: 0 0 .6rem; padding: .55rem .75rem; background: var(--danger-soft); color: #b32323; border-radius: .6rem; font-size: .88rem; text-align: center; }
.submit-btn { margin-top: .35rem; }
.anon-note { margin: .65rem 0 0; text-align: center; font-size: .78rem; color: #7c8d93; line-height: 1.55; }
.thanks-box { padding: 1.8rem 1rem; text-align: center; }
.thanks-icon { width: 3.2rem; height: 3.2rem; line-height: 3.2rem; margin: 0 auto .6rem; border-radius: 50%; background: var(--primary-soft); color: var(--primary-dark); font-size: 1.7rem; font-weight: 800; }
.thanks-box h2 { margin: 0 0 .35rem; font-size: 1.15rem; }
</style>