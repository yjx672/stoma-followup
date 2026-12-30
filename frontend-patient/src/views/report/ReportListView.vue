<template>
  <div class="page report-page">
    <div class="top-nav">
      <button class="back-btn" aria-label="返回" @click="$router.back()"><van-icon name="arrow-left" /></button>
      <span class="nav-title">我的康复报告</span>
      <button class="nav-action" @click="auth.toggleFontLarge()">{{ auth.fontLarge ? '标准字' : '大字版' }}</button>
    </div>

    <div class="warm-note">
      <span>📋</span>
      <p>康复报告由主管医护根据您的随访记录生成，汇总随访完成情况与量表总分趋势，仅作健康管理参考。</p>
    </div>

    <div v-if="loading" class="loading-box">正在加载康复报告…</div>
    <template v-else>
      <div v-if="!reports.length" class="card empty-box">
        <span class="emoji">📋</span>
        暂无康复报告
        <p class="muted small" style="margin-top:.4rem">医护生成后会在这里显示，您也可以联系主管医护了解康复进展</p>
      </div>
      <div v-for="r in reports" :key="r.id" class="card report-card" @click="$router.push(`/report/${r.id}`)">
        <div class="report-top">
          <span class="report-no">{{ r.reportNo }}</span>
          <span class="tag">康复报告</span>
        </div>
        <div class="rate-row">
          <div class="rate-main">
            <strong>{{ r.ontimeRate ?? 0 }}<small>%</small></strong>
            <span>按时完成率</span>
          </div>
          <div class="rate-sub">
            <p><b>{{ r.completedCount ?? 0 }}</b> / {{ r.totalPlanCount ?? 0 }} 项随访已完成</p>
            <p class="muted small">统计周期：{{ fmtDate(r.periodStart) }} 至 {{ fmtDate(r.periodEnd) }}</p>
            <p class="muted small">生成时间：{{ fmtDateTime(r.generatedAt) }}</p>
          </div>
        </div>
        <div class="report-foot">
          <span class="muted small">{{ r.disclaimer || '仅供健康管理参考，不替代医生诊疗' }}</span>
          <span class="view-link">查看详情 ›</span>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import request from '../../utils/request'
import { usePatientAuthStore } from '../../stores/patientAuth'
import { fmtDate, fmtDateTime } from '../../utils/format'

const auth = usePatientAuthStore()
const loading = ref(true)
const reports = ref([])

onMounted(async () => {
  loading.value = true
  try {
    const data = await request.get('/patient/reports', { silent: true })
    reports.value = Array.isArray(data) ? data : []
  } catch { reports.value = [] } finally { loading.value = false }
})
</script>

<style scoped>
.report-card { padding: 1rem; cursor: pointer; }
.report-top { display: flex; justify-content: space-between; align-items: center; gap: .5rem; margin-bottom: .65rem; }
.report-no { font-size: .8rem; color: #5d7177; font-weight: 600; word-break: break-all; }
.rate-row { display: flex; align-items: center; gap: .9rem; padding: .65rem .75rem; background: #f5faf8; border-radius: .8rem; }
.rate-main { flex: none; text-align: center; padding-right: .8rem; border-right: 1px dashed #d3e4de; }
.rate-main strong { display: block; font-size: 1.9rem; line-height: 1.1; color: var(--primary-dark); }
.rate-main small { font-size: .85rem; font-weight: 700; margin-left: .1rem; }
.rate-main span { font-size: .76rem; color: var(--muted); }
.rate-sub { min-width: 0; }
.rate-sub p { margin: 0 0 .15rem; font-size: .88rem; color: #364a50; line-height: 1.5; }
.rate-sub b { color: var(--primary-dark); font-size: 1.02rem; }
.report-foot { display: flex; justify-content: space-between; align-items: center; gap: .6rem; margin-top: .7rem; }
.report-foot .small { flex: 1; line-height: 1.45; font-size: .74rem; display: -webkit-box; -webkit-line-clamp: 1; -webkit-box-orient: vertical; overflow: hidden; }
.view-link { flex: none; font-size: .88rem; font-weight: 700; color: var(--primary-dark); }
</style>