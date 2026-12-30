<template>
  <div class="page report-detail-page">
    <div class="top-nav">
      <button class="back-btn" aria-label="返回" @click="$router.replace('/report')"><van-icon name="arrow-left" /></button>
      <span class="nav-title">报告详情</span>
      <button class="nav-action" @click="auth.toggleFontLarge()">{{ auth.fontLarge ? '标准字' : '大字版' }}</button>
    </div>

    <div v-if="loading" class="loading-box">正在加载报告…</div>
    <div v-else-if="errorMsg" class="card empty-box">
      <span class="emoji">📋</span><p>{{ errorMsg }}</p>
      <button class="btn-outline" style="margin-top:.8rem" @click="$router.replace('/report')">返回报告列表</button>
    </div>

    <template v-else>
      <div class="card head-card">
        <div class="head-top">
          <span class="muted small">报告编号</span>
          <span class="report-no">{{ report.reportNo }}</span>
        </div>
        <div class="rate-hero">
          <strong>{{ report.ontimeRate ?? 0 }}<small>%</small></strong>
          <span>按时完成率</span>
        </div>
        <div class="kv-grid">
          <div class="kv-item"><span class="k">统计周期</span><span class="v">{{ fmtDate(report.periodStart) }} 至 {{ fmtDate(report.periodEnd) }}</span></div>
          <div class="kv-item"><span class="k">随访完成</span><span class="v">{{ report.completedCount ?? 0 }} / {{ report.totalPlanCount ?? 0 }} 项</span></div>
          <div class="kv-item"><span class="k">生成时间</span><span class="v">{{ fmtDateTime(report.generatedAt) }}</span></div>
          <div class="kv-item"><span class="k">报告查看人</span><span class="v">患者本人</span></div>
        </div>
      </div>

      <div class="section-title">各时点随访趋势</div>
      <div class="card trend-card">
        <template v-if="trend.length">
          <div v-for="(t, i) in trend" :key="i" class="trend-item">
            <div class="trend-head">
              <span class="trend-name">{{ t.timepointName || t.timepointCode }}</span>
              <span class="tag" :class="riskTag(t.riskLevel)">{{ riskLabel(t.riskLevel) }}</span>
            </div>
            <div class="trend-meta">
              <span>计划日期：{{ fmtDate(t.planDate) }}</span>
              <span>提交：{{ t.submitTime || '—' }}</span>
            </div>
            <div class="trend-score">
              <span class="muted small">量表总分</span>
              <b>{{ t.totalScore ?? '—' }}</b>
              <span v-if="t.isSupplement === 1" class="tag warn">补录</span>
              <span class="muted small">{{ timelinessLabel(t.timelinessStatus) }}</span>
            </div>
          </div>
        </template>
        <div v-else class="empty-box small">统计周期内暂无已完成的随访记录</div>
      </div>

      <div class="warm-note">
        <span>ⓘ</span>
        <p>{{ report.disclaimer || '本报告仅用于健康管理参考，不替代医生诊断与治疗意见。如出现剧烈腹痛、大出血、晕厥等急症，请立即就医或拨打 120。' }}</p>
      </div>

      <button class="btn-primary" :disabled="exporting" @click="exportPdf">{{ exporting ? '正在生成 PDF…' : '导出 PDF 报告' }}</button>
      <p class="pdf-tip">导出的 PDF 带有查看人水印与免责声明，请妥善保管，勿随意转发他人。</p>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { showToast } from 'vant'
import request, { downloadWithAuth } from '../../utils/request'
import { usePatientAuthStore } from '../../stores/patientAuth'
import { fmtDate, fmtDateTime, riskLabel, timelinessLabel } from '../../utils/format'

const route = useRoute()
const auth = usePatientAuthStore()
const loading = ref(true)
const exporting = ref(false)
const errorMsg = ref('')
const report = ref({})

const trend = computed(() => {
  const t = report.value.trend
  if (Array.isArray(t)) return t
  if (typeof t === 'string') { try { const p = JSON.parse(t); return Array.isArray(p) ? p : [] } catch { return [] } }
  return []
})
function riskTag(level) {
  return { GOOD: 'green', NORMAL: 'blue', ATTENTION: 'warn', HIGH: 'danger' }[level] || 'gray'
}

async function load() {
  loading.value = true
  try {
    report.value = await request.get(`/patient/reports/${route.params.id}`, { silent: true })
  } catch (e) {
    errorMsg.value = e?.message || '康复报告不存在'
  } finally { loading.value = false }
}
async function exportPdf() {
  exporting.value = true
  try {
    await downloadWithAuth(`/report/${report.value.id}/export-pdf`, `康复报告-${report.value.reportNo || report.value.id}.pdf`)
  } catch (e) {
    showToast(e.message || '导出失败，请稍后重试')
  } finally { exporting.value = false }
}
onMounted(load)
</script>

<style scoped>
.head-card { padding: 1rem; }
.head-top { display: flex; justify-content: space-between; align-items: center; gap: .5rem; }
.report-no { font-size: .8rem; font-weight: 700; color: #42565c; word-break: break-all; text-align: right; }
.rate-hero { text-align: center; padding: .8rem 0 .9rem; margin-bottom: .85rem; border-bottom: 1px dashed #dfeae6; }
.rate-hero strong { display: block; font-size: 2.5rem; line-height: 1.1; color: var(--primary-dark); }
.rate-hero small { font-size: 1rem; margin-left: .15rem; }
.rate-hero span { font-size: .84rem; color: var(--muted); }
.trend-card { padding: .3rem 1rem; }
.trend-item { padding: .8rem 0; border-bottom: 1px dashed #e2ebe7; }
.trend-item:last-child { border-bottom: none; }
.trend-head { display: flex; justify-content: space-between; align-items: center; gap: .5rem; margin-bottom: .3rem; }
.trend-name { font-size: 1rem; font-weight: 700; }
.trend-meta { display: flex; flex-wrap: wrap; gap: .2rem .8rem; font-size: .78rem; color: #788b91; margin-bottom: .4rem; }
.trend-score { display: flex; align-items: center; flex-wrap: wrap; gap: .4rem .5rem; }
.trend-score b { font-size: 1.35rem; color: #133f37; }
.pdf-tip { margin: .6rem .3rem 0; text-align: center; font-size: .76rem; color: #7d8f95; line-height: 1.55; }
.empty-box.small { padding: 1.2rem 0; font-size: .86rem; }
</style>