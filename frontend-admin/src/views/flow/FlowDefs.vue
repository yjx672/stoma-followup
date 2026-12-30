<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">审批流配置</h2>
        <p class="page-desc">定义计划超限调整、患者注销等业务的审批节点；修改后需“确认生效”，否则对应流程无法发起。</p>
      </div>
      <el-button type="primary" @click="openEdit()">新建审批流</el-button>
    </div>
    <div class="page-card block">
      <el-table :data="rows" v-loading="loading" stripe border>
        <el-table-column prop="id" label="ID" width="65" />
        <el-table-column prop="flowCode" label="流程编码" width="180" />
        <el-table-column prop="flowName" label="流程名称" min-width="180" />
        <el-table-column label="审批节点" min-width="280">
          <template #default="{ row }">
            <div class="node-list">
              <span class="node-chip" v-for="n in (row.nodes || [])" :key="n.id">{{ n.nodeOrder }}. {{ n.nodeName }}（{{ roleLabel(n.approverRole) }}）</span>
              <span v-if="!(row.nodes || []).length" class="muted">无节点</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="enabled" label="启用" width="75"><template #default="{ row }"><el-tag :type="row.enabled === 1 ? 'success' : 'info'" size="small">{{ row.enabled === 1 ? '是' : '否' }}</el-tag></template></el-table-column>
        <el-table-column prop="configStatus" label="配置状态" width="125"><template #default="{ row }"><el-tag :type="row.configStatus === 'CONFIRMED' ? 'success' : 'warning'" size="small">{{ configLabel(row.configStatus) }}</el-tag></template></el-table-column>
        <el-table-column prop="version" label="版本" width="65" />
        <el-table-column prop="effectiveDate" label="生效日期" width="108" />
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="row.configStatus !== 'CONFIRMED'" link type="success" @click="confirmFlow(row)">确认生效</el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-hint">暂无审批流</div></template>
      </el-table>
    </div>

    <el-dialog v-model="dialog" :title="editing ? '编辑审批流' : '新建审批流'" width="680px">
      <el-form :model="form" label-width="96px">
        <el-form-item label="流程编码" required><el-input v-model.trim="form.flowCode" :disabled="editing" placeholder="如 PLAN_ADJUST_OVER" /></el-form-item>
        <el-form-item label="流程名称" required><el-input v-model.trim="form.flowName" placeholder="如 计划调整超限审批" /></el-form-item>
        <el-form-item label="启用"><el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" /></el-form-item>
        <el-form-item label="审批节点" required>
          <div class="node-editor">
            <div class="node-row" v-for="(n, i) in form.nodes" :key="i">
              <span class="node-idx">{{ i + 1 }}</span>
              <el-input v-model.trim="n.nodeName" placeholder="节点名称" style="width:150px" />
              <el-select v-model="n.approverRole" style="width:130px"><el-option label="科室负责人" value="DEPT_ADMIN" /><el-option label="医护" value="MEDICAL" /></el-select>
              <el-select v-model="n.actionType" style="width:130px"><el-option label="审批" value="APPROVE" /><el-option label="执行匿名化" value="EXECUTE_ANONYMIZE" /></el-select>
              <el-button link type="danger" :disabled="form.nodes.length <= 1" @click="form.nodes.splice(i, 1)">删除</el-button>
            </div>
            <el-button size="small" @click="addNode">+ 添加节点</el-button>
          </div>
        </el-form-item>
      </el-form>
      <template #footer><el-button @click="dialog = false">取消</el-button><el-button type="primary" :loading="saving" @click="save">保存</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '../../utils/request'

function roleLabel(v) { return { DEPT_ADMIN: '科室负责人', MEDICAL: '医护' }[v] || v }
function configLabel(v) { return { CONFIRMED: '已确认生效', PENDING_CONFIRM: '待确认', DRAFT: '草稿' }[v] || v }
const loading = ref(false), saving = ref(false), rows = ref([]), dialog = ref(false), editing = ref(false)
const form = reactive({ id: null, flowCode: '', flowName: '', enabled: 1, nodes: [] })
function addNode() { form.nodes.push({ nodeName: '科室负责人审批', approverRole: 'DEPT_ADMIN', actionType: 'APPROVE' }) }

async function load() {
  loading.value = true
  try {
    const data = await request.get('/flow/defs')
    rows.value = Array.isArray(data) ? data : data?.records || []
  } catch { /* ignore */ } finally { loading.value = false }
}
function openEdit(row) {
  editing.value = Boolean(row)
  if (row) {
    Object.assign(form, {
      id: row.id, flowCode: row.flowCode, flowName: row.flowName, enabled: Number(row.enabled ?? 1),
      nodes: (row.nodes || []).map((n) => ({ nodeName: n.nodeName, approverRole: n.approverRole, actionType: n.actionType || 'APPROVE' }))
    })
  } else {
    Object.assign(form, { id: null, flowCode: '', flowName: '', enabled: 1, nodes: [{ nodeName: '科室负责人审批', approverRole: 'DEPT_ADMIN', actionType: 'APPROVE' }] })
  }
  if (!form.nodes.length) addNode()
  dialog.value = true
}
async function save() {
  if (!editing.value && !form.flowCode) return ElMessage.warning('请填写流程编码')
  if (!form.flowName) return ElMessage.warning('请填写流程名称')
  if (!form.nodes.length) return ElMessage.warning('至少需要一个审批节点')
  saving.value = true
  try {
    const body = { flowCode: form.flowCode, flowName: form.flowName, enabled: form.enabled, nodes: form.nodes.map((n, i) => ({ ...n, nodeOrder: i + 1, nodeCode: 'NODE_' + (i + 1) })) }
    if (editing.value) await request.put(`/flow/defs/${form.id}`, body)
    else await request.post('/flow/defs', body)
    ElMessage.success(editing.value ? '审批流已更新，需重新确认生效' : '审批流已创建')
    dialog.value = false
    await load()
  } catch { /* ignore */ } finally { saving.value = false }
}
async function confirmFlow(row) {
  try {
    await ElMessageBox.confirm(`确认审批流「${row.flowName}」配置无误并生效？`, '确认生效', { type: 'warning' })
    await request.post(`/flow/defs/${row.id}/confirm`)
    ElMessage.success('审批流已确认生效')
    await load()
  } catch { /* ignore */ }
}
onMounted(load)
</script>

<style scoped>
.block { padding: 18px 20px; }
.node-list { display: flex; flex-wrap: wrap; gap: 6px; }
.node-chip { background: #eef4fc; color: #2a5a9a; border-radius: 6px; padding: 2px 8px; font-size: 12px; }
.node-editor { width: 100%; }
.node-row { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.node-idx { width: 22px; height: 22px; line-height: 22px; text-align: center; border-radius: 50%; background: #e8f2ff; color: #1677ff; font-size: 12px; font-weight: 700; flex: none; }
</style>