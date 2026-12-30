<template>
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <h2 class="page-title">{{ title }}</h2>
        <p class="page-desc">{{ description }}</p>
      </div>
      <slot name="head-actions" :reload="load" />
    </div>

    <div class="page-card crud-body">
      <div class="toolbar">
        <template v-if="searchable">
          <el-input v-model.trim="query.keyword" placeholder="输入关键词搜索" clearable @keyup.enter="load(1)" @clear="load(1)" />
          <el-button type="primary" plain @click="load(1)">查询</el-button>
        </template>
        <el-select v-for="flt in filters" :key="flt.prop" v-model="query[flt.prop]" :placeholder="flt.label" clearable :style="{ width: flt.width || '160px' }" @change="load(1)">
          <el-option v-for="opt in flt.options" :key="opt.value" :label="opt.label" :value="opt.value" />
        </el-select>
        <div class="spacer"></div>
        <slot name="toolbar" :reload="load"></slot>
        <el-button v-if="createApi !== false" type="primary" @click="openCreate">{{ createLabel }}</el-button>
        <el-button @click="load()">刷新</el-button>
      </div>

      <el-table :data="rows" stripe border style="width:100%" :row-key="rowKey" @selection-change="(v) => (selection = v)">
        <el-table-column v-if="selectable" type="selection" width="46" />
        <el-table-column
          v-for="col in columns"
          :key="col.prop"
          :prop="col.prop"
          :label="col.label"
          :width="col.width"
          :min-width="col.minWidth || 110"
          :align="col.align || 'left'"
          :show-overflow-tooltip="col.tooltip !== false"
        >
          <template #default="{ row }">
            <slot :name="'cell-' + col.prop" :row="row" :value="row[col.prop]">{{ display(row, col) }}</slot>
          </template>
        </el-table-column>
        <el-table-column v-if="showActionCol" label="操作" :width="actionWidth" fixed="right">
          <template #default="{ row }">
            <div class="action-cell">
              <slot name="actions" :row="row" :reload="load" />
              <el-button
                v-for="(a, idx) in visibleActions(row)"
                :key="idx"
                link
                :type="a.type || 'primary'"
                :loading="actionLoading === row[rowKey] + '-' + idx"
                @click="runAction(a, row, idx)"
              >{{ a.label }}</el-button>
              <el-button v-if="editable && (!rowEditShow || rowEditShow(row))" link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button v-if="deleteApi && (!rowDeleteShow || rowDeleteShow(row))" link type="danger" @click="removeRow(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
        <template #empty><div class="empty-hint">暂无数据</div></template>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          :total="total"
          @size-change="load(1)"
          @current-change="load()"
        />
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="editing ? '编辑' + title : createLabel" width="680px" top="7vh" destroy-on-close>
      <el-form :model="form" label-width="112px" class="form-grid">
        <el-form-item
          v-for="f in formFields"
          :key="f.prop"
          :label="f.label"
          :required="f.required"
          :class="{ 'span-2': f.span === 2 }"
        >
          <el-input v-if="f.type === 'textarea'" v-model="form[f.prop]" type="textarea" :rows="4" :placeholder="f.placeholder || '请输入' + f.label" />
          <el-input-number v-else-if="f.type === 'number'" v-model="form[f.prop]" :min="f.min ?? 0" :max="f.max ?? 999999" :controls-position="'right'" style="width:100%" />
          <el-select v-else-if="f.type === 'select' || f.type === 'patient' || f.type === 'scale'" v-model="form[f.prop]" :multiple="f.multiple" filterable clearable :placeholder="f.placeholder || '请选择' + f.label" style="width:100%">
            <el-option v-for="opt in fieldOptions(f)" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
          <el-date-picker v-else-if="f.type === 'date'" v-model="form[f.prop]" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width:100%" />
          <el-date-picker v-else-if="f.type === 'datetime'" v-model="form[f.prop]" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择时间" style="width:100%" />
          <el-switch v-else-if="f.type === 'switch'" v-model="form[f.prop]" :active-value="f.activeValue ?? 1" :inactive-value="f.inactiveValue ?? 0" />
          <el-input v-else v-model="form[f.prop]" :placeholder="f.placeholder || '请输入' + f.label" :disabled="f.disabledOnEdit && editing" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, useSlots } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '../utils/request'

