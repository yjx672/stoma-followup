<template>
  <div class="page edu-page">
    <div class="top-nav">
      <button class="back-btn" aria-label="返回" @click="$router.back()"><van-icon name="arrow-left" /></button>
      <span class="nav-title">健康宣教</span>
      <button class="nav-action" @click="auth.toggleFontLarge()">{{ auth.fontLarge ? '标准字' : '大字版' }}</button>
    </div>

    <div class="search-box">
      <van-icon name="search" size="18" />
      <input v-model.trim="keyword" placeholder="搜索宣教文章标题" @keyup.enter="load" />
      <button v-if="keyword" class="clear-btn" @click="keyword = ''; load()">清空</button>
    </div>

    <div class="cat-row">
      <button v-for="c in categories" :key="c.code" class="cat-chip" :class="{ active: category === c.code }" @click="category = c.code; load()">
        {{ c.label }}
      </button>
    </div>

    <div v-if="loading" class="loading-box">正在加载宣教文章…</div>
    <template v-else>
      <div v-if="!articles.length" class="card empty-box">
        <span class="emoji">📖</span>暂无相关健康宣教文章
      </div>
      <div v-for="a in articles" :key="a.id" class="card article-card" @click="$router.push(`/edu/${a.id}`)">
        <div class="article-top">
          <span class="tag green">{{ categoryLabel(a.categoryCode) }}</span>
          <span v-if="!a.isRead && a.pushed" class="unread-mark">未读</span>
          <span v-else-if="a.isRead" class="read-mark">已读</span>
        </div>
        <h2>{{ a.title }}</h2>
        <p class="summary">{{ a.summary || '点击查看详细内容' }}</p>
        <div class="article-foot">
          <span>{{ fmtDate(a.publishedAt) }}</span>
          <span class="read-more">阅读全文 ›</span>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import request from '../../utils/request'
import { usePatientAuthStore } from '../../stores/patientAuth'
import { fmtDate } from '../../utils/format'

const auth = usePatientAuthStore()
const loading = ref(true)
const articles = ref([])
const keyword = ref('')
const category = ref('')
const categories = [
  { code: '', label: '全部' },
  { code: 'STOMA_CARE', label: '造口护理' },
  { code: 'DIET', label: '饮食指导' },
  { code: 'EXERCISE', label: '运动康复' },
  { code: 'PSYCHOLOGY', label: '心理支持' },
  { code: 'MEDICATION', label: '用药指导' },
  { code: 'FOLLOWUP', label: '随访复查' }
]
function categoryLabel(code) {
  return categories.find((c) => c.code === code)?.label || code || '健康宣教'
}

async function load() {
  loading.value = true
  try {
    const params = {}
    if (category.value) params.categoryCode = category.value
    if (keyword.value) params.keyword = keyword.value
    const data = await request.get('/patient/edu/articles', { params })
    articles.value = Array.isArray(data) ? data : []
  } catch { articles.value = [] } finally { loading.value = false }
}
onMounted(load)
</script>

<style scoped>
.search-box {
  display: flex; align-items: center; gap: .5rem; padding: 0 .85rem; height: 2.95rem;
  background: #fff; border: 1.5px solid var(--line); border-radius: 999px; margin-bottom: .75rem;
  color: #83949a;
}
.search-box input { flex: 1; min-width: 0; border: none; outline: none; background: transparent; font-size: .98rem; color: var(--text); }
.clear-btn { border: none; background: #eef4f1; color: #53676d; border-radius: 999px; padding: .2rem .6rem; font-size: .76rem; }
.cat-row { display: flex; gap: .45rem; overflow-x: auto; padding-bottom: .35rem; margin-bottom: .7rem; scrollbar-width: none; }
.cat-row::-webkit-scrollbar { display: none; }
.cat-chip {
  flex: none; min-height: 2.3rem; padding: .3rem .85rem; border-radius: 999px; border: 1px solid var(--line);
  background: #fff; color: #4a5d63; font-size: .86rem; font-weight: 600;
}
.cat-chip.active { background: var(--primary); border-color: var(--primary); color: #fff; }
.article-card { cursor: pointer; padding: 1rem; }
.article-top { display: flex; align-items: center; gap: .45rem; margin-bottom: .4rem; }
.unread-mark { font-size: .72rem; font-weight: 700; color: #d04a2f; }
.read-mark { font-size: .72rem; color: #8a989d; }
.article-card h2 { margin: 0 0 .35rem; font-size: 1.07rem; line-height: 1.5; }
.summary { margin: 0 0 .55rem; font-size: .88rem; color: var(--muted); line-height: 1.6; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.article-foot { display: flex; justify-content: space-between; align-items: center; font-size: .78rem; color: #8b9a9f; }
.read-more { color: var(--primary-dark); font-weight: 700; }
</style>