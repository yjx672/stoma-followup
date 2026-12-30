<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">满意度调查</h2>
        <p class="page-desc">向患者推送匿名满意度问卷并查看汇总；答卷仅保留科室、选项与建议，不关联患者身份。</p>
      </div>
      <el-button type="primary" @click="openPush">推送问卷</el-button>
    </div>

    <div class="stats-row">
      <div class="stat page-card"><span>已回收问卷</span><strong>{{ summary.total || 0 }}</strong><small>份（匿名）</small></div>
      <div class="stat page-card"><span>文字建议</span><strong>{{ summary.suggestionCount || 0 }}</strong><small>条</small></div>
      <div class="stat page-card"><span>统计口径</span><strong class="small-strong">匿名汇总</strong><small>不可追溯患者</small></div>
    </div>

    <div class="page-card block">
      <div class="toolbar">
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期" style="width:280px" />
        <el-button type="primary" plain @click="loadSummary">查询汇总</el-button>
        <div class="spacer"></div>
        <el-button @click="loadSummary">刷新</el-button>
      </div>

      <div class="q-grid">
        <div class="q-card" v-for="(title, idx) in questionTitles" :key="idx">
          <div class="q-head"><span class="q-no">Q{{ idx + 1 }}</span>{{ title }}</div>
          <template v-if="dist[idx] && Object.keys(dist[idx]).length">
            <div class="bar-row" v-for="(cnt, opt) in dist[idx]" :key="opt">
              <div class="bar-label"><span>{{ optionLabel(opt) }}</span><b>{{ cnt }} 份</b></div>
              <div class="bar-track"><div class="bar-fill" :style="{ width: percent(cnt) + '%' }"></div></div>
            </div>
          </template>
          <div v-else class="empty-hint small">暂无数据</div>
        </div>
      </div>
    </div>

    <div class="page-card block">
      <div class="section-title">患者建议（最近 100 条）</div>
      <el-table :data="summary.suggestions || []" stripe border>
        <el-table-column prop="id" label="编号" width="75" />
        <el-table-column prop="suggestion" label="建议内容" min-width="320" />
        <el-table-column prop="submitDate" label="提交日期" width="120" />
        <el-table-column prop="createTime" label="提交时间" width="165"><template #default="{ row }">{{ fmt(row.createTime) }}</template></el-table-column>
        <template #empty><div class="empty-hint">暂无文字建议</div></template>
      </el-table>
    </div>

    <el-dialog v-model="pushDialog" title="推送满意度问卷" width="520px">
      <el-form label-width="90px">
        <el-form-item label="选择患者" required>
          <el-select v-model="pushForm.patientIds" multiple filterable placeholder="可多选患者" style="width:100%">
            <el-option v-for="p in patients" :key="p.id" :label="`${p.patientName}（#${p.id} ${p.phoneMasked || ''}）`" :value="p.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <div class="hint-line">患者端将收到“满意度调查邀请”站内消息；已有待填问卷的患者会被自动跳过。</div>
      <template #footer><el-button @click="pushDialog = false">取消</el-button><el-button type="primary" :loading="pushing" @click="doPush">确认推送</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '../../utils/request'

const questionTitles = ['本次住院/就诊整体满意度', '医护服务态度', '健康宣教与指导', '随访提醒及时性', '对科室工作的总体认可']
const summary = ref({ total: 0, suggestionCount: 0, distributions: {}, suggestions: [] })
const dateRange = ref([])
const pushDialog = ref(false), pushing = ref(false), patients = ref([])
const pushForm = reactive({ patientIds: [] })

const dist = computed(() => {
  const d = summary.value.distributions || {}
  return [0, 1, 2, 3, 4].map((i) => d['q' + (i + 1)] || {})
})
function percent(cnt) {
  const t = Number(summary.value.total || 0)
  return t > 0 ? Math.round((Number(cnt) / t) * 100) : 0
}
function optionLabel(v) {
  return { A: '非常满意 / 很好', B: '满意 / 较好', C: '一般', D: '不满意 / 较差' }[v] || v || '未填写'
}
function fmt(v) { return v ? String(v).replace('T', ' ').slice(0, 16) : '—' }

async function loadSummary() {
  try {
    const params = {}
    if (dateRange.value && dateRange.value.length === 2) {
      params.dateFrom = dateRange.value[0]
      params.dateTo = dateRange.value[1]
    }
    const data = await request.get('/survey/summary', { params })
    summary.value = { total: 0, suggestionCount: 0, distributions: {}, suggestions: [], ...(data || {}) }
  } catch { /* ignore */ }
}

async function openPush() {
  pushForm.patientIds = []
  pushDialog.value = true
  try {
    const data = await request.get('/patients', { params: { pageNum: 1, pageSize: 100 } })
    patients.value = data.records || []
  } catch { /* ignore */ }
}
async function doPush() {
  if (!pushForm.patientIds.length) return ElMessage.warning('请选择至少一名患者')
  pushing.value = true
  try {
    const data = await request.post('/survey/push', { patientIds: pushForm.patientIds })
    ElMessage.success(`成功推送 ${data?.pushedCount ?? 0} 份，跳过已有待填 ${data?.skippedCount ?? 0} 份`)
    pushDialog.value = false
    await loadSummary()
  } catch { /* ignore */ } finally { pushing.value = false }
}

onMounted(loadSummary)
</script>

<style scoped>
.block { padding: 18px 20px; margin-bottom: 16px; }
.stats-row { display: grid; grid-template-columns: repeat(3, 1fr); gap: 14px; margin-bottom: 16px; }
.stat { padding: 16px 18px; display: flex; flex-direction: column; gap: 5px; }
.stat span { color: #6b7280; font-size: 12.5px; }
.stat strong { font-size: 28px; color: #14539c; line-height: 1.2; }
.stat strong.small-strong { font-size: 20px; }
.stat small { color: #9ca3af; font-size: 12px; }
.q-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 14px; }
.q-card { border: 1px solid #e8edf5; border-radius: 12px; padding: 14px 16px; background: #fbfcff; }
.q-head { font-weight: 600; color: #1f2937; margin-bottom: 10px; display: flex; align-items: center; gap: 8px; font-size: 13.5px; }
.q-no { background: #e8f2ff; color: #1677ff; border-radius: 6px; padding: 2px 6px; font-size: 11.5px; font-weight: 700; }
.bar-row { margin-bottom: 8px; }
.bar-label { display: flex; justify-content: space-between; font-size: 12.5px; color: #4b5563; margin-bottom: 3px; }
.bar-track { height: 8px; background: #e9eef5; border-radius: 99px; overflow: hidden; }
.bar-fill { height: 100%; background: linear-gradient(90deg, #1677ff, #4cc9b0); border-radius: 99px; transition: width .3s; }
.section-title { font-weight: 700; margin-bottom: 10px; color: #111827; }
.empty-hint.small { padding: 12px; font-size: 12px; }
.hint-line { background: #f4f8fd; border: 1px solid #dbe9f8; color: #40618f; font-size: 12.5px; border-radius: 8px; padding: 8px 12px; line-height: 1.6; }
</style>