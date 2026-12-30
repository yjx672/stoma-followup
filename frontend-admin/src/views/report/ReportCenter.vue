<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">康复报告与统计</h2>
        <p class="page-desc">按患者生成康复报告快照（含按期率、完成数与趋势），支持导出带查看人水印与免责声明的 PDF。</p>
      </div>
    </div>

    <div class="stats-row">
      <div class="stat page-card" v-for="s in statCards" :key="s.label">
        <span>{{ s.label }}</span><strong>{{ s.value }}</strong><small>{{ s.hint }}</small>
      </div>
    </div>

    <div class="page-card block">
      <div class="toolbar">
        <el-select v-model="patientId" filterable placeholder="选择患者" style="width: 300px" @change="loadReports">
          <el-option v-for="p in patients" :key="p.id" :label="`${p.patientName}（#${p.id} 出院 ${p.dischargeDate || '未设置'}）`" :value="p.id" />
        </el-select>
        <el-button type="primary" :loading="generating" :disabled="!patientId" @click="generate">生成康复报告</el-button>
        <el-button @click="loadReports">刷新</el-button>
        <div class="spacer"></div>
        <span class="muted">共 {{ reports.length }} 份报告</span>
      </div>

      <el-table :data="reports" v-loading="loading" stripe border>
        <el-table-column prop="reportNo" label="报告编号" width="190" />
        <el-table-column prop="periodStart" label="统计开始" width="110" />
        <el-table-column prop="periodEnd" label="统计结束" width="110" />
        <el-table-column prop="ontimeRate" label="按期率" width="95"><template #default="{ row }">{{ row.ontimeRate ?? '—' }}%</template></el-table-column>
        <el-table-column prop="completedCount" label="已完成" width="85" />
        <el-table-column prop="totalPlanCount" label="计划总数" width="85" />
        <el-table-column prop="generatedAt" label="生成时间" width="160"><template #default="{ row }">{{ fmt(row.generatedAt) }}</template></el-table-column>
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">查看详情</el-button>
            <el-button link type="success" @click="exportPdf(row)">导出 PDF</el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-hint">该患者暂无康复报告，点击“生成康复报告”创建快照</div></template>
      </el-table>
    </div>

    <el-drawer v-model="drawer" title="康复报告详情" size="620px">
      <div v-if="detail" v-loading="detailLoading">
        <div class="kv-grid detail-kv">
          <div class="kv-item"><span class="k">报告编号</span>{{ detail.reportNo }}</div>
          <div class="kv-item"><span class="k">患者</span>{{ detail.patientName || currentPatientName }}</div>
          <div class="kv-item"><span class="k">统计周期</span>{{ detail.periodStart }} ~ {{ detail.periodEnd }}</div>
          <div class="kv-item"><span class="k">按期率</span><strong>{{ detail.ontimeRate ?? '—' }}%</strong></div>
          <div class="kv-item"><span class="k">完成/计划</span>{{ detail.completedCount }} / {{ detail.totalPlanCount }}</div>
          <div class="kv-item"><span class="k">生成时间</span>{{ fmt(detail.generatedAt) }}</div>
          <div class="kv-item"><span class="k">查看人水印</span>{{ detail.watermarkText || '—' }}</div>
        </div>
        <div class="sec-title">康复趋势</div>
        <el-table :data="trendList" border size="small">
          <el-table-column v-for="(v, k) in (trendList[0] || {})" :key="k" :prop="k" :label="k" />
          <template #empty><div class="empty-hint">暂无趋势数据</div></template>
        </el-table>
        <div class="sec-title">阶段风险与提示</div>
        <p class="box pre-line">{{ detail.summary || detail.content || '报告已生成，请导出 PDF 查看完整内容（内含免责声明与查看人水印）。' }}</p>
        <div class="disclaimer">免责声明：本报告基于患者随访记录自动生成，仅用于健康管理参考，不能替代临床诊断与治疗意见。</div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request, { downloadWithAuth } from '../../utils/request'

