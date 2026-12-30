<template>
  <div class="page consult-page">
    <div class="page-head">
      <div>
        <h1>在线咨询</h1>
        <p>智能问答 24 小时在线，也可提交问题由医护人员人工回复</p>
      </div>
      <button class="nav-action" @click="auth.toggleFontLarge()">{{ auth.fontLarge ? '标准字' : '大字版' }}</button>
    </div>

    <div class="seg-tabs" role="tablist">
      <button class="seg-tab" :class="{ active: activeTab === 'ai' }" @click="activeTab = 'ai'">
        <van-icon name="chat-o" /> 智能问答
      </button>
      <button class="seg-tab" :class="{ active: activeTab === 'human' }" @click="openHumanTab">
        <van-icon name="service-o" /> 人工咨询<span v-if="openTicketCount" class="seg-badge">{{ openTicketCount }}</span>
      </button>
    </div>

    <!-- AI 问答 -->
    <template v-if="activeTab === 'ai'">
      <div v-if="chatLoading" class="loading-box">正在加载历史对话…</div>
      <div v-else class="chat-list" ref="chatListRef">
        <div v-if="!messages.length" class="card welcome-card">
          <div class="welcome-icon">🩺</div>
          <h2>您好，我是造口健康助手</h2>
          <p>可以咨询造口护理、饮食、运动、复诊等常见问题；回答仅作健康管理参考，不能替代医生诊断。</p>
          <div class="quick-title">您可以这样问：</div>
          <div class="quick-list">
            <button v-for="q in quickQuestions" :key="q" class="quick-chip" @click="ask(q)">{{ q }}</button>
          </div>
        </div>

        <div v-for="(m, i) in messages" :key="m.localId || i" class="msg-row" :class="m.role">
          <div v-if="m.role === 'ai'" class="ai-avatar">助</div>
          <div class="bubble" :class="{ emergency: m.hitEmergency, failed: m.failed }">
            <template v-if="m.role === 'user'">
              <p class="pre-line">{{ m.text }}</p>
              <span v-if="m.fileName" class="file-chip">📎 {{ m.fileName }}</span>
            </template>
            <template v-else>
              <div v-if="m.hitEmergency" class="emg-head"><span>⚠</span> 紧急情况提示</div>
              <p class="pre-line">{{ m.text }}</p>
              <div v-if="m.role === 'ai' && !m.hitEmergency" class="bubble-foot">
                <span class="source-tag">{{ sourceLabel(m.sourceType, m.degraded) }}</span>
              </div>
              <div v-if="m.ticketId || m.ticketNo" class="ticket-link">
                <span>已转人工工单{{ m.ticketNo ? '：' + m.ticketNo : '' }}</span>
                <button @click="openHumanTab">查看工单</button>
              </div>
              <a v-if="m.hitEmergency" href="tel:120" class="call-120">📞 立即拨打 120</a>
            </template>
          </div>
        </div>

        <div v-if="sending" class="msg-row ai">
          <div class="ai-avatar">助</div>
          <div class="bubble typing"><span></span><span></span><span></span> 正在思考…</div>
        </div>
      </div>

      <div class="chat-composer">
        <div v-if="attachment" class="attach-chip">
          <span>📎 {{ attachment.name }}</span>
          <button @click="attachment = null">移除</button>
        </div>
        <div class="composer-row">
          <button class="icon-btn" title="上传图片" :disabled="uploading" @click="fileInput?.click()">
            {{ uploading ? '…' : '📷' }}
          </button>
          <input ref="fileInput" type="file" accept="image/*" hidden @change="onFilePicked" />
          <textarea v-model="inputText" class="composer-input" rows="1" maxlength="500"
                    placeholder="请输入您的问题（最多 500 字）" @keydown.enter.exact.prevent="send"></textarea>
          <button class="send-btn" :disabled="sending || uploading || !inputText.trim()" @click="send">发送</button>
        </div>
        <p class="composer-tip">急症（大出血、剧烈腹痛、晕厥、造口颜色异常）请立即拨打 120 或前往急诊，不要等待线上回复。</p>
      </div>
    </template>

    <!-- 人工咨询 -->
    <template v-else>
      <div class="card ask-card">
        <div class="section-title" style="margin-top:0">向医护提问</div>
        <textarea v-model="ticketText" class="ticket-textarea" rows="3" maxlength="500"
                  placeholder="请描述您的疑问或不适（最多 500 字），医护人员会尽快回复"></textarea>
        <div class="ask-foot">
          <span class="muted tiny">{{ ticketText.length }} / 500</span>
          <button class="btn-primary ask-btn" :disabled="ticketSubmitting || !ticketText.trim()" @click="submitTicket">
            {{ ticketSubmitting ? '提交中…' : '提交人工咨询' }}
          </button>
        </div>
        <p class="ask-note">提交后将按科室工作时段计算响应时限；急症请直接就医或拨打 120。</p>
      </div>

      <div class="section-title">
        <span>我的咨询记录</span>
        <button class="link-btn" @click="loadTickets">刷新</button>
      </div>
      <div v-if="ticketsLoading" class="loading-box">正在加载咨询记录…</div>
      <template v-else>
        <div v-if="!tickets.length" class="card empty-box"><span class="emoji">💬</span>暂无人工咨询记录</div>
        <div v-for="t in tickets" :key="t.id" class="card ticket-card">
          <div class="ticket-top">
            <span class="ticket-no">{{ t.ticketNo }}</span>
            <span class="tag" :class="ticketTagClass(t.status)">{{ ticketStatusLabel(t.status) }}</span>
          </div>
          <div class="ticket-meta">
            <span>{{ ticketSourceLabel(t.sourceType) }}</span>
            <span>{{ fmtDateTime(t.createTime) }}</span>
          </div>
          <div class="ticket-q"><span class="q-mark">问</span><p class="pre-line">{{ t.questionText }}</p></div>
          <div v-if="t.replyText" class="ticket-reply">
            <div class="reply-head">
              <span class="a-mark">答</span>
              <span class="reply-name">{{ t.assigneeName || '医护人员' }} 回复于 {{ fmtDateTime(t.repliedAt) }}</span>
            </div>
            <p class="pre-line">{{ t.replyText }}</p>
          </div>
          <div v-else class="waiting-reply">
            {{ t.status === 'CLOSED' ? '该咨询已关闭' : '医护暂未回复，请耐心等待；如情况紧急请立即就医。' }}
          </div>
        </div>
      </template>
    </template>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref } from 'vue'
