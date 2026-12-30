<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">随访模板</h2>
        <p class="page-desc">配置病种对应的随访时点、偏移天数、随访问卷与调整/补录规则；模板确认生效后才能生成随访计划。</p>
      </div>
      <el-button type="primary" @click="openDialog()">新增模板</el-button>
    </div>

    <div class="page-card block">
      <div class="toolbar">
        <el-input v-model.trim="keyword" placeholder="搜索模板名称 / 编码" clearable style="width: 250px" @keyup.enter="load" @clear="load" />
        <el-button @click="load">查询</el-button>
        <div class="spacer"></div>
        <el-button @click="load">刷新</el-button>
      </div>
      <el-table :data="templates" v-loading="loading" stripe border row-key="id">
        <el-table-column type="expand">
          <template #default="{ row }">
            <div class="expand-box">
              <el-table :data="row.items || []" size="small" border>
                <el-table-column prop="timepointCode" label="时点编码" width="100" />
                <el-table-column prop="timepointName" label="时点名称" width="110" />
                <el-table-column prop="offsetDays" label="出院后偏移天数" width="125" />
                <el-table-column prop="scaleName" label="随访问卷" min-width="160" />
                <el-table-column prop="defaultMethod" label="默认方式" width="100" />
                <el-table-column prop="adjustWindowDays" label="免审批窗口(天)" width="125" />
                <el-table-column prop="maxAdjustCount" label="最大调整次数" width="115" />
                <el-table-column prop="overdueGraceDays" label="延迟容忍(天)" width="110" />
                <el-table-column prop="requiredFlag" label="必填" width="70"><template #default="{ row: it }">{{ it.requiredFlag === 1 ? '是' : '否' }}</template></el-table-column>
                <template #empty><div class="empty-hint">该模板尚未配置时点</div></template>
              </el-table>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="id" label="ID" width="65" />
        <el-table-column prop="templateCode" label="模板编码" width="160" />
        <el-table-column prop="templateName" label="模板名称" min-width="180" />
        <el-table-column prop="diseaseCode" label="适用病种" width="140" />
        <el-table-column prop="isDefault" label="默认" width="75"><template #default="{ row }">{{ row.isDefault === 1 ? '是' : '否' }}</template></el-table-column>
        <el-table-column prop="configStatus" label="配置状态" width="125">
          <template #default="{ row }"><el-tag :type="row.configStatus === 'CONFIRMED' ? 'success' : 'warning'" size="small">{{ configLabel(row.configStatus) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="version" label="版本" width="65" />
        <el-table-column prop="effectiveDate" label="生效日期" width="108" />
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑模板</el-button>
            <el-button v-if="row.configStatus !== 'CONFIRMED'" link type="success" @click="confirmTemplate(row)">确认生效</el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-hint">暂无随访模板</div></template>
      </el-table>
    </div>

    <el-dialog v-model="dialog" :title="editing ? '编辑随访模板' : '新增随访模板'" width="1040px" top="4vh">
      <el-form :model="form" label-width="100px" class="base-form">
        <el-form-item label="模板编码" required><el-input v-model.trim="form.templateCode" :disabled="editing" placeholder="如 COLORECTAL_STD" /></el-form-item>
        <el-form-item label="模板名称" required><el-input v-model.trim="form.templateName" placeholder="如 结直肠癌造口术后标准随访" /></el-form-item>
        <el-form-item label="适用病种" required><el-select v-model="form.diseaseCode" style="width:100%"><el-option label="结直肠癌" value="colorectal_cancer" /><el-option label="膀胱癌" value="bladder_cancer" /><el-option label="其他" value="other" /></el-select></el-form-item>
        <el-form-item label="默认模板"><el-switch v-model="form.isDefault" :active-value="1" :inactive-value="0" /></el-form-item>
      </el-form>
      <div class="hint-line">时点按出院日期 offset_days 生成计划；同一模板内时点编码不可重复。</div>
      <el-table :data="form.items" border size="small">
        <el-table-column label="时点编码" width="105"><template #default="{ row }"><el-input v-model.trim="row.timepointCode" size="small" placeholder="D7" /></template></el-table-column>
        <el-table-column label="时点名称" width="120"><template #default="{ row }"><el-input v-model.trim="row.timepointName" size="small" placeholder="术后7天" /></template></el-table-column>
        <el-table-column label="偏移天数" width="95"><template #default="{ row }"><el-input-number v-model="row.offsetDays" size="small" :min="0" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column label="随访问卷" min-width="170">
          <template #default="{ row }">
            <el-select v-model="row.scaleId" size="small" clearable placeholder="选择量表" style="width:100%">
              <el-option v-for="s in scales" :key="s.id" :label="`${s.scaleName}${s.configStatus === 'CONFIRMED' ? '' : '（待确认）'}`" :value="s.id" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="方式" width="105"><template #default="{ row }"><el-select v-model="row.defaultMethod" size="small"><el-option label="线上" value="ONLINE" /><el-option label="电话" value="PHONE" /></el-select></template></el-table-column>
        <el-table-column label="调整窗口" width="90"><template #default="{ row }"><el-input-number v-model="row.adjustWindowDays" size="small" :min="0" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column label="最多次数" width="90"><template #default="{ row }"><el-input-number v-model="row.maxAdjustCount" size="small" :min="0" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column label="补录容忍" width="90"><template #default="{ row }"><el-input-number v-model="row.overdueGraceDays" size="small" :min="0" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column label="操作" width="58"><template #default="{ $index }"><el-button link type="danger" @click="form.items.splice($index, 1)">删</el-button></template></el-table-column>
      </el-table>
      <el-button type="primary" plain style="margin-top:10px" @click="addItem">+ 添加随访时点</el-button>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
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
const templates = ref([])
const scales = ref([])
const dialog = ref(false)
const editing = ref(false)
const form = reactive({ id: null, templateCode: '', templateName: '', diseaseCode: 'colorectal_cancer', isDefault: 1, items: [] })

