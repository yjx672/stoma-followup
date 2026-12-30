<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">时效与排班</h2>
        <p class="page-desc">配置人工工单响应时效规则与工作时间日历；人工工单建单要求规则与工作时间均处于“已确认生效”。</p>
      </div>
    </div>

    <div class="page-card block">
      <div class="section-head">
        <div><h3>响应时效规则</h3><p>超时工单在工单池置顶高亮，按工作时段精确计算截止时间。</p></div>
        <el-button type="primary" size="small" @click="openRule()">新增规则</el-button>
      </div>
      <el-table :data="rules" v-loading="loading" stripe border>
        <el-table-column prop="id" label="ID" width="65" />
        <el-table-column prop="ruleCode" label="规则编码" width="150" />
        <el-table-column prop="dispatchMode" label="派单模式" width="130" />
        <el-table-column prop="responseLimitHours" label="响应时限(小时)" width="125" />
        <el-table-column prop="overdueHighlight" label="超时高亮" width="95"><template #default="{ row }">{{ row.overdueHighlight === 1 ? '是' : '否' }}</template></el-table-column>
        <el-table-column prop="allowTransfer" label="允许转派" width="95"><template #default="{ row }">{{ row.allowTransfer === 1 ? '是' : '否' }}</template></el-table-column>
        <el-table-column prop="configStatus" label="配置状态" width="125"><template #default="{ row }"><el-tag :type="row.configStatus === 'CONFIRMED' ? 'success' : 'warning'" size="small">{{ configLabel(row.configStatus) }}</el-tag></template></el-table-column>
        <el-table-column prop="version" label="版本" width="65" />
        <el-table-column prop="effectiveDate" label="生效日期" width="108" />
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openRule(row)">编辑</el-button>
            <el-button v-if="row.configStatus !== 'CONFIRMED'" link type="success" @click="confirmItem('rules', row)">确认生效</el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-hint">暂无规则</div></template>
      </el-table>
    </div>

    <div class="page-card block">
      <div class="section-head">
        <div><h3>工作时间配置</h3><p>支持工作日（星期掩码）、特殊工作日（调休上班）、节假日休息；无配置时人工建单将被拒绝。</p></div>
        <el-button type="primary" size="small" @click="openWorkTime()">新增配置</el-button>
      </div>
      <el-table :data="workTimes" v-loading="loading" stripe border>
        <el-table-column prop="id" label="ID" width="65" />
        <el-table-column prop="configType" label="配置类型" width="140" />
        <el-table-column prop="weekdayMask" label="星期掩码" width="120" />
        <el-table-column prop="specialDate" label="特殊日期" width="115" />
        <el-table-column prop="workStartTime" label="开始时间" width="105" />
        <el-table-column prop="workEndTime" label="结束时间" width="105" />
        <el-table-column prop="remark" label="备注" min-width="180" />
        <el-table-column prop="configStatus" label="配置状态" width="125"><template #default="{ row }"><el-tag :type="row.configStatus === 'CONFIRMED' ? 'success' : 'warning'" size="small">{{ configLabel(row.configStatus) }}</el-tag></template></el-table-column>
        <el-table-column prop="version" label="版本" width="65" />
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openWorkTime(row)">编辑</el-button>
            <el-button v-if="row.configStatus !== 'CONFIRMED'" link type="success" @click="confirmItem('work-times', row)">确认生效</el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-hint">暂无工作时间配置</div></template>
      </el-table>
    </div>

    <el-dialog v-model="ruleDialog" :title="editing ? '编辑响应规则' : '新增响应规则'" width="560px">
      <el-form :model="ruleForm" label-width="130px">
        <el-form-item label="规则编码" required><el-input v-model.trim="ruleForm.ruleCode" :disabled="editing" placeholder="如 TICKET_24H" /></el-form-item>
        <el-form-item label="派单模式"><el-select v-model="ruleForm.dispatchMode" style="width:100%"><el-option label="科室共享池" value="DEPT_POOL" /><el-option label="指定负责人" value="ASSIGNED" /></el-select></el-form-item>
        <el-form-item label="响应时限(小时)" required><el-input-number v-model="ruleForm.responseLimitHours" :min="1" :max="240" style="width:100%" /></el-form-item>
        <el-form-item label="超时高亮"><el-switch v-model="ruleForm.overdueHighlight" :active-value="1" :inactive-value="0" /></el-form-item>
        <el-form-item label="允许转派"><el-switch v-model="ruleForm.allowTransfer" :active-value="1" :inactive-value="0" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="ruleDialog = false">取消</el-button><el-button type="primary" :loading="saving" @click="saveRule">保存</el-button></template>
    </el-dialog>

    <el-dialog v-model="wtDialog" :title="editing ? '编辑工作时间' : '新增工作时间'" width="600px">
      <el-form :model="wtForm" label-width="120px">
        <el-form-item label="配置类型" required>
          <el-select v-model="wtForm.configType" style="width:100%">
            <el-option label="工作日（WEEKDAY）" value="WEEKDAY" /><el-option label="特殊工作日（调休上班）" value="SPECIAL_WORK" /><el-option label="节假日休息（HOLIDAY_OFF）" value="HOLIDAY_OFF" /><el-option label="特殊休息日" value="SPECIAL_OFF" />
          </el-select>
        </el-form-item>
        <el-form-item label="星期掩码" v-if="wtForm.configType === 'WEEKDAY'"><el-input v-model.trim="wtForm.weekdayMask" placeholder="1,2,3,4,5（1=周一，7=周日）" /></el-form-item>
        <el-form-item label="特殊日期" v-else><el-date-picker v-model="wtForm.specialDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
        <el-form-item label="工作开始时间" :required="wtForm.configType !== 'HOLIDAY_OFF' && wtForm.configType !== 'SPECIAL_OFF'"><el-input v-model.trim="wtForm.workStartTime" placeholder="08:30" /></el-form-item>
        <el-form-item label="工作结束时间" :required="wtForm.configType !== 'HOLIDAY_OFF' && wtForm.configType !== 'SPECIAL_OFF'"><el-input v-model.trim="wtForm.workEndTime" placeholder="17:30" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="wtForm.remark" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="wtDialog = false">取消</el-button><el-button type="primary" :loading="saving" @click="saveWorkTime">保存</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '../../utils/request'

