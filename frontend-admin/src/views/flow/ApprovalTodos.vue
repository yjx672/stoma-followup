<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">我的审批待办</h2>
        <p class="page-desc">展示当前登录角色（科室负责人 / 医护）待处理的计划超限调整与患者注销申请；处理后流程自动流转至下一节点。</p>
      </div>
      <el-button @click="load">刷新</el-button>
    </div>
    <div class="page-card block">
      <el-table :data="rows" v-loading="loading" stripe border>
        <el-table-column prop="id" label="实例ID" width="80" />
        <el-table-column prop="flowName" label="审批流程" min-width="170" />
        <el-table-column prop="bizType" label="业务类型" width="150"><template #default="{ row }">{{ bizLabel(row.bizType) }}</template></el-table-column>
        <el-table-column prop="applicantName" label="申请人" width="105"><template #default="{ row }">{{ row.applicantName || '—' }}</template></el-table-column>
        <el-table-column prop="nodeName" label="当前节点" width="170" />
        <el-table-column prop="approverRole" label="审批角色" width="115"><template #default="{ row }">{{ roleLabel(row.approverRole) }}</template></el-table-column>
        <el-table-column prop="actionType" label="节点动作" width="125"><template #default="{ row }">{{ row.actionType === 'EXECUTE_ANONYMIZE' ? '执行匿名化' : '审批' }}</template></el-table-column>
        <el-table-column prop="createTime" label="提交时间" width="160"><template #default="{ row }">{{ fmt(row.createTime) }}</template></el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button link type="success" @click="openAction(row, 'APPROVE')">通过</el-button>
            <el-button link type="danger" @click="openAction(row, 'REJECT')">驳回</el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-hint">暂无待办审批，所有事项均已处理</div></template>
      </el-table>
    </div>

    <el-dialog v-model="detailDialog" title="审批详情" width="620px">
      <div v-if="current">
        <div class="kv-grid">
          <div class="kv-item"><span class="k">流程</span>{{ current.flowName }}</div>
          <div class="kv-item"><span class="k">业务</span>{{ bizLabel(current.bizType) }}</div>
          <div class="kv-item"><span class="k">申请人</span>{{ current.applicantName || '—' }}</div>
          <div class="kv-item"><span class="k">当前节点</span>{{ current.nodeName }}（{{ roleLabel(current.approverRole) }}）</div>
        </div>
        <template v-if="currentDataEntries.length">
          <div class="sec-title">申请内容</div>
          <div class="data-box">
            <div class="data-line" v-for="[k, v] in currentDataEntries" :key="k"><span>{{ fieldLabel(k) }}</span><b>{{ v }}</b></div>
          </div>
        </template>
        <div class="sec-title">流转记录</div>
        <el-timeline v-if="history.length">
          <el-timeline-item v-for="(h, i) in history" :key="i" :timestamp="fmt(h.time)" placement="top">
            {{ eventLabel(h.event) }} · {{ h.nodeName || '' }} · {{ h.operatorName || '系统' }}<template v-if="h.comment"><div class="tl-comment">{{ h.comment }}</div></template>
          </el-timeline-item>
        </el-timeline>
        <div v-else class="empty-hint">暂无流转记录</div>
      </div>
    </el-dialog>

    <el-dialog v-model="actionDialog" :title="action === 'APPROVE' ? '审批通过' : '审批驳回'" width="500px">
      <el-input v-model="comment" type="textarea" :rows="4" :placeholder="action === 'APPROVE' ? '审批意见（可选，如：同意调整）' : '驳回理由（建议填写）'" />
      <template #footer><el-button @click="actionDialog = false">取消</el-button><el-button :type="action === 'APPROVE' ? 'primary' : 'danger'" :loading="saving" @click="submitAction">确认{{ action === 'APPROVE' ? '通过' : '驳回' }}</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '../../utils/request'

function fmt(v) { return v ? String(v).replace('T', ' ').slice(0, 16) : '—' }
function bizLabel(v) { return { PLAN_ADJUST_OVER: '随访计划超限调整', PATIENT_CANCEL: '患者注销申请', PATIENT_CANCEL_REQUEST: '患者注销申请', PLAN_ADJUST: '随访计划调整' }[v] || v || '—' }
function roleLabel(v) { return { DEPT_ADMIN: '科室负责人', MEDICAL: '医护' }[v] || v || '—' }
function eventLabel(v) { return { APPLY: '提交申请', APPROVE: '审批通过', REJECT: '审批驳回', EXECUTE_ANONYMIZE: '执行匿名化' }[v] || v || '操作' }
const fieldLabelMap = { planId: '计划ID', newPlanDate: '调整后日期', oldPlanDate: '原计划日期', reason: '申请原因', patientId: '患者ID', patientName: '患者姓名', adjustCount: '已调整次数', maxAdjustCount: '最大调整次数', timepointCode: '随访时点' }
function fieldLabel(k) { return fieldLabelMap[k] || k }
function parseHistory(row) {
  try {
    const h = row.historyJson || row.history || row.historyList
    if (Array.isArray(h)) return h
    if (typeof h === 'string' && h.trim()) { const p = JSON.parse(h); return Array.isArray(p) ? p : [] }
  } catch { /* ignore */ }
  return []
}

const loading = ref(false), saving = ref(false), rows = ref([])
const detailDialog = ref(false), current = ref(null)
const actionDialog = ref(false), action = ref('APPROVE'), comment = ref('')
const history = computed(() => (current.value ? parseHistory(current.value) : []))
const currentDataEntries = computed(() => {
  const c = current.value || {}
  const raw = c.bizData || c.biz_data || c.instanceData || c.detail || {}
  let obj = raw
  if (typeof raw === 'string') { try { obj = JSON.parse(raw) } catch { obj = {} } }
  if (!obj || typeof obj !== 'object' || Array.isArray(obj)) return []
  return Object.entries(obj).filter(([, v]) => v !== null && v !== undefined && v !== '' && typeof v !== 'object')
})

async function load() {
  loading.value = true
  try {
    const data = await request.get('/flow/instances/todos')
    rows.value = Array.isArray(data) ? data : data?.records || []
  } catch { /* ignore */ } finally { loading.value = false }
}
function openDetail(row) { current.value = row; detailDialog.value = true }
function openAction(row, act) { current.value = row; action.value = act; comment.value = ''; actionDialog.value = true }
async function submitAction() {
  saving.value = true
  try {
    await request.post(`/flow/instances/${current.value.id}/action`, { action: action.value, comment: comment.value.trim() || '同意' })
    ElMessage.success(action.value === 'APPROVE' ? '审批已通过' : '已驳回该申请')
    actionDialog.value = false
    await load()
  } catch { /* ignore */ } finally { saving.value = false }
}
onMounted(load)
</script>

<style scoped>
.block { padding: 18px 20px; }
.sec-title { font-weight: 700; margin: 14px 0 8px; color: #111827; }
.data-box { background: #f7f9fc; border-radius: 8px; padding: 10px 12px; }
.data-line { display: flex; justify-content: space-between; gap: 16px; padding: 5px 0; font-size: 13px; border-bottom: 1px dashed #e5eaf2; }
.data-line:last-child { border-bottom: none; }
.data-line span { color: #7b869a; }
.tl-comment { color: #5b667a; font-size: 12.5px; margin-top: 3px; }
</style>