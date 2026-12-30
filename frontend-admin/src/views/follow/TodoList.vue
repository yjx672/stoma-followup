<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">随访执行</h2>
        <p class="page-desc">按 T-1、当日、逾期优先级处理待访计划；支持医护代录与逾期补录（补录必须填写原因）。</p>
      </div>
    </div>

    <div class="page-card block">
      <div class="toolbar">
        <el-input v-model.trim="query.keyword" placeholder="患者姓名关键词" clearable style="width:200px" @keyup.enter="load(1)" @clear="load(1)" />
        <el-select v-model="query.timepointCode" placeholder="随访时点" clearable style="width:130px" @change="load(1)">
          <el-option v-for="tp in ['D0','D7','D30','D90','D180']" :key="tp" :label="tp" :value="tp" />
        </el-select>
        <el-button type="primary" plain @click="load(1)">查询</el-button>
        <div class="spacer"></div>
        <el-button @click="load()">刷新</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" stripe border>
        <el-table-column prop="id" label="计划ID" width="80" />
        <el-table-column prop="patientName" label="患者" width="110" />
        <el-table-column prop="phoneMasked" label="手机号" width="120" />
        <el-table-column prop="timepointCode" label="时点" width="70" />
        <el-table-column prop="timepointName" label="时点名称" width="105" />
        <el-table-column prop="scaleName" label="量表" min-width="140" />
        <el-table-column prop="planDate" label="计划日期" width="110" />
        <el-table-column label="优先级" width="110">
          <template #default="{ row }">
            <el-tag v-if="row.isOverdue" type="danger" size="small">逾期</el-tag>
            <el-tag v-else-if="row.isDueToday" type="warning" size="small">今日</el-tag>
            <el-tag v-else-if="row.isTomorrow" type="primary" size="small">明日(T-1)</el-tag>
            <el-tag v-else type="info" size="small">待访</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="planStatus" label="计划状态" width="120">
          <template #default="{ row }"><el-tag :type="row.isOverdue ? 'danger' : 'primary'" size="small">{{ statusLabel(row.planStatus) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="215" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openAnswer(row, false)">医护代录</el-button>
            <el-button link type="warning" @click="openAnswer(row, true)">逾期补录</el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-hint">暂无待随访计划</div></template>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" :total="total" @size-change="load(1)" @current-change="load()" />
      </div>
    </div>

    <el-dialog v-model="answerDialog" :title="(supplement ? '逾期补录' : '医护代录') + (current ? ` · ${current.patientName} ${current.timepointName}` : '')" width="780px" top="4vh">
      <div v-loading="scaleLoading">
        <div class="hint-line" v-if="scale">
          随访问卷：{{ scale.scaleName }}（共 {{ scale.items?.length || 0 }} 题）。请根据患者实际情况填写，提交后系统自动计分并判定及时性。
        </div>
        <el-form v-if="supplement" label-width="92px" style="margin-bottom: 10px">
          <el-form-item label="补录原因" required><el-input v-model.trim="reason" placeholder="请填写逾期补录原因（必填）" /></el-form-item>
        </el-form>
        <el-form label-width="92px" style="margin-bottom: 10px">
          <el-form-item label="医护备注"><el-input v-model.trim="remark" placeholder="可选，补充说明患者情况" /></el-form-item>
        </el-form>
        <div v-for="(item, idx) in scale?.items || []" :key="item.id" class="q-card">
          <div class="q-title">{{ idx + 1 }}. {{ item.questionText }} <span v-if="item.requiredFlag === 1" class="danger-text">*</span></div>
          <el-radio-group v-if="item.questionType === 'SINGLE' || !item.questionType" v-model="answers[item.id].optionId" class="q-options">
            <el-radio v-for="opt in item.options || []" :key="opt.id" :value="opt.id" border>{{ opt.optionText }}（{{ opt.score }}分）</el-radio>
          </el-radio-group>
          <div v-else>
            <el-radio-group v-model="answers[item.id].optionId" class="q-options">
              <el-radio v-for="opt in item.options || []" :key="opt.id" :value="opt.id" border>{{ opt.optionText }}</el-radio>
            </el-radio-group>
            <el-input v-model="answers[item.id].textAnswer" type="textarea" :rows="2" placeholder="文本作答" style="margin-top:8px" />
          </div>
        </div>
        <div v-if="!scaleLoading && scale && !(scale.items || []).length" class="empty-hint">该时点未绑定随访问卷，无需作答</div>
      </div>
      <template #footer>
        <el-button @click="answerDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitAnswer">提交随访</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="resultDialog" title="随访提交结果" width="460px" align-center>
      <div class="result-box" v-if="result">
        <div class="score">{{ result.totalScore ?? '—' }}<small>分</small></div>
        <div class="result-tags">
          <el-tag :type="result.riskLevel === 'GOOD' || result.riskLevel === 'NORMAL' ? 'success' : 'danger'">{{ result.riskLevel || '—' }}</el-tag>
          <el-tag type="info">{{ timelinessMap[result.timelinessStatus] || result.timelinessStatus || '—' }}</el-tag>
          <el-tag v-if="result.suggestHuman === 1" type="warning">建议人工关注</el-tag>
        </div>
        <p class="tip">{{ result.tipText || '已记录本次随访结果。' }}</p>
      </div>
      <template #footer><el-button type="primary" @click="resultDialog = false">知道了</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '../../utils/request'