function fmt(v) { return v ? String(v).replace('T', ' ').slice(0, 16) : '—' }
const patients = ref([])
const patientId = ref(null)
const reports = ref([])
const loading = ref(false)
const generating = ref(false)
const deptStats = ref({})
const drawer = ref(false)
const detail = ref(null)
const detailLoading = ref(false)

const statLabelMap = {
  totalPatients: '管理患者数', patientCount: '管理患者数', totalPlans: '随访计划总数', completedCount: '已完成随访数',
  ontimeRate: '全科按期率(%)', reportCount: '康复报告数', totalReports: '康复报告数', highRiskCount: '高风险随访数',
  pendingPlans: '待随访计划数', overdueCount: '逾期未访数', ticketCount: '人工工单数'
}
const statCards = computed(() => {
  const o = deptStats.value || {}
  const cards = []
  Object.entries(o).forEach(([k, v]) => {
    if (v !== null && v !== undefined && typeof v !== 'object') {
      cards.push({ label: statLabelMap[k] || k, value: v, hint: '实时统计' })
    }
  })
  if (!cards.length) return [{ label: '科室统计', value: '—', hint: '暂无数据' }, { label: '按期率', value: '—', hint: '生成随访后统计' }, { label: '报告总数', value: reports.value.length, hint: '当前患者' }]
  return cards.slice(0, 4)
})
const currentPatientName = computed(() => patients.value.find((p) => p.id === patientId.value)?.patientName || '—')
const trendList = computed(() => {
  const t = detail.value?.trend || detail.value?.trendData || []
  if (Array.isArray(t)) return t
  if (typeof t === 'object' && t) return [t]
  return []
})

async function loadStats() {
  try { deptStats.value = (await request.get('/report/dept/stats')) || {} } catch { /* ignore */ }
}
async function loadReports() {
  if (!patientId.value) return
  loading.value = true
  try {
    const data = await request.get(`/report/patients/${patientId.value}`)
    reports.value = Array.isArray(data) ? data : data?.records || []
  } catch { reports.value = [] } finally { loading.value = false }
}
async function generate() {
  if (!patientId.value) return ElMessage.warning('请先选择患者')
  generating.value = true
  try {
    await request.post(`/report/patients/${patientId.value}/generate`, {})
    ElMessage.success('康复报告快照已生成')
    await Promise.all([loadReports(), loadStats()])
  } catch { /* ignore */ } finally { generating.value = false }
}
async function openDetail(row) {
  drawer.value = true
  detailLoading.value = true
  detail.value = row
  try { detail.value = await request.get(`/report/${row.id}`) } catch { /* keep row */ } finally { detailLoading.value = false }
}
async function exportPdf(row) {
  try {
    await downloadWithAuth(`/report/${row.id}/export-pdf`, `康复报告-${row.reportNo || row.id}.pdf`)
    ElMessage.success('PDF 已开始下载')
  } catch { ElMessage.error('导出失败') }
}
onMounted(async () => {
  await loadStats()
  try {
    const data = await request.get('/patients', { params: { pageNum: 1, pageSize: 100 } })
    patients.value = data.records || []
    if (patients.value.length) { patientId.value = patients.value[0].id; await loadReports() }
  } catch { /* ignore */ }
})
</script>

<style scoped>
.block { padding: 18px 20px; }
.stats-row { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; margin-bottom: 16px; }
.stat { padding: 16px 18px; display: flex; flex-direction: column; gap: 5px; }
.stat span { color: #6b7280; font-size: 12.5px; }
.stat strong { font-size: 26px; color: #14539c; line-height: 1.2; }
.stat small { color: #9ca3af; font-size: 12px; }
.detail-kv { background: #f8fafd; border-radius: 10px; padding: 14px; margin-bottom: 14px; }
.sec-title { font-weight: 700; margin: 14px 0 8px; color: #111827; }
.box { background: #f7f9fc; border-radius: 8px; padding: 10px 12px; color: #374151; line-height: 1.7; margin: 0; }
.disclaimer { margin-top: 14px; font-size: 12px; color: #9a5b00; background: #fff9ee; border: 1px solid #f7e2b8; border-radius: 8px; padding: 8px 10px; line-height: 1.6; }
</style>