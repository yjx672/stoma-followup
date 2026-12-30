<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">注销申请</h2>
        <p class="page-desc">患者提交注销申请后由科室负责人审批；审批通过后须由管理员执行数据匿名化（不可恢复操作，执行前请核对）。</p>
      </div>
      <el-button @click="load()">刷新</el-button>
    </div>
    <div class="page-card block">
      <div class="toolbar">
        <el-input v-model.trim="query.keyword" placeholder="患者姓名" clearable style="width:190px" @keyup.enter="load(1)" @clear="load(1)" />
        <el-select v-model="query.status" placeholder="申请状态" clearable style="width:150px" @change="load(1)">
          <el-option label="审批中" value="PENDING" /><el-option label="已通过(待匿名化)" value="APPROVED" /><el-option label="已驳回" value="REJECTED" /><el-option label="已匿名化" value="ANONYMIZED" />
        </el-select>
        <el-button type="primary" plain @click="load(1)">查询</el-button>
      </div>
      <el-table :data="rows" v-loading="loading" stripe border>
        <el-table-column prop="id" label="ID" width="65" />
        <el-table-column prop="patientName" label="患者" width="110" />
        <el-table-column prop="phoneMasked" label="手机号" width="125" />
        <el-table-column prop="reason" label="注销原因" min-width="200" show-overflow-tooltip />
        <el-table-column prop="status" label="申请状态" width="140">
          <template #default="{ row }"><el-tag :type="{ PENDING: 'warning', APPROVED: 'primary', REJECTED: 'danger', ANONYMIZED: 'success' }[row.status] || 'info'" size="small">{{ statusLabel(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="approvalStatus" label="审批实例" width="100"><template #default="{ row }">{{ row.approvalStatus || '—' }}</template></el-table-column>
        <el-table-column prop="approvedAt" label="审批时间" width="160"><template #default="{ row }">{{ fmt(row.approvedAt) }}</template></el-table-column>
        <el-table-column prop="anonymizedAt" label="匿名化时间" width="160"><template #default="{ row }">{{ fmt(row.anonymizedAt) }}</template></el-table-column>
        <el-table-column prop="createTime" label="申请时间" width="160"><template #default="{ row }">{{ fmt(row.createTime) }}</template></el-table-column>
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'APPROVED'" link type="danger" @click="anonymize(row)">执行匿名化</el-button>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <template #empty><div class="empty-hint">暂无注销申请</div></template>
      </el-table>
      <div class="pager"><el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" layout="total, prev, pager, next" :total="total" @current-change="load()" /></div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '../../utils/request'

function fmt(v) { return v ? String(v).replace('T', ' ').slice(0, 16) : '—' }
function statusLabel(v) { return { PENDING: '审批中', APPROVED: '已通过·待匿名化', REJECTED: '已驳回', ANONYMIZED: '已匿名化' }[v] || v }
const loading = ref(false), rows = ref([]), total = ref(0)
const query = reactive({ pageNum: 1, pageSize: 10, keyword: '', status: '' })
async function load(page) {
  if (page) query.pageNum = page
  loading.value = true
  try {
    const params = {}
    Object.entries(query).forEach(([k, v]) => { if (v !== '' && v != null) params[k] = v })
    const data = await request.get('/flow/cancellations', { params })
    rows.value = data.records || []
    total.value = Number(data.total || 0)
  } catch { /* ignore */ } finally { loading.value = false }
}
async function anonymize(row) {
  try {
    await ElMessageBox.confirm(`确认对患者「${row.patientName}」执行数据匿名化？该操作不可恢复：姓名、手机号等身份信息将被清除且账号立即失效。`, '不可恢复操作确认', { type: 'error', confirmButtonText: '确认执行匿名化', cancelButtonText: '取消' })
    await request.post(`/flow/cancellations/${row.id}/execute-anonymize`)
    ElMessage.success('数据匿名化已完成')
    await load()
  } catch { /* ignore */ }
}
onMounted(() => load())
</script>

<style scoped>
.block { padding: 18px 20px; }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>