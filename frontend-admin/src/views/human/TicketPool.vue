<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">人工咨询工单池</h2>
        <p class="page-desc">急症触发及患者主动咨询进入共享工单池；超时工单置顶高亮，认领后请及时答复患者。</p>
      </div>
    </div>

    <div class="page-card block">
      <div class="toolbar">
        <el-input v-model.trim="query.keyword" placeholder="工单号 / 患者 / 问题" clearable style="width:220px" @keyup.enter="load(1)" @clear="load(1)" />
        <el-select v-model="query.status" placeholder="状态" clearable style="width:130px" @change="load(1)">
          <el-option label="待认领" value="PENDING" /><el-option label="处理中" value="CLAIMED" /><el-option label="已回复" value="REPLIED" /><el-option label="已关闭" value="CLOSED" />
        </el-select>
        <el-select v-model="query.sourceType" placeholder="来源" clearable style="width:160px" @change="load(1)">
          <el-option label="患者主动咨询" value="PATIENT_ACTIVE" /><el-option label="AI 急症转工单" value="AI_EMERGENCY" /><el-option label="AI 转人工" value="AI_TRANSFER" /><el-option label="量表高危" value="SCALE_HIGH_RISK" />
        </el-select>
        <el-button type="primary" plain @click="load(1)">查询</el-button>
        <div class="spacer"></div>
        <el-button @click="load()">刷新</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" stripe border :row-class-name="rowClass">
        <el-table-column prop="ticketNo" label="工单号" width="175" />
        <el-table-column prop="patientName" label="患者" width="100" />
        <el-table-column prop="sourceType" label="来源" width="140"><template #default="{ row }">{{ sourceLabel(row.sourceType) }}</template></el-table-column>
        <el-table-column prop="questionText" label="咨询问题" min-width="240" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="{ PENDING: 'warning', CLAIMED: 'primary', REPLIED: 'success', CLOSED: 'info' }[row.status] || 'info'" size="small">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="assigneeName" label="认领人" width="105"><template #default="{ row }">{{ row.assigneeName || '未认领' }}</template></el-table-column>
        <el-table-column label="超时" width="85">
          <template #default="{ row }"><el-tag v-if="row.overdue" type="danger" effect="dark" size="small">已超时</el-tag><span v-else class="muted">正常</span></template>
        </el-table-column>
        <el-table-column prop="deadlineAt" label="响应截止" width="160"><template #default="{ row }"><span :class="{ 'danger-text': row.overdue }">{{ fmt(row.deadlineAt) }}</span></template></el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="160"><template #default="{ row }">{{ fmt(row.createTime) }}</template></el-table-column>
        <el-table-column label="操作" width="245" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button v-if="row.status === 'PENDING'" link type="success" @click="claim(row)">认领</el-button>
            <el-button v-if="['PENDING','CLAIMED'].includes(row.status)" link type="warning" @click="openTransfer(row)">转派</el-button>
            <el-button v-if="['PENDING','CLAIMED'].includes(row.status)" link type="primary" @click="openReply(row)">答复</el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-hint">暂无工单</div></template>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" :total="total" @size-change="load(1)" @current-change="load()" />
      </div>
    </div>

    <el-dialog v-model="detailDialog" title="工单详情" width="620px">
      <div v-if="detail" class="detail">
        <div class="kv-grid">
          <div class="kv-item"><span class="k">工单号</span>{{ detail.ticketNo }}</div>
          <div class="kv-item"><span class="k">状态</span>{{ statusLabel(detail.status) }}</div>
          <div class="kv-item"><span class="k">患者</span>{{ detail.patientName }}（{{ detail.phoneMasked }}）</div>
          <div class="kv-item"><span class="k">来源</span>{{ sourceLabel(detail.sourceType) }}</div>
          <div class="kv-item"><span class="k">认领人</span>{{ detail.assigneeName || '未认领' }}</div>
          <div class="kv-item"><span class="k">响应截止</span>{{ fmt(detail.deadlineAt) }}</div>
        </div>
        <div class="sec-title">咨询问题</div>
        <p class="box pre-line">{{ detail.questionText }}</p>
        <template v-if="detail.replyText">
          <div class="sec-title">医护答复</div>
          <p class="box pre-line success-box">{{ detail.replyText }}</p>
        </template>
      </div>
    </el-dialog>

    <el-dialog v-model="replyDialog" title="答复患者" width="560px">
      <el-input v-model="replyText" type="textarea" :rows="6" placeholder="请输入专业、通俗的答复内容，提交后患者端将收到通知" />
      <template #footer>
        <el-button @click="replyDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doReply">提交答复</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="transferDialog" title="转派工单" width="480px">
      <el-form label-width="96px">
        <el-form-item label="目标医护ID"><el-input-number v-model="transferForm.targetStaffId" :min="1" style="width:100%" /></el-form-item>
        <el-form-item label="转派说明"><el-input v-model="transferForm.remark" type="textarea" :rows="2" placeholder="可选" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="transferDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doTransfer">确认转派</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '../../utils/request'

