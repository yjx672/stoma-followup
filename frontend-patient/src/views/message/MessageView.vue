<template>
  <div class="page messages-page">
    <div class="top-nav">
      <button class="back-btn" aria-label="返回" @click="$router.back()"><van-icon name="arrow-left" /></button>
      <span class="nav-title">站内消息</span>
      <button class="nav-action" :disabled="!unreadCount || markingAll" @click="markAll">{{ markingAll ? '处理中…' : '全部已读' }}</button>
    </div>

    <div v-if="unreadCount" class="unread-bar">您有 <b>{{ unreadCount }}</b> 条未读消息，点击消息可展开并标记为已读</div>

    <div v-if="loading" class="loading-box">正在加载消息…</div>
    <template v-else>
      <div v-if="!records.length" class="card empty-box"><span class="emoji">🔔</span>暂无站内消息</div>
      <div v-for="m in records" :key="m.id" class="card msg-card" :class="{ unread: !m.isRead }" @click="openMsg(m)">
        <div class="msg-head">
          <span class="msg-title"><i v-if="!m.isRead" class="dot"></i>{{ m.title }}</span>
          <span class="msg-time">{{ fmtDateTime(m.createTime) }}</span>
        </div>
        <p class="msg-body" :class="{ open: expandedId === m.id }">{{ m.content }}</p>
        <div class="msg-foot">
          <span class="tag tiny-tag">{{ msgTypeLabel(m.msgType) }}</span>
          <span class="expand-tip">{{ expandedId === m.id ? '收起' : '展开查看' }} ›</span>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import request from '../../utils/request'
import { fmtDateTime } from '../../utils/format'

const loading = ref(true)
const records = ref([])
const unreadCount = ref(0)
const expandedId = ref(null)
const markingAll = ref(false)

function msgTypeLabel(t) {
  return {
    FOLLOW_REMIND: '随访提醒', FOLLOW_PUSH: '随访提醒', FOLLOWUP_REMIND: '随访提醒', SURVEY_PUSH: '满意度邀请',
    ACTIVITY: '公益活动', TICKET_REPLY: '医护回复', SYSTEM: '系统通知', REPORT: '康复报告', AI_EMERGENCY: '急症提醒'
  }[t] || '通知'
}

async function load() {
  loading.value = true
  try {
    const data = await request.get('/messages', { params: { pageNum: 1, pageSize: 100 }, silent: true })
    records.value = data?.records || []
    unreadCount.value = Number(data?.unreadCount || 0)
  } catch { records.value = []; unreadCount.value = 0 } finally { loading.value = false }
}

async function openMsg(m) {
  expandedId.value = expandedId.value === m.id ? null : m.id
  if (!m.isRead) {
    try {
      await request.put(`/messages/${m.id}/read`, null, { silent: true })
      m.isRead = 1
      if (unreadCount.value > 0) unreadCount.value -= 1
    } catch { /* ignore */ }
  }
}

async function markAll() {
  const unread = records.value.filter((m) => !m.isRead)
  if (!unread.length) return
  markingAll.value = true
  for (const m of unread) {
    try { await request.put(`/messages/${m.id}/read`, null, { silent: true }); m.isRead = 1 } catch { /* ignore */ }
  }
  unreadCount.value = records.value.filter((m) => !m.isRead).length
  markingAll.value = false
}

onMounted(load)
</script>

<style scoped>
.unread-bar { padding: .55rem .8rem; margin-bottom: .8rem; background: #fff4e0; border-radius: .7rem; color: #7f5a15; font-size: .84rem; }
.unread-bar b { color: #b47400; }
.msg-card { padding: .9rem 1rem; cursor: pointer; }
.msg-card.unread { border-left: .22rem solid var(--primary); }
.msg-head { display: flex; justify-content: space-between; align-items: center; gap: .5rem; margin-bottom: .3rem; }
.msg-title { display: inline-flex; align-items: center; gap: .4rem; font-size: .98rem; font-weight: 700; min-width: 0; }
.dot { width: .45rem; height: .45rem; border-radius: 50%; background: #e04a3a; flex: none; }
.msg-time { flex: none; font-size: .74rem; color: #8a999e; }
.msg-body { margin: 0; font-size: .9rem; color: #465a60; line-height: 1.65; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.msg-body.open { display: block; -webkit-line-clamp: unset; }
.msg-foot { display: flex; justify-content: space-between; align-items: center; margin-top: .55rem; }
.tiny-tag { font-size: .68rem; }
.expand-tip { font-size: .78rem; color: var(--primary-dark); font-weight: 600; }
</style>