const loading = ref(false)
const saving = ref(false)
const rules = ref([])
const workTimes = ref([])
const editing = ref(false)
const ruleDialog = ref(false)
const wtDialog = ref(false)
const ruleForm = reactive({ id: null, ruleCode: '', dispatchMode: 'DEPT_POOL', responseLimitHours: 24, overdueHighlight: 1, allowTransfer: 1 })
const wtForm = reactive({ id: null, configType: 'WEEKDAY', weekdayMask: '1,2,3,4,5', specialDate: null, workStartTime: '08:30', workEndTime: '17:30', remark: '' })

function configLabel(v) { return { CONFIRMED: '已确认生效', PENDING_CONFIRM: '待确认', DRAFT: '草稿' }[v] || v }
function normalize(d) { return Array.isArray(d) ? d : d?.records || [] }

async function load() {
  loading.value = true
  try {
    const [r, w] = await Promise.all([request.get('/human/rules'), request.get('/human/work-times')])
    rules.value = normalize(r)
    workTimes.value = normalize(w)
  } catch { /* ignore */ } finally { loading.value = false }
}

function openRule(row) {
  editing.value = Boolean(row)
  Object.assign(ruleForm, row ? {
    id: row.id, ruleCode: row.ruleCode, dispatchMode: row.dispatchMode || 'DEPT_POOL', responseLimitHours: Number(row.responseLimitHours || 24),
    overdueHighlight: Number(row.overdueHighlight ?? 1), allowTransfer: Number(row.allowTransfer ?? 1)
  } : { id: null, ruleCode: '', dispatchMode: 'DEPT_POOL', responseLimitHours: 24, overdueHighlight: 1, allowTransfer: 1 })
  ruleDialog.value = true
}
async function saveRule() {
  if (!ruleForm.ruleCode) return ElMessage.warning('请填写规则编码')
  saving.value = true
  try {
    if (editing.value) await request.put(`/human/rules/${ruleForm.id}`, { ...ruleForm })
    else await request.post('/human/rules', { ...ruleForm })
    ElMessage.success(editing.value ? '规则已更新，需重新确认生效' : '规则已创建')
    ruleDialog.value = false
    await load()
  } catch { /* ignore */ } finally { saving.value = false }
}

function openWorkTime(row) {
  editing.value = Boolean(row)
  Object.assign(wtForm, row ? {
    id: row.id, configType: row.configType || 'WEEKDAY', weekdayMask: row.weekdayMask || '', specialDate: row.specialDate || null,
    workStartTime: (row.workStartTime || '').slice(0, 5), workEndTime: (row.workEndTime || '').slice(0, 5), remark: row.remark || ''
  } : { id: null, configType: 'WEEKDAY', weekdayMask: '1,2,3,4,5', specialDate: null, workStartTime: '08:30', workEndTime: '17:30', remark: '' })
  wtDialog.value = true
}
async function saveWorkTime() {
  if (!wtForm.configType) return ElMessage.warning('请选择配置类型')
  if (wtForm.configType === 'WEEKDAY' && !wtForm.weekdayMask) return ElMessage.warning('工作日配置必须填写星期掩码')
  if (wtForm.configType !== 'WEEKDAY' && !wtForm.specialDate) return ElMessage.warning('非工作日配置必须填写特殊日期')
  saving.value = true
  try {
    const body = { ...wtForm, specialDate: wtForm.specialDate || null }
    if (editing.value) await request.put(`/human/work-times/${wtForm.id}`, body)
    else await request.post('/human/work-times', body)
    ElMessage.success(editing.value ? '工作时间已更新，需重新确认生效' : '工作时间已创建')
    wtDialog.value = false
    await load()
  } catch { /* ignore */ } finally { saving.value = false }
}

async function confirmItem(kind, row) {
  try {
    await ElMessageBox.confirm('确认该配置无误并生效？', '确认生效', { type: 'warning' })
    await request.post(`/human/${kind}/${row.id}/confirm`)
    ElMessage.success('已确认生效')
    await load()
  } catch { /* ignore */ }
}

onMounted(load)
</script>

<style scoped>
.block { padding: 18px 20px; margin-bottom: 16px; }
.section-head { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 12px; }
.section-head h3 { margin: 0 0 4px; font-size: 15px; color: #111827; }
.section-head p { margin: 0; color: #8a94a6; font-size: 12.5px; }
</style>