import { showSuccessToast, showToast } from 'vant'
import request, { KEYS } from '../../utils/request'
import { usePatientAuthStore } from '../../stores/patientAuth'
import { fmtDateTime, ticketSourceLabel, ticketStatusLabel } from '../../utils/format'

const auth = usePatientAuthStore()
const activeTab = ref('ai')
const chatLoading = ref(true)
const messages = ref([])
const inputText = ref('')
const sending = ref(false)
const chatListRef = ref(null)
const fileInput = ref(null)
const uploading = ref(false)
const attachment = ref(null)

const tickets = ref([])
const ticketsLoading = ref(false)
const ticketText = ref('')
const ticketSubmitting = ref(false)

const quickQuestions = ['造口周围皮肤发红怎么办？', '多久更换一次造口袋？', '术后可以洗澡吗？', '饮食上需要注意什么？']
const openTicketCount = computed(() => tickets.value.filter((t) => ['PENDING', 'CLAIMED'].includes(t.status)).length)

function sourceLabel(type, degraded) {
  if (degraded) return '智能回复（服务降级）'
  return { EMERGENCY: '急症拦截', KB: '院内知识库', LLM: '大模型回答', MOCK: '智能回复' }[type] || '智能回复'
}
function ticketTagClass(status) {
  return { PENDING: 'warn', CLAIMED: 'blue', REPLIED: 'green', CLOSED: 'gray' }[status] || 'gray'
}
function sessionKey() {
  let key = localStorage.getItem(KEYS.sessionKey)
  if (!key) {
    key = 's' + Date.now().toString(36) + Math.random().toString(36).slice(2, 10)
    localStorage.setItem(KEYS.sessionKey, key)
  }
  return key
}
function localId() { return `m${Date.now()}${Math.random().toString(36).slice(2, 6)}` }

async function scrollBottom() {
  await nextTick()
  window.scrollTo({ top: document.body.scrollHeight, behavior: 'smooth' })
}

