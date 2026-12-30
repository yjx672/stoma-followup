<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">量表配置</h2>
        <p class="page-desc">维护随访问卷的题目、选项与评分规则；配置修改后需“确认生效”，患者端仅返回已确认量表结构。</p>
      </div>
      <el-button type="primary" @click="openScaleDialog()">新增量表</el-button>
    </div>

    <div class="page-card block">
      <div class="toolbar">
        <el-input v-model.trim="keyword" placeholder="搜索量表名称 / 编码" clearable style="width:260px" @keyup.enter="load" @clear="load" />
        <el-button @click="load">查询</el-button>
        <div class="spacer"></div>
        <el-button @click="load">刷新</el-button>
      </div>
      <el-table :data="scales" v-loading="loading" stripe border>
        <el-table-column prop="id" label="ID" width="65" />
        <el-table-column prop="scaleCode" label="量表编码" width="140" />
        <el-table-column prop="scaleName" label="量表名称" min-width="150" />
        <el-table-column prop="totalScoreMax" label="满分" width="80" />
        <el-table-column prop="description" label="说明" min-width="220" show-overflow-tooltip />
        <el-table-column prop="configStatus" label="配置状态" width="130">
          <template #default="{ row }">
            <el-tag :type="row.configStatus === 'CONFIRMED' ? 'success' : 'warning'" size="small">{{ configLabel(row.configStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="version" label="版本" width="70" />
        <el-table-column prop="effectiveDate" label="生效日期" width="110" />
        <el-table-column prop="confirmedAt" label="确认时间" width="160"><template #default="{ row }">{{ fmt(row.confirmedAt) }}</template></el-table-column>
        <el-table-column label="操作" width="300" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openItems(row)">配置题目</el-button>
            <el-button link type="primary" @click="openRules(row)">评分规则</el-button>
            <el-button link type="primary" @click="openScaleDialog(row)">编辑</el-button>
            <el-button v-if="row.configStatus !== 'CONFIRMED'" link type="success" @click="confirmScale(row)">确认生效</el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-hint">暂无量表</div></template>
      </el-table>
    </div>

    <!-- 量表基础信息 -->
    <el-dialog v-model="scaleDialog" :title="editingScale ? '编辑量表' : '新增量表'" width="640px">
      <el-form :model="scaleForm" label-width="104px">
        <el-form-item label="量表编码" required><el-input v-model.trim="scaleForm.scaleCode" :disabled="editingScale" placeholder="如 SELF_CARE_V2" /></el-form-item>
        <el-form-item label="量表名称" required><el-input v-model.trim="scaleForm.scaleName" placeholder="如 造口自我护理能力量表" /></el-form-item>
        <el-form-item label="总分满分"><el-input-number v-model="scaleForm.totalScoreMax" :min="1" :max="999" style="width:100%" /></el-form-item>
        <el-form-item label="量表说明"><el-input v-model="scaleForm.description" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="免责声明"><el-input v-model="scaleForm.disclaimerText" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="scaleDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveScale">保存</el-button>
      </template>
    </el-dialog>

    <!-- 题目与选项 -->
    <el-dialog v-model="itemsDialog" :title="`配置题目 · ${currentScale?.scaleName || ''}`" width="880px" top="5vh">
      <div class="hint-line">每题至少 2 个选项，选择题需填写分值；保存后量表进入“待确认”，需重新确认生效。</div>
      <div class="item-list">
        <div class="item-card" v-for="(item, idx) in items" :key="idx">
          <div class="item-head">
            <strong>第 {{ idx + 1 }} 题</strong>
            <div class="item-head-actions">
              <el-input v-model.trim="item.dimensionCode" placeholder="维度编码（可选）" style="width:150px" size="small" />
              <el-input v-model.trim="item.dimensionName" placeholder="维度名称（可选）" style="width:150px" size="small" />
              <el-button v-if="items.length > 1" link type="danger" @click="items.splice(idx, 1)">删除题目</el-button>
            </div>
          </div>
          <el-input v-model="item.questionText" placeholder="请输入题干" style="margin-bottom:8px" />
          <div class="opt-row" v-for="(opt, oi) in item.options" :key="oi">
            <span class="opt-label">{{ String.fromCharCode(65 + oi) }}</span>
            <el-input v-model="opt.optionText" placeholder="选项文案" />
            <el-input-number v-model="opt.score" :min="0" :max="100" size="small" style="width:110px" />
            <span class="muted">分</span>
            <el-button v-if="item.options.length > 2" link type="danger" @click="item.options.splice(oi, 1)">删除</el-button>
          </div>
          <el-button link type="primary" @click="item.options.push({ optionText: '', score: 0 })">+ 添加选项</el-button>
        </div>
      </div>
      <el-button type="primary" plain @click="items.push(newItem())">+ 添加题目</el-button>
      <template #footer>
        <el-button @click="itemsDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveItems">保存题目与选项</el-button>
      </template>
    </el-dialog>

    <!-- 评分规则 -->
    <el-dialog v-model="rulesDialog" :title="`评分规则 · ${currentScale?.scaleName || ''}`" width="1000px" top="5vh">
      <div class="hint-line">规则按优先级从高到低匹配；比较符：GTE / LTE / GT / LT / EQ / BETWEEN，BETWEEN 需同时填写下限和上限。</div>
      <el-table :data="rules" border size="small">
        <el-table-column label="范围" width="115">
          <template #default="{ row }"><el-select v-model="row.ruleScope" size="small"><el-option label="总分" value="TOTAL" /><el-option label="维度" value="DIMENSION" /></el-select></template>
        </el-table-column>
        <el-table-column label="比较符" width="115">
          <template #default="{ row }"><el-select v-model="row.compareOp" size="small"><el-option v-for="op in ['GTE','LTE','GT','LT','EQ','BETWEEN']" :key="op" :label="op" :value="op" /></el-select></template>
        </el-table-column>
        <el-table-column label="下限" width="100"><template #default="{ row }"><el-input-number v-model="row.thresholdMin" size="small" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column label="上限" width="100"><template #default="{ row }"><el-input-number v-model="row.thresholdMax" size="small" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column label="风险等级" width="115"><template #default="{ row }"><el-select v-model="row.riskLevel" size="small"><el-option label="GOOD 良好" value="GOOD" /><el-option label="NORMAL 一般" value="NORMAL" /><el-option label="ATTENTION 关注" value="ATTENTION" /><el-option label="HIGH 高风险" value="HIGH" /></el-select></template></el-table-column>
        <el-table-column label="建议人工" width="95"><template #default="{ row }"><el-select v-model="row.suggestHuman" size="small"><el-option label="否" :value="0" /><el-option label="是" :value="1" /></el-select></template></el-table-column>
        <el-table-column label="优先级" width="85"><template #default="{ row }"><el-input-number v-model="row.priority" size="small" :min="0" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column label="提示文案" min-width="220"><template #default="{ row }"><el-input v-model="row.tipText" size="small" placeholder="给患者的建议文案" /></template></el-table-column>
        <el-table-column label="操作" width="60"><template #default="{ $index }"><el-button link type="danger" @click="rules.splice($index, 1)">删</el-button></template></el-table-column>
      </el-table>
      <el-button type="primary" plain style="margin-top:10px" @click="rules.push(newRule())">+ 添加规则</el-button>
      <template #footer>
        <el-button @click="rulesDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveRules">保存评分规则</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '../../utils/request'

const loading = ref(false)
const saving = ref(false)
const keyword = ref('')
const scales = ref([])
const scaleDialog = ref(false)
const editingScale = ref(false)
const scaleForm = reactive({ id: null, scaleCode: '', scaleName: '', totalScoreMax: 20, description: '', disclaimerText: '本量表仅用于健康管理参考，不作诊疗依据。' })

const itemsDialog = ref(false)
const items = ref([])
const currentScale = ref(null)
const rulesDialog = ref(false)
const rules = ref([])

function fmt(v) { return v ? String(v).replace('T', ' ').slice(0, 16) : '—' }
function configLabel(v) { return { CONFIRMED: '已确认生效', PENDING_CONFIRM: '待确认', DRAFT: '草稿' }[v] || v }
function normalize(d) { return Array.isArray(d) ? d : d?.records || d?.list || [] }

async function load() {
  loading.value = true
  try {
    const data = await request.get('/scale/scales', { params: { keyword: keyword.value || undefined, pageNum: 1, pageSize: 100 } })
    scales.value = normalize(data)
  } catch { /* ignore */ } finally { loading.value = false }
}

function openScaleDialog(row) {
  editingScale.value = Boolean(row)
  Object.assign(scaleForm, row ? {
    id: row.id, scaleCode: row.scaleCode, scaleName: row.scaleName, totalScoreMax: row.totalScoreMax,
    description: row.description || '', disclaimerText: row.disclaimerText || ''
  } : { id: null, scaleCode: '', scaleName: '', totalScoreMax: 20, description: '', disclaimerText: '本量表仅用于健康管理参考，不作诊疗依据。' })
  scaleDialog.value = true
}

async function saveScale() {
  if (!scaleForm.scaleCode || !scaleForm.scaleName) return ElMessage.warning('请填写量表编码和名称')
  saving.value = true
  try {
    const body = { ...scaleForm }
    if (editingScale.value) {
      await request.put(`/scale/scales/${scaleForm.id}`, body)
      ElMessage.success('量表已更新，配置状态重置为待确认')
    } else {
      await request.post('/scale/scales', body)
      ElMessage.success('量表已创建')
    }
    scaleDialog.value = false
    await load()
  } catch { /* ignore */ } finally { saving.value = false }
}

function newItem() {
  return { questionText: '', dimensionCode: '', dimensionName: '', options: [{ optionText: '是', score: 1 }, { optionText: '否', score: 0 }] }
}

async function openItems(row) {
  currentScale.value = row
  try {
    const detail = await request.get(`/scale/scales/${row.id}/detail`)
    items.value = (detail.items || []).map((it) => ({
      questionText: it.questionText,
      dimensionCode: it.dimensionCode || '',
      dimensionName: it.dimensionName || '',
      options: (it.options || []).map((o) => ({ optionText: o.optionText, score: Number(o.score ?? 0) }))
    }))
    if (!items.value.length) items.value = [newItem()]
    itemsDialog.value = true
  } catch { /* ignore */ }
}

async function saveItems() {
  for (let i = 0; i < items.value.length; i++) {
    const it = items.value[i]
    if (!it.questionText || !it.questionText.trim()) return ElMessage.warning(`请填写第 ${i + 1} 题题干`)
    if (!it.options || it.options.length < 2) return ElMessage.warning(`第 ${i + 1} 题至少需要两个选项`)
    for (const o of it.options) {
      if (!o.optionText || !o.optionText.trim()) return ElMessage.warning(`第 ${i + 1} 题存在空选项文案`)
    }
  }
  saving.value = true
  try {
    const payload = items.value.map((it, idx) => ({
      itemNo: idx + 1, questionText: it.questionText.trim(), dimensionCode: it.dimensionCode || null,
      dimensionName: it.dimensionName || null, questionType: 'SINGLE', requiredFlag: 1,
      options: it.options.map((o, oi) => ({ optionCode: String.fromCharCode(65 + oi), optionText: o.optionText.trim(), score: o.score ?? 0, sortOrder: oi + 1 }))
    }))
    await request.put(`/scale/scales/${currentScale.value.id}/items`, { items: payload })
    ElMessage.success('题目与选项已保存，请确认生效')
    itemsDialog.value = false
    await load()
  } catch { /* ignore */ } finally { saving.value = false }
}

function newRule() {
  return { ruleScope: 'TOTAL', compareOp: 'GTE', thresholdMin: 0, thresholdMax: null, riskLevel: 'GOOD', suggestHuman: 0, tipText: '', priority: 1 }
}

async function openRules(row) {
  currentScale.value = row
  try {
    const data = await request.get(`/scale/scales/${row.id}/score-rules`)
    rules.value = (Array.isArray(data) ? data : data?.records || []).map((r) => ({
      ruleScope: r.ruleScope || 'TOTAL', compareOp: r.compareOp || 'GTE', thresholdMin: r.thresholdMin === null ? 0 : Number(r.thresholdMin),
      thresholdMax: r.thresholdMax === null || r.thresholdMax === undefined ? null : Number(r.thresholdMax), riskLevel: r.riskLevel || 'GOOD',
      suggestHuman: Number(r.suggestHuman ?? 0), tipText: r.tipText || '', priority: Number(r.priority ?? 1)
    }))
    if (!rules.value.length) rules.value = [newRule()]
    rulesDialog.value = true
  } catch { /* ignore */ }
}

async function saveRules() {
  if (!rules.value.length) return ElMessage.warning('至少需要一条评分规则')
  for (let i = 0; i < rules.value.length; i++) {
    const r = rules.value[i]
    if (r.thresholdMin === null || r.thresholdMin === undefined) return ElMessage.warning(`第 ${i + 1} 条规则缺少下限阈值`)
    if (r.compareOp === 'BETWEEN' && (r.thresholdMax === null || r.thresholdMax === undefined)) return ElMessage.warning(`第 ${i + 1} 条 BETWEEN 规则需填写上限`)
  }
  saving.value = true
  try {
    await request.post(`/scale/scales/${currentScale.value.id}/score-rules`, { rules: rules.value })
    ElMessage.success('评分规则已保存，请确认生效')
    rulesDialog.value = false
    await load()
  } catch { /* ignore */ } finally { saving.value = false }
}

async function confirmScale(row) {
  try {
    await ElMessageBox.confirm(`确认量表「${row.scaleName}」配置无误并生效？生效后患者端可见并可计分。`, '确认生效', { type: 'warning' })
    await request.post(`/scale/scales/${row.id}/confirm`)
    ElMessage.success('量表已确认生效')
    await load()
  } catch { /* ignore */ }
}

onMounted(load)
</script>

<style scoped>
.block { padding: 18px 20px; }
.hint-line { background: #f4f8fd; border: 1px solid #dbe9f8; color: #40618f; font-size: 12.5px; border-radius: 8px; padding: 8px 12px; margin-bottom: 12px; line-height: 1.6; }
.item-list { display: flex; flex-direction: column; gap: 12px; margin-bottom: 12px; max-height: 55vh; overflow-y: auto; padding-right: 4px; }
.item-card { border: 1px solid #e5eaf2; border-radius: 10px; padding: 12px 14px; background: #fbfcfe; }
.item-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; gap: 10px; }
.item-head-actions { display: flex; gap: 8px; align-items: center; }
.opt-row { display: flex; align-items: center; gap: 8px; margin-bottom: 6px; }
.opt-label { width: 22px; height: 22px; border-radius: 50%; background: #e8f2ff; color: #1677ff; display: flex; align-items: center; justify-content: center; font-size: 12px; font-weight: 700; flex-shrink: 0; }
</style>