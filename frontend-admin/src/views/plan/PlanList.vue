<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">随访计划</h2>
        <p class="page-desc">基于已确认的随访模板生成 D0/D7/D30/D90/D180 五时点计划；调整超出免审批窗口或次数时自动转审批。</p>
      </div>
      <el-button type="primary" @click="openGenerate">生成随访计划</el-button>
    </div>

    <div class="page-card block">
      <div class="toolbar">
        <el-input v-model.trim="query.patientName" placeholder="患者姓名" clearable style="width: 180px" @keyup.enter="load(1)" @clear="load(1)" />
        <el-select v-model="query.planStatus" placeholder="计划状态" clearable style="width: 165px" @change="load(1)">
          <el-option v-for="(v, k) in planStatusMap" :key="k" :label="v" :value="k" />
        </el-select>
        <el-select v-model="query.timepointCode" placeholder="随访时点" clearable style="width: 130px" @change="load(1)">
          <el-option v-for="tp in ['D0','D7','D30','D90','D180']" :key="tp" :label="tp" :value="tp" />
        </el-select>
        <el-button type="primary" plain @click="load(1)">查询</el-button>
        <div class="spacer"></div>
        <el-button @click="load()">刷新</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" stripe border>
        <el-table-column prop="id" label="ID" width="75" />
        <el-table-column prop="patientName" label="患者" width="105" />
        <el-table-column prop="timepointCode" label="时点" width="75" />
        <el-table-column prop="timepointName" label="时点名称" width="105" />
        <el-table-column prop="scaleName" label="随访问卷" min-width="140" />
        <el-table-column prop="originPlanDate" label="原计划日期" width="110" />
        <el-table-column prop="planDate" label="当前计划日期" width="115">
          <template #default="{ row }"><span :class="{ 'warning-text': row.isOverdue }">{{ row.planDate }}</span></template>
        </el-table-column>
        <el-table-column prop="adjustCount" label="已调整" width="75" />
        <el-table-column prop="planStatus" label="计划状态" width="145">
          <template #default="{ row }">
            <el-tag :type="statusType(row.planStatus)" size="small">{{ planStatusMap[row.planStatus] || row.planStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="timelinessStatus" label="及时性" width="100">
          <template #default="{ row }">{{ timelinessMap[row.timelinessStatus] || row.timelinessStatus || '—' }}</template>
        </el-table-column>
        <el-table-column prop="ownerStaffName" label="主管医护" width="105" />
        <el-table-column prop="completedAt" label="完成时间" width="155"><template #default="{ row }">{{ fmt(row.completedAt) }}</template></el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :disabled="['COMPLETED','CANCELLED','ADJUST_PENDING_APPROVAL'].includes(row.planStatus)" @click="openAdjust(row)">调整日期</el-button>
            <el-button link type="primary" @click="openLogs(row)">调整日志</el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-hint">暂无随访计划，可点击右上角“生成随访计划”</div></template>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" :total="total" @size-change="load(1)" @current-change="load()" />
      </div>
    </div>

    <el-dialog v-model="genDialog" title="生成随访计划" width="480px">
      <el-form label-width="100px">
        <el-form-item label="患者" required>
          <el-select v-model="genForm.patientId" filterable placeholder="选择患者" style="width:100%">
            <el-option v-for="p in patients" :key="p.id" :label="`${p.patientName}（#${p.id} 出院 ${p.dischargeDate || '未设置'}）`" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="覆盖旧计划"><el-switch v-model="genForm.force" /></el-form-item>
      </el-form>
      <div class="hint-line">将按患者出院日期与已确认的默认随访模板生成 5 个时点计划；若未设置出院日期或模板未确认，后端会返回提示。</div>
      <template #footer>
        <el-button @click="genDialog = false">取消</el-button>
        <el-button type="primary" :loading="generating" @click="doGenerate">确认生成</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="adjustDialog" title="调整随访计划日期" width="500px">
      <el-form label-width="100px">
        <el-form-item label="患者">
          <el-input :model-value="`${adjustRow?.patientName || ''} · ${adjustRow?.timepointName || ''}`" disabled />
        </el-form-item>
        <el-form-item label="原计划日期"><el-input :model-value="adjustRow?.planDate" disabled /></el-form-item>
        <el-form-item label="调整后日期" required>
          <el-date-picker v-model="adjustForm.planDate" type="date" value-format="YYYY-MM-DD" placeholder="选择新日期" style="width:100%" />
        </el-form-item>
        <el-form-item label="调整原因" required>
          <el-input v-model.trim="adjustForm.reason" type="textarea" :rows="3" placeholder="如：患者外地复诊改约 / 术后恢复原因需延后" />
        </el-form-item>
      </el-form>
      <div class="hint-line">差值不超过模板免审批窗口且未超最多次数时直接生效并记录 MANUAL_ADJUST；否则将自动提交科室负责人审批。</div>
      <template #footer>
        <el-button @click="adjustDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doAdjust">提交调整</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="logsDialog" title="调整日志" width="760px">
      <el-table :data="logs" border size="small" v-loading="logsLoading">
        <el-table-column prop="changeType" label="变更类型" width="150" />
        <el-table-column prop="oldPlanDate" label="原日期" width="110" />
        <el-table-column prop="newPlanDate" label="新日期" width="110" />
        <el-table-column prop="reason" label="原因" min-width="180" />
        <el-table-column prop="approvalInstanceId" label="审批实例" width="95" />
        <el-table-column prop="createTime" label="时间" width="155"><template #default="{ row }">{{ fmt(row.createTime) }}</template></el-table-column>
        <template #empty><div class="empty-hint">暂无调整记录</div></template>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '../../utils/request'

const planStatusMap = { PENDING: '待随访', COMPLETED: '已完成', OVERDUE_UNVISITED: '逾期未访', ADJUST_PENDING_APPROVAL: '调整审批中', CANCELLED: '已取消' }
const timelinessMap = { ONTIME: '按期', DELAYED: '延迟', OVERDUE: '逾期' }
function statusType(s) { return { PENDING: 'primary', COMPLETED: 'success', OVERDUE_UNVISITED: 'danger', ADJUST_PENDING_APPROVAL: 'warning', CANCELLED: 'info' }[s] || 'info' }
function fmt(v) { return v ? String(v).replace('T', ' ').slice(0, 16) : '—' }
function normalize(d) { return Array.isArray(d) ? d : d?.records || [] }

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const query = reactive({ pageNum: 1, pageSize: 10, patientName: '', planStatus: '', timepointCode: '' })
const patients = ref([])

const genDialog = ref(false)
const generating = ref(false)
const genForm = reactive({ patientId: null, force: true })

const adjustDialog = ref(false)
const saving = ref(false)
const adjustRow = ref(null)
const adjustForm = reactive({ planDate: '', reason: '' })

const logsDialog = ref(false)
const logsLoading = ref(false)
const logs = ref([])

async function load(page) {
  if (page) query.pageNum = page
  loading.value = true
  try {
    const params = {}
    Object.entries(query).forEach(([k, v]) => { if (v !== '' && v !== null && v !== undefined) params[k] = v })
    const data = await request.get('/plan/plans', { params })
    rows.value = data.records || []
    total.value = Number(data.total || 0)
  } catch { /* ignore */ } finally { loading.value = false }
}

async function openGenerate() {
  genForm.patientId = null
  genForm.force = true
  genDialog.value = true
  try {
    const data = await request.get('/patients', { params: { pageNum: 1, pageSize: 100 } })
    patients.value = data.records || []
  } catch { /* ignore */ }
}

async function doGenerate() {
  if (!genForm.patientId) return ElMessage.warning('请选择患者')
  generating.value = true
  try {
    const data = await request.post('/plan/generate', { patientId: genForm.patientId, force: genForm.force })
    ElMessage.success(`随访计划生成成功，共 ${Array.isArray(data) ? data.length : (data?.plans?.length || data?.length || 5)} 个时点`)
    genDialog.value = false
    await load(1)
  } catch { /* ignore */ } finally { generating.value = false }
}

function openAdjust(row) {
  adjustRow.value = row
  adjustForm.planDate = ''
  adjustForm.reason = ''
  adjustDialog.value = true
}

async function doAdjust() {
  if (!adjustForm.planDate) return ElMessage.warning('请选择调整后的日期')
  if (!adjustForm.reason) return ElMessage.warning('请填写调整原因')
  saving.value = true
  try {
    await request.post(`/plan/plans/${adjustRow.value.id}/adjust`, { planDate: adjustForm.planDate, reason: adjustForm.reason }, { silent: true })
    ElMessage.success('计划日期调整成功')
    adjustDialog.value = false
    await load()
  } catch (e) {
    if (e.code === 42206) {
      ElMessageBox.alert('本次调整已超出免审批窗口或次数上限，系统已自动提交科室负责人审批，请到“审批待办”跟踪。', '已转审批', { type: 'warning' })
      adjustDialog.value = false
      await load()
    } else {
      ElMessage.error(e.message || '调整失败')
    }
  } finally { saving.value = false }
}

async function openLogs(row) {
  logsDialog.value = true
  logsLoading.value = true
  logs.value = []
  try {
    const data = await request.get(`/plan/plans/${row.id}/adjust-logs`)
    logs.value = normalize(data)
  } catch { /* ignore */ } finally { logsLoading.value = false }
}

onMounted(() => load())
</script>

<style scoped>
.block { padding: 18px 20px; }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
.hint-line { background: #f4f8fd; border: 1px solid #dbe9f8; color: #40618f; font-size: 12.5px; border-radius: 8px; padding: 8px 12px; line-height: 1.6; }
</style>