function fmt(v) { return v ? String(v).replace('T', ' ').slice(0, 16) : '—' }
function statusLabel(v) { return { PENDING: '待认领', CLAIMED: '处理中', REPLIED: '已回复', CLOSED: '已关闭' }[v] || v }
function sourceLabel(v) { return { PATIENT_ACTIVE: '患者主动咨询', AI_EMERGENCY: 'AI 急症转工单', AI_TRANSFER: 'AI 转人工', SCALE_HIGH_RISK: '量表高危' }[v] || v || '—' }
function rowClass({ row }) { return row.overdue ? 'overdue-row' : '' }

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const query = reactive({ pageNum: 1, pageSize: 10, keyword: '', status: '', sourceType: '' })
const detailDialog = ref(false)
const detail = ref(null)
const replyDialog = ref(false)
const replyText = ref('')
const current = ref(null)
const transferDialog = ref(false)
const transferForm = reactive({ targetStaffId: 2, remark: '' })

async function load(page) {
  if (page) query.pageNum = page
  loading.value = true
  try {
    const params = {}
    Object.entries(query).forEach(([k, v]) => { if (v !== '' && v !== null && v !== undefined) params[k] = v })
    const data = await request.get('/human/tickets', { params })
    rows.value = data.records || []
    total.value = Number(data.total || 0)
  } catch { /* ignore */ } finally { loading.value = false }
}

async function openDetail(row) {
  detailDialog.value = true
  detail.value = row
  try { detail.value = await request.get(`/human/tickets/${row.id}`) } catch { /* keep row */ }
}

async function claim(row) {
  try {
    await ElMessageBox.confirm(`确认认领工单 ${row.ticketNo}？认领后由您负责答复。`, '认领工单', { type: 'warning' })
    await request.post(`/human/tickets/${row.id}/claim`)
    ElMessage.success('认领成功')
    await load()
  } catch { /* ignore */ }
}

function openReply(row) {
  current.value = row
  replyText.value = ''
  replyDialog.value = true
}
async function doReply() {
  if (!replyText.value.trim()) return ElMessage.warning('请输入答复内容')
  saving.value = true
  try {
    await request.post(`/human/tickets/${current.value.id}/reply`, { replyText: replyText.value.trim() })
    ElMessage.success('答复已提交，患者将收到通知')
    replyDialog.value = false
    await load()
  } catch { /* ignore */ } finally { saving.value = false }
}

function openTransfer(row) {
  current.value = row
  transferForm.targetStaffId = 2
  transferForm.remark = ''
  transferDialog.value = true
}
async function doTransfer() {
  if (!transferForm.targetStaffId) return ElMessage.warning('请填写目标医护ID')
  saving.value = true
  try {
    await request.post(`/human/tickets/${current.value.id}/transfer`, { targetStaffId: transferForm.targetStaffId, remark: transferForm.remark || null })
    ElMessage.success('转派成功')
    transferDialog.value = false
    await load()
  } catch { /* ignore */ } finally { saving.value = false }
}

onMounted(() => load())
</script>

<style scoped>
.block { padding: 18px 20px; }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
.detail { font-size: 13px; }
.sec-title { font-weight: 700; color: #111827; margin: 14px 0 6px; }
.box { background: #f7f9fc; border-radius: 8px; padding: 10px 12px; margin: 0; line-height: 1.7; color: #374151; }
.success-box { background: #f0faf3; color: #1f6b3c; }
:deep(.overdue-row) { background: #fff5f5 !important; }
</style>