async function loadHistory() {
  chatLoading.value = true
  try {
    const rows = await request.get('/patient/ai/history', { params: { limit: 50 }, silent: true })
    const list = Array.isArray(rows) ? [...rows].reverse() : []
    const out = []
    for (const r of list) {
      out.push({ localId: localId() + 'q', role: 'user', text: r.questionText, createTime: r.createTime })
      out.push({
        localId: localId() + 'a', role: 'ai', text: r.answerText, hitEmergency: r.hitEmergency === 1 || r.hitEmergency === true,
        sourceType: r.sourceType, degraded: r.degraded === 1 || r.degraded === true, ticketId: r.ticketId, ticketNo: r.ticketNo, createTime: r.createTime
      })
    }
    messages.value = out
    await scrollBottom()
  } catch { /* 忽略历史加载失败 */ } finally { chatLoading.value = false }
}

async function ask(question) {
  const q = (question || '').trim()
  if (!q || sending.value) return
  const attached = attachment.value
  messages.value.push({ localId: localId(), role: 'user', text: q, fileName: attached?.name, createTime: new Date().toISOString() })
  inputText.value = ''
  attachment.value = null
  sending.value = true
  await scrollBottom()
  try {
    const data = await request.post('/patient/ai/ask', {
      questionText: q,
      sessionKey: sessionKey(),
      attachmentFileIds: attached ? [attached.id] : []
    }, { silent: false })
    messages.value.push({
      localId: localId(), role: 'ai', text: data.answerText, hitEmergency: Boolean(data.hitEmergency),
      sourceType: data.sourceType, degraded: Boolean(data.degraded), ticketId: data.ticketId, ticketNo: data.ticketNo, createTime: new Date().toISOString()
    })
  } catch (e) {
    messages.value.push({ localId: localId(), role: 'ai', text: e.message || '发送失败，请稍后重试', failed: true, sourceType: 'MOCK' })
  } finally {
    sending.value = false
    await scrollBottom()
  }
}
function send() { ask(inputText.value) }

async function onFilePicked(e) {
  const file = e.target.files?.[0]
  e.target.value = ''
  if (!file) return
  if (file.size > 10 * 1024 * 1024) { showToast('图片大小不能超过 10MB'); return }
  uploading.value = true
  try {
    const fd = new FormData()
    fd.append('file', file)
    fd.append('bizType', 'CONSULT')
    const data = await request.post('/files/upload', fd)
    attachment.value = { id: data.id, name: data.origName || file.name }
    showSuccessToast('图片已添加')
  } catch { /* 拦截器已提示 */ } finally { uploading.value = false }
}

async function loadTickets() {
  ticketsLoading.value = true
  try {
    const data = await request.get('/patient/tickets', { silent: true })
    tickets.value = Array.isArray(data) ? data : []
  } catch { tickets.value = [] } finally { ticketsLoading.value = false }
}
function openHumanTab() {
  activeTab.value = 'human'
  loadTickets()
}
async function submitTicket() {
  const q = ticketText.value.trim()
  if (!q) { showToast('请输入您要咨询的问题'); return }
  ticketSubmitting.value = true
  try {
    await request.post('/patient/tickets', { questionText: q, sourceType: 'PATIENT_ACTIVE' })
    showSuccessToast('已提交，医护会尽快回复')
    ticketText.value = ''
    await loadTickets()
  } catch { /* 拦截器已提示 */ } finally { ticketSubmitting.value = false }
}

onMounted(() => {
  loadHistory()
  loadTickets()
})
</script>

