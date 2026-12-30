<template>
  <div class="page edu-detail-page">
    <div class="top-nav">
      <button class="back-btn" aria-label="返回" @click="$router.replace('/edu')"><van-icon name="arrow-left" /></button>
      <span class="nav-title">宣教文章</span>
      <button class="nav-action" @click="auth.toggleFontLarge()">{{ auth.fontLarge ? '标准字' : '大字版' }}</button>
    </div>

    <div v-if="loading" class="loading-box">正在加载文章…</div>
    <div v-else-if="errorMsg" class="card empty-box">
      <span class="emoji">📖</span><p>{{ errorMsg }}</p>
      <button class="btn-outline" style="margin-top:.8rem" @click="$router.replace('/edu')">返回宣教列表</button>
    </div>
    <template v-else>
      <div class="card article-head">
        <span class="tag green">{{ categoryLabel(article.categoryCode) }}</span>
        <h1>{{ article.title }}</h1>
        <p class="article-meta">{{ article.authorName ? `作者：${article.authorName} · ` : '' }}发布于 {{ fmtDate(article.publishedAt) }}</p>
        <p v-if="article.summary" class="article-summary">{{ article.summary }}</p>
      </div>
      <div class="card article-body">
        <div v-if="article.contentHtml" class="rich-content" v-html="article.contentHtml"></div>
        <p v-else class="pre-line">{{ article.content || '暂无正文内容' }}</p>
      </div>
      <div class="warm-note">
        <span>ⓘ</span>
        <p>本文仅用于健康宣教，不能替代医生面诊。如症状持续或加重，请及时联系主管医护或就医。</p>
      </div>
      <button class="btn-outline full-btn" @click="$router.replace('/edu')">返回健康宣教</button>
    </template>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import request from '../../utils/request'
import { usePatientAuthStore } from '../../stores/patientAuth'
import { fmtDate } from '../../utils/format'

const route = useRoute()
const auth = usePatientAuthStore()
const loading = ref(true)
const errorMsg = ref('')
const article = ref({})
const catMap = {
  STOMA_CARE: '造口护理', DIET: '饮食指导', EXERCISE: '运动康复', PSYCHOLOGY: '心理支持',
  MEDICATION: '用药指导', FOLLOWUP: '随访复查'
}
function categoryLabel(code) { return catMap[code] || code || '健康宣教' }

onMounted(async () => {
  loading.value = true
  try {
    article.value = await request.get(`/patient/edu/articles/${route.params.id}`, { silent: true })
  } catch (e) {
    errorMsg.value = e?.message || '文章不存在或已下线'
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.article-head { padding: 1.05rem 1rem; }
.article-head h1 { margin: .55rem 0 .35rem; font-size: 1.3rem; line-height: 1.5; }
.article-meta { margin: 0 0 .4rem; font-size: .78rem; color: #8a989d; }
.article-summary { margin: .4rem 0 0; padding: .55rem .7rem; background: #f4f9f7; border-left: .2rem solid var(--primary); border-radius: .35rem; font-size: .88rem; color: #40565c; line-height: 1.65; }
.article-body { padding: 1.05rem 1rem; }
.rich-content { font-size: 1rem; line-height: 1.85; color: #26373d; word-break: break-word; }
.rich-content :deep(p) { margin: 0 0 .75rem; }
.rich-content :deep(h1), .rich-content :deep(h2), .rich-content :deep(h3) { margin: 1rem 0 .5rem; line-height: 1.45; color: #133d36; }
.rich-content :deep(h1) { font-size: 1.25rem; }
.rich-content :deep(h2) { font-size: 1.12rem; }
.rich-content :deep(h3) { font-size: 1.02rem; }
.rich-content :deep(ul), .rich-content :deep(ol) { padding-left: 1.3rem; margin: 0 0 .75rem; }
.rich-content :deep(li) { margin-bottom: .35rem; }
.rich-content :deep(img), .rich-content :deep(video) { max-width: 100%; height: auto; border-radius: .6rem; margin: .4rem 0; }
.rich-content :deep(table) { width: 100%; border-collapse: collapse; font-size: .88rem; }
.rich-content :deep(td), .rich-content :deep(th) { border: 1px solid #dbe6e2; padding: .4rem; }
.rich-content :deep(a) { color: var(--primary-dark); text-decoration: underline; }
.full-btn { width: 100%; min-height: 2.8rem; border-radius: 999px; }
</style>