function configLabel(v) { return { CONFIRMED: '已确认生效', PENDING_CONFIRM: '待确认', DRAFT: '草稿' }[v] || v }
function normalize(d) { return Array.isArray(d) ? d : d?.records || d?.list || [] }

function defaultItems() {
  return [
    { timepointCode: 'D0', timepointName: '出院前', offsetDays: 0, scaleId: null, defaultMethod: 'ONLINE', adjustWindowDays: 7, maxAdjustCount: 2, overdueGraceDays: 3, requiredFlag: 1 },
    { timepointCode: 'D7', timepointName: '术后7天', offsetDays: 7, scaleId: null, defaultMethod: 'ONLINE', adjustWindowDays: 7, maxAdjustCount: 2, overdueGraceDays: 3, requiredFlag: 1 },
  ]
}
function addItem() {
  const next = form.items.length + 1
  form.items.push({ timepointCode: 'D' + (next * 7), timepointName: `随访时点${next}`, offsetDays: next * 7, scaleId: null, defaultMethod: 'ONLINE', adjustWindowDays: 7, maxAdjustCount: 2, overdueGraceDays: 3, requiredFlag: 1 })
}

async function load() {
  loading.value = true
  try {
    const [t, s] = await Promise.all([
      request.get('/scale/templates', { params: { keyword: keyword.value || undefined } }),
      request.get('/scale/scales', { params: { pageNum: 1, pageSize: 100 } })
    ])
    templates.value = normalize(t)
    scales.value = normalize(s)
  } catch { /* ignore */ } finally { loading.value = false }
}

function openDialog(row) {
  editing.value = Boolean(row)
  if (row) {
    Object.assign(form, {
      id: row.id, templateCode: row.templateCode, templateName: row.templateName, diseaseCode: row.diseaseCode,
      isDefault: Number(row.isDefault ?? 0),
      items: (row.items || []).map((it) => ({
        timepointCode: it.timepointCode, timepointName: it.timepointName, offsetDays: Number(it.offsetDays ?? 0),
        scaleId: it.scaleId ?? null, defaultMethod: it.defaultMethod || 'ONLINE', adjustWindowDays: Number(it.adjustWindowDays ?? 7),
        maxAdjustCount: Number(it.maxAdjustCount ?? 2), overdueGraceDays: Number(it.overdueGraceDays ?? 3), requiredFlag: 1
      }))
    })
  } else {
    Object.assign(form, { id: null, templateCode: '', templateName: '', diseaseCode: 'colorectal_cancer', isDefault: 1, items: defaultItems() })
  }
  dialog.value = true
}

async function save() {
  if (!form.templateCode || !form.templateName || !form.diseaseCode) return ElMessage.warning('请填写模板编码、名称和适用病种')
  if (!form.items.length) return ElMessage.warning('至少需要配置一个随访时点')
  const codes = new Set()
  for (let i = 0; i < form.items.length; i++) {
    const it = form.items[i]
    if (!it.timepointCode || !it.timepointName) return ElMessage.warning(`第 ${i + 1} 个时点缺少编码或名称`)
    if (codes.has(it.timepointCode)) return ElMessage.warning(`时点编码重复：${it.timepointCode}`)
    codes.add(it.timepointCode)
    if (it.offsetDays === null || it.offsetDays < 0) return ElMessage.warning(`第 ${i + 1} 个时点偏移天数非法`)
  }
  saving.value = true
  try {
    const body = {
      templateCode: form.templateCode, templateName: form.templateName, diseaseCode: form.diseaseCode, isDefault: form.isDefault,
      items: form.items.map((it) => ({ ...it, requiredFlag: 1 }))
    }
    if (editing.value) await request.put(`/scale/templates/${form.id}`, body)
    else await request.post('/scale/templates', body)
    ElMessage.success(editing.value ? '模板已更新，需重新确认生效' : '模板已创建')
    dialog.value = false
    await load()
  } catch { /* ignore */ } finally { saving.value = false }
}

async function confirmTemplate(row) {
  try {
    await ElMessageBox.confirm(`确认模板「${row.templateName}」配置无误并生效？`, '确认生效', { type: 'warning' })
    await request.post(`/scale/templates/${row.id}/confirm`)
    ElMessage.success('模板已确认生效')
    await load()
  } catch { /* ignore */ }
}

onMounted(load)
</script>

<style scoped>
.block { padding: 18px 20px; }
.expand-box { padding: 8px 16px 12px; background: #f8fafd; }
.base-form { display: grid; grid-template-columns: 1fr 1fr; column-gap: 16px; }
.hint-line { background: #f4f8fd; border: 1px solid #dbe9f8; color: #40618f; font-size: 12.5px; border-radius: 8px; padding: 8px 12px; margin-bottom: 10px; }
</style>