const props = defineProps({
  title: { type: String, default: '数据管理' },
  description: { type: String, default: '' },
  api: { type: String, required: true },
  listApi: { type: String, default: '' },
  createApi: { type: [String, Boolean], default: '' },
  updateApi: { type: String, default: '' },
  deleteApi: { type: String, default: '' },
  createLabel: { type: String, default: '新增' },
  rowKey: { type: String, default: 'id' },
  columns: { type: Array, default: () => [] },
  formFields: { type: Array, default: () => [] },
  searchable: { type: Boolean, default: true },
  filters: { type: Array, default: () => [] },
  params: { type: Object, default: () => ({}) },
  actions: { type: Array, default: () => [] },
  editable: { type: Boolean, default: true },
  rowEditShow: { type: Function, default: null },
  rowDeleteShow: { type: Function, default: null },
  selectable: { type: Boolean, default: false },
  actionWidth: { type: Number, default: 220 },
  noPagination: { type: Boolean, default: false },
  buildCreateBody: { type: Function, default: null },
  buildUpdateBody: { type: Function, default: null },
  statusMap: { type: Object, default: () => ({}) },
  autoLoad: { type: Boolean, default: true }
})

const slots = useSlots()
const emit = defineEmits(['loaded', 'selection-change'])
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const editing = ref(false)
const currentRow = ref(null)
const actionLoading = ref('')
const selection = ref([])
const patients = ref([])
const scales = ref([])
const query = reactive({ pageNum: 1, pageSize: 10, keyword: '', ...props.params })

function normalizeList(data) {
  if (Array.isArray(data)) return { records: data, total: data.length }
  if (data && Array.isArray(data.records)) return { records: data.records, total: Number(data.total ?? data.records.length) }
  if (data && Array.isArray(data.list)) return { records: data.list, total: Number(data.total ?? data.list.length) }
  if (data && Array.isArray(data.rows)) return { records: data.rows, total: Number(data.total ?? data.rows.length) }
  return { records: [], total: 0 }
}