const timelinessMap = { ONTIME: '按期', DELAYED: '延迟', OVERDUE: '逾期' }
function statusLabel(v) { return { PENDING: '待随访', OVERDUE_UNVISITED: '逾期未访', COMPLETED: '已完成', ADJUST_PENDING_APPROVAL: '调整审批中' }[v] || v }

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const query = reactive({ pageNum: 1, pageSize: 10, keyword: '', timepointCode: '' })

const answerDialog = ref(false)
const scaleLoading = ref(false)
const submitting = ref(false)
const supplement = ref(false)
const current = ref(null)
const scale = ref(null)
const answers = reactive({})
const reason = ref('')
const remark = ref('')
const resultDialog = ref(false)
const result = ref(null)

async function load(page) {
  if (page) query.pageNum = page
  loading.value = true
  try {
    const params = {}
    Object.entries(query).forEach(([k, v]) => { if (v !== '' && v !== null && v !== undefined) params[k] = v })
    const data = await request.get('/follow/todos', { params })
    rows.value = data.records || []
    total.value = Number(data.total || 0)
  } catch { /* ignore */ } finally { loading.value = false }
}

async function openAnswer(row, isSupplement) {
  if (!row.scaleId) return ElMessage.warning('该时点未绑定随访问卷，无法代录')
  current.value = row
  supplement.value = isSupplement
  reason.value = ''
  remark.value = ''
  scale.value = null
  Object.keys(answers).forEach((k) => delete answers[k])
  answerDialog.value = true
  scaleLoading.value = true
  try {
    const detail = await request.get(`/scale/scales/${row.scaleId}/detail`)
    scale.value = detail
    ;(detail.items || []).forEach((it) => { answers[it.id] = { optionId: null, textAnswer: '' } })
  } catch { answerDialog.value = false } finally { scaleLoading.value = false }
}

async function submitAnswer() {
  if (supplement.value && !reason.value) return ElMessage.warning('逾期补录必须填写补录原因')
  const list = []
  for (const item of scale.value?.items || []) {
    const a = answers[item.id] || {}
    const isText = item.questionType && item.questionType !== 'SINGLE'
    if (item.requiredFlag === 1) {
      if (!isText && !a.optionId) return ElMessage.warning(`请完成第 ${item.itemNo || ''} 题：${item.questionText}`)
      if (isText && !a.textAnswer) return ElMessage.warning(`请填写第 ${item.itemNo || ''} 题文本作答`)
    }
    if (a.optionId || a.textAnswer) {
      list.push({ itemId: item.id, optionId: a.optionId || null, textAnswer: a.textAnswer || null })
    }
  }
  submitting.value = true
  try {
    const payload = { planId: current.value.id, answers: list, remark: remark.value || null }
    let data
    if (supplement.value) {
      data = await request.post('/follow/records/supplement', { ...payload, supplementReason: reason.value })
    } else {
      data = await request.post('/follow/records/proxy-submit', payload)
    }
    result.value = data || {}
    answerDialog.value = false
    resultDialog.value = true
    await load()
  } catch { /* ignore */ } finally { submitting.value = false }
}

onMounted(() => load())
</script>

<style scoped>
.block { padding: 18px 20px; }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
.hint-line { background: #f4f8fd; border: 1px solid #dbe9f8; color: #40618f; font-size: 12.5px; border-radius: 8px; padding: 8px 12px; line-height: 1.6; margin-bottom: 10px; }
.q-card { border: 1px solid #e8edf5; border-radius: 10px; padding: 12px 14px; margin-bottom: 10px; background: #fbfcff; }
.q-title { font-weight: 600; color: #1f2937; margin-bottom: 8px; line-height: 1.5; }
.q-options { display: flex; flex-wrap: wrap; gap: 8px; }
.q-options :deep(.el-radio) { margin-right: 0; }
.result-box { text-align: center; padding: 6px 10px 2px; }
.score { font-size: 42px; font-weight: 800; color: #14539c; line-height: 1.2; }
.score small { font-size: 14px; color: #6b7280; margin-left: 4px; }
.result-tags { display: flex; justify-content: center; gap: 8px; margin: 10px 0 12px; }
.tip { color: #4b5563; line-height: 1.7; font-size: 13.5px; margin: 0; }
</style>