<style scoped>
.page-head { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: .8rem; }
.page-head h1 { margin: 0; font-size: 1.3rem; }
.page-head p { margin: .25rem 0 0; font-size: .82rem; color: var(--muted); line-height: 1.5; }
.nav-action { flex: none; border: 1px solid var(--line); background: #fff; color: var(--primary-dark); border-radius: 999px; padding: .32rem .8rem; font-size: .82rem; font-weight: 600; }

.seg-tabs { display: flex; background: #e3eeea; border-radius: 999px; padding: .22rem; margin-bottom: .9rem; }
.seg-tab {
  flex: 1; display: inline-flex; align-items: center; justify-content: center; gap: .3rem; position: relative;
  min-height: 2.6rem; border: none; border-radius: 999px; background: transparent;
  color: #48605f; font-size: .95rem; font-weight: 700;
}
.seg-tab.active { background: #fff; color: var(--primary-dark); box-shadow: 0 .1rem .4rem rgba(15,123,108,.15); }
.seg-badge {
  min-width: 1.1rem; height: 1.1rem; padding: 0 .25rem; border-radius: 999px; background: #e04a3a; color: #fff;
  font-size: .68rem; display: inline-flex; align-items: center; justify-content: center;
}

.welcome-card { text-align: center; padding: 1.3rem 1rem 1.1rem; }
.welcome-icon { font-size: 2.4rem; margin-bottom: .35rem; }
.welcome-card h2 { margin: 0 0 .4rem; font-size: 1.15rem; }
.welcome-card p { margin: 0 auto; max-width: 24rem; font-size: .88rem; color: var(--muted); line-height: 1.65; }
.quick-title { margin: 1rem 0 .45rem; font-size: .84rem; font-weight: 700; color: #3e5258; text-align: left; }
.quick-list { display: flex; flex-direction: column; gap: .45rem; }
.quick-chip {
  width: 100%; text-align: left; min-height: 2.75rem; padding: .5rem .8rem; border-radius: .75rem;
  border: 1px solid #d6e6e0; background: #f7fbf9; color: #1c5f54; font-size: .9rem; font-weight: 600;
}

.chat-list { display: flex; flex-direction: column; gap: .8rem; padding-bottom: .3rem; }
.msg-row { display: flex; align-items: flex-start; gap: .45rem; }
.msg-row.user { justify-content: flex-end; }
.ai-avatar {
  flex: none; width: 2.1rem; height: 2.1rem; border-radius: 50%; background: linear-gradient(135deg, #149581, #0b6659);
  color: #fff; font-size: .85rem; font-weight: 700; display: inline-flex; align-items: center; justify-content: center;
}
.bubble {
  max-width: 82%; padding: .7rem .85rem; border-radius: 1rem; font-size: .98rem; line-height: 1.65;
  background: #fff; color: #22343a; box-shadow: 0 .1rem .45rem rgba(24,70,58,.06); word-break: break-word;
}
.msg-row.ai .bubble { border-top-left-radius: .3rem; }
.msg-row.user .bubble {
  background: linear-gradient(135deg, #12907e, #0c6b5e); color: #fff; border-top-right-radius: .3rem; box-shadow: none;
}
.bubble.emergency { max-width: 88%; background: #fff3f2; border: 1.5px solid #e88f8f; color: #7d2020; }
.emg-head { display: flex; align-items: center; gap: .3rem; font-weight: 800; color: #b32323; margin-bottom: .35rem; font-size: .98rem; }
.bubble-foot { margin-top: .45rem; }
.source-tag { font-size: .72rem; color: #7d8f95; background: #f1f6f4; border-radius: 999px; padding: .1rem .5rem; }
.ticket-link { display: flex; justify-content: space-between; align-items: center; gap: .5rem; margin-top: .6rem; padding: .45rem .6rem; background: #fff; border-radius: .6rem; font-size: .82rem; color: #8b2c2c; }
.ticket-link button { border: none; background: var(--primary-soft); color: var(--primary-dark); border-radius: 999px; padding: .25rem .65rem; font-size: .8rem; font-weight: 700; }
.call-120 {
  display: flex; align-items: center; justify-content: center; margin-top: .55rem; min-height: 2.7rem;
  border-radius: 999px; background: #cf3535; color: #fff; font-weight: 800; font-size: .98rem;
}
.bubble.failed { background: #fff6f6; border: 1px solid #f0c4c4; color: #a13a3a; }
.bubble.typing { color: #6f8288; font-size: .88rem; display: flex; align-items: center; gap: .25rem; }
.bubble.typing span { width: .32rem; height: .32rem; border-radius: 50%; background: #8fb0a9; display: inline-block; animation: blink 1s infinite alternate; }
.bubble.typing span:nth-child(2) { animation-delay: .2s; }
.bubble.typing span:nth-child(3) { animation-delay: .4s; margin-right: .25rem; }
@keyframes blink { from { opacity: .3; } to { opacity: 1; } }
.file-chip { display: inline-block; margin-top: .35rem; font-size: .76rem; background: rgba(255,255,255,.22); border-radius: 999px; padding: .1rem .5rem; }

.chat-composer {
  position: sticky; bottom: 7.8rem; z-index: 40; margin-top: .75rem; padding: .55rem .6rem .5rem;
  background: #fff; border: 1.5px solid #cfe2dc; border-radius: 1rem; box-shadow: 0 .2rem .8rem rgba(15,70,60,.12);
}
.attach-chip { display: flex; justify-content: space-between; align-items: center; margin-bottom: .4rem; padding: .25rem .55rem; background: #eef7f4; border-radius: .5rem; font-size: .8rem; color: #2a5d54; }
.attach-chip button { border: none; background: transparent; color: #b32323; font-size: .78rem; font-weight: 600; }
.composer-row { display: flex; align-items: flex-end; gap: .4rem; }
.icon-btn { flex: none; width: 2.75rem; height: 2.75rem; border: 1px solid var(--line); border-radius: .75rem; background: #f8fbfa; font-size: 1.25rem; }
.composer-input {
  flex: 1; min-width: 0; min-height: 2.75rem; max-height: 6.5rem; padding: .55rem .65rem;
  border: 1px solid var(--line); border-radius: .75rem; font-size: .95rem; line-height: 1.5; resize: none;
  font-family: inherit; color: var(--text); outline: none; background: #fbfdfc;
}
.composer-input:focus { border-color: var(--primary); background: #fff; }
.send-btn {
  flex: none; min-height: 2.75rem; padding: 0 1rem; border: none; border-radius: .75rem;
  background: linear-gradient(135deg, #12907e, #0c6b5e); color: #fff; font-size: .95rem; font-weight: 700;
}
.send-btn:disabled { opacity: .45; }
.composer-tip { margin: .4rem .15rem 0; font-size: .68rem; line-height: 1.5; color: #8a6a26; }

.ask-card { padding: 1rem; }
.ticket-textarea {
  width: 100%; padding: .7rem .8rem; border: 1.5px solid #d6e3df; border-radius: .8rem; background: #fbfdfc;
  font-size: .98rem; line-height: 1.6; resize: vertical; font-family: inherit; color: var(--text); outline: none; min-height: 5.5rem;
}
.ticket-textarea:focus { border-color: var(--primary); background: #fff; }
.ask-foot { display: flex; align-items: center; justify-content: space-between; gap: .7rem; margin-top: .6rem; }
.ask-btn { width: auto; min-width: 9rem; flex: none; min-height: 2.65rem; padding: .35rem 1rem; font-size: .95rem; }
.ask-note { margin: .55rem 0 0; font-size: .74rem; color: #8b9a9f; line-height: 1.55; }

.ticket-card { padding: .9rem 1rem; }
.ticket-top { display: flex; justify-content: space-between; align-items: center; gap: .5rem; }
.ticket-no { font-size: .82rem; font-weight: 700; color: #455a60; word-break: break-all; }
.ticket-meta { display: flex; gap: .8rem; margin: .3rem 0 .55rem; font-size: .75rem; color: #8a999e; }
.ticket-q, .ticket-reply { display: flex; gap: .45rem; align-items: flex-start; }
.q-mark, .a-mark {
  flex: none; width: 1.35rem; height: 1.35rem; border-radius: .4rem; font-size: .72rem; font-weight: 800;
  display: inline-flex; align-items: center; justify-content: center;
}
.q-mark { background: #fff0d9; color: #925d00; }
.a-mark { background: var(--primary-soft); color: var(--primary-dark); }
.ticket-q p { font-size: .94rem; line-height: 1.6; color: #2a3c42; }
.ticket-reply { margin-top: .65rem; padding: .65rem .7rem; background: #f2faf6; border-radius: .75rem; display: block; }
.reply-head { display: flex; align-items: center; gap: .4rem; margin-bottom: .35rem; }
.reply-name { font-size: .78rem; font-weight: 700; color: #23624f; }
.ticket-reply p { font-size: .94rem; line-height: 1.65; color: #224239; }
.waiting-reply { margin-top: .6rem; padding: .45rem .6rem; background: #fff8ec; border-radius: .6rem; font-size: .8rem; color: #8a6421; line-height: 1.55; }
</style>