async function load(page) {
  if (page) query.pageNum = page
  loading.value = true
  try {
    const params = { ...query }
    if (!props.searchable) delete params.keyword
    Object.keys(params).forEach((k) => {
      if (params[k] === '' || params[k] === null || params[k] === undefined) delete params[k]
    })
    const data = await request.get(props.listApi || props.api, { params, silent: true })
    const n = normalizeList(data)
    rows.value = n.records
    total.value = n.total
    emit('loaded', n)
  } catch (e) {
    ElMessage.error(e.message || '加载列表失败')
    rows.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function display(row, col) {
  const v = row[col.prop]
  if (col.formatter) return col.formatter(v, row)
  if (col.type === 'status') {
    const map = col.statusMap || props.statusMap
    return map[v] || v || '—'
  }
  if (col.type === 'bool') return v === 1 || v === true ? '是' : '否'
  if (v === null || v === undefined || v === '') return '—'
  if (typeof v === 'number' && col.suffix) return v + col.suffix
  if (typeof v === 'object') return JSON.stringify(v)
  const s = String(v)
  if (col.type === 'datetime' || col.type === 'date') return s.replace('T', ' ').slice(0, 16)
  return s
}

const showActionCol = computed(() =>
  Boolean(slots.actions || props.actions.length || props.editable || props.deleteApi)
)

function evalShow(show, row) {
  if (typeof show === 'function') return show(row)
  if (typeof show === 'string') {
    try { return Boolean(new Function('ROW', `return (${show})`)(row)) } catch { return true }
  }
  return true
}

function visibleActions(row) {
  return (props.actions || []).filter((a) => evalShow(a.show, row))
}

function fieldOptions(f) {
  if (f.optionsSource === 'patients') {
    return patients.value.map((p) => ({ value: p.id, label: `${p.patientName}（#${p.id} ${p.phoneMasked || ''}）` }))
  }
  if (f.optionsSource === 'scales') {
    return scales.value.map((s) => ({ value: s.id, label: `${s.scaleName}（#${s.id} ${s.scaleCode || ''}）` }))
  }
  const opts = typeof f.options === 'function' ? f.options() : f.options || []
  return opts.map((o) => (typeof o === 'object' ? o : { label: String(o), value: o }))
}

const form = reactive({})

function todayStr() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}

function resetForm() {
  Object.keys(form).forEach((k) => delete form[k])
  props.formFields.forEach((f) => {
    let val = null
    if (typeof f.default === 'function') val = f.default()
    else if (f.default === 'TODAY') val = todayStr()
    else if (f.default !== undefined) val = f.default
    else if (f.type === 'number') val = null
    else if (f.multiple) val = []
    else if (f.type === 'switch') val = f.inactiveValue ?? 0
    form[f.prop] = val
  })
}

function openCreate() {
  editing.value = false
  currentRow.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editing.value = true
  currentRow.value = row
  resetForm()
  props.formFields.forEach((f) => {
    let v = row[f.prop]
    if (v === undefined) v = form[f.prop]
    if (Array.isArray(v)) v = [...v]
    if (typeof v === 'string' && (f.type === 'date') && v.length > 10) v = v.slice(0, 10)
    if (typeof v === 'string' && (f.type === 'datetime') && v.length > 19) v = v.replace('T', ' ').slice(0, 19)
    form[f.prop] = v
  })
  dialogVisible.value = true
}

function cleanBody() {
  const body = {}
  props.formFields.forEach((f) => {
    let v = form[f.prop]
    if (v === undefined) return
    if (v === '' && f.type !== 'textarea') v = null
    body[f.prop] = v
  })
  return body
}

async function save() {
  for (const f of props.formFields) {
    if (!f.required) continue
    const v = form[f.prop]
    if (v === null || v === undefined || v === '' || (Array.isArray(v) && !v.length)) {
      return ElMessage.warning(`请填写${f.label}`)
    }
  }
  saving.value = true
  try {
    let body = cleanBody()
    if (editing.value) {
      if (props.buildUpdateBody) body = props.buildUpdateBody(body, currentRow.value)
      const url = props.updateApi ? props.updateApi.replace('{id}', currentRow.value[props.rowKey]) : `${props.api}/${currentRow.value[props.rowKey]}`
      await request.put(url, body)
      ElMessage.success('保存成功')
    } else {
      if (props.buildCreateBody) body = props.buildCreateBody(body)
      const url = typeof props.createApi === 'string' && props.createApi ? props.createApi : props.api
      await request.post(url, body)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    await load(editing.value ? undefined : 1)
  } catch {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

async function runAction(a, row, idx) {
  try {
    if (a.confirm) {
      await ElMessageBox.confirm(typeof a.confirm === 'string' ? a.confirm : `确认${a.label}？`, a.label, { type: 'warning' })
    }
    if (a.handler) {
      await a.handler(row, load)
      return
    }
    actionLoading.value = row[props.rowKey] + '-' + idx
    const req = typeof a.request === 'function' ? a.request(row) : a.request
    if (req && req.method) {
      await request({ method: req.method, url: req.url.replace('{id}', row[props.rowKey]), data: req.data || (req.method.toLowerCase() === 'post' ? {} : undefined) })
    }
    ElMessage.success(a.successMessage || `${a.label}成功`)
    await load()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') { /* 请求错误已由拦截器展示 */ }
  } finally {
    actionLoading.value = ''
  }
}

async function removeRow(row) {
  try {
    await ElMessageBox.confirm('删除后不可恢复，确认删除该记录？', '删除确认', { type: 'warning' })
    await request.delete(props.deleteApi.replace('{id}', row[props.rowKey]))
    ElMessage.success('删除成功')
    await load()
  } catch (e) {
    // 取消或请求失败
  }
}

async function loadOptions() {
  if (props.formFields.some((f) => f.optionsSource === 'patients')) {
    try {
      const data = await request.get('/patients', { params: { pageNum: 1, pageSize: 100 }, silent: true })
      patients.value = normalizeList(data).records
    } catch { /* 忽略选项加载失败 */ }
  }
  if (props.formFields.some((f) => f.optionsSource === 'scales')) {
    try {
      const data = await request.get('/scale/scales', { params: { pageNum: 1, pageSize: 100 }, silent: true })
      scales.value = normalizeList(data).records
    } catch { /* 忽略 */ }
  }
}

onMounted(async () => {
  await loadOptions()
  if (props.autoLoad) load()
})

defineExpose({ reload: load, openCreate, openEdit, rows, selection })
</script>

<style scoped>
.crud-body { padding: 18px 20px 16px; }
.pager { display: flex; justify-content: flex-end; margin-top: 16px; }
.action-cell { display: flex; flex-wrap: wrap; gap: 2px 4px; align-items: center; }
.action-cell :deep(.el-button + .el-button) { margin-left: 0; }
.form-grid { display: grid; grid-template-columns: 1fr 1fr; column-gap: 18px; }
.form-grid .span-2 { grid-column: 1 / -1; }
.form-grid :deep(.el-form-item) { margin-bottom: 16px; }
@media (max-width: 720px) { .form-grid { grid-template-columns: 1fr; } }
</style>