<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">公益活动</h2>
        <p class="page-desc">发布科室造口健康公益活动，患者端可查看并报名；名额采用条件更新防超卖，取消活动会同步通知报名患者。</p>
      </div>
      <el-button type="primary" @click="openEdit()">新建活动</el-button>
    </div>
    <div class="page-card block">
      <div class="toolbar">
        <el-input v-model.trim="query.keyword" placeholder="标题 / 地点" clearable style="width:200px" @keyup.enter="load(1)" @clear="load(1)" />
        <el-select v-model="query.status" placeholder="状态" clearable style="width:130px" @change="load(1)">
          <el-option label="草稿" value="DRAFT" /><el-option label="已发布" value="PUBLISHED" /><el-option label="已取消" value="CANCELLED" />
        </el-select>
        <el-button type="primary" plain @click="load(1)">查询</el-button>
        <div class="spacer"></div>
        <el-button @click="load()">刷新</el-button>
      </div>
      <el-table :data="rows" v-loading="loading" stripe border>
        <el-table-column prop="id" label="ID" width="65" />
        <el-table-column prop="title" label="活动标题" min-width="190" />
        <el-table-column prop="activityTime" label="活动时间" width="160"><template #default="{ row }">{{ fmt(row.activityTime) }}</template></el-table-column>
        <el-table-column prop="location" label="地点" min-width="160" show-overflow-tooltip />
        <el-table-column prop="quota" label="名额" width="75" />
        <el-table-column prop="enrolledCount" label="已报名" width="80" />
        <el-table-column prop="remainingQuota" label="剩余" width="75" />
        <el-table-column prop="status" label="状态" width="95">
          <template #default="{ row }"><el-tag :type="{ DRAFT: 'info', PUBLISHED: 'success', CANCELLED: 'danger' }[row.status] || 'info'" size="small">{{ statusMap[row.status] || row.status }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="intro" label="简介" min-width="200" show-overflow-tooltip />
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'DRAFT'" link type="success" @click="publish(row)">发布</el-button>
            <el-button link type="primary" @click="openRegs(row)">报名名单</el-button>
            <el-button v-if="row.status !== 'CANCELLED'" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="['DRAFT','PUBLISHED'].includes(row.status)" link type="danger" @click="cancel(row)">取消</el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-hint">暂无公益活动</div></template>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" :total="total" @size-change="load(1)" @current-change="load()" />
      </div>
    </div>

    <el-dialog v-model="editDialog" :title="editing ? '编辑活动' : '新建活动'" width="620px">
      <el-form :model="form" label-width="96px">
        <el-form-item label="活动标题" required><el-input v-model.trim="form.title" /></el-form-item>
        <el-form-item label="活动时间" required><el-date-picker v-model="form.activityTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" /></el-form-item>
        <el-form-item label="活动地点" required><el-input v-model.trim="form.location" /></el-form-item>
        <el-form-item label="活动名额" required><el-input-number v-model="form.quota" :min="1" :max="1000" style="width:100%" /></el-form-item>
        <el-form-item label="活动简介"><el-input v-model="form.intro" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="状态"><el-select v-model="form.status" style="width:100%"><el-option label="草稿" value="DRAFT" /><el-option label="已发布" value="PUBLISHED" /></el-select></el-form-item>
      </el-form>
      <template #footer><el-button @click="editDialog = false">取消</el-button><el-button type="primary" :loading="saving" @click="save">保存</el-button></template>
    </el-dialog>

    <el-dialog v-model="regsDialog" :title="`报名名单 · ${current?.title || ''}`" width="680px">
      <el-table :data="regs" border size="small" v-loading="regsLoading">
        <el-table-column prop="id" label="ID" width="65" />
        <el-table-column prop="applicantName" label="姓名" width="110" />
        <el-table-column prop="phoneMasked" label="手机号" width="125" />
        <el-table-column prop="submittedAt" label="报名时间" width="160"><template #default="{ row }">{{ fmt(row.submittedAt) }}</template></el-table-column>
        <el-table-column prop="status" label="状态" width="100"><template #default="{ row }">{{ { REGISTERED: '已报名', CANCELLED: '已取消', WAITLIST: '候补' }[row.status] || row.status }}</template></el-table-column>
        <el-table-column prop="cancelReason" label="取消原因" min-width="140" />
        <template #empty><div class="empty-hint">暂无报名人员</div></template>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '../../utils/request'

const statusMap = { DRAFT: '草稿', PUBLISHED: '已发布', CANCELLED: '已取消' }
function fmt(v) { return v ? String(v).replace('T', ' ').slice(0, 16) : '—' }
const loading = ref(false), saving = ref(false), rows = ref([]), total = ref(0)
const query = reactive({ pageNum: 1, pageSize: 10, keyword: '', status: '' })
const editDialog = ref(false), editing = ref(false), current = ref(null)
const form = reactive({ id: null, title: '', activityTime: '', location: '', quota: 20, intro: '', status: 'DRAFT' })
const regsDialog = ref(false), regsLoading = ref(false), regs = ref([])

async function load(page) {
  if (page) query.pageNum = page
  loading.value = true
  try {
    const params = {}
    Object.entries(query).forEach(([k, v]) => { if (v !== '' && v != null) params[k] = v })
    const data = await request.get('/act/activities', { params })
    rows.value = data.records || []
    total.value = Number(data.total || 0)
  } catch { /* ignore */ } finally { loading.value = false }
}
function openEdit(row) {
  editing.value = Boolean(row)
  Object.assign(form, row ? {
    id: row.id, title: row.title, activityTime: String(row.activityTime || '').replace('T', ' ').slice(0, 19),
    location: row.location, quota: Number(row.quota || 20), intro: row.intro || '', status: row.status === 'PUBLISHED' ? 'PUBLISHED' : 'DRAFT'
  } : { id: null, title: '', activityTime: '', location: '重医附一院门诊大厅健康宣教室', quota: 20, intro: '', status: 'DRAFT' })
  editDialog.value = true
}
async function save() {
  if (!form.title || !form.activityTime || !form.location) return ElMessage.warning('请填写标题、时间、地点')
  saving.value = true
  try {
    if (editing.value) await request.put(`/act/activities/${form.id}`, { ...form })
    else await request.post('/act/activities', { ...form })
    ElMessage.success(editing.value ? '活动已更新' : '活动已创建')
    editDialog.value = false
    await load()
  } catch { /* ignore */ } finally { saving.value = false }
}
async function publish(row) {
  try {
    await ElMessageBox.confirm(`确认发布活动「${row.title}」？发布后将通知全科患者。`, '发布活动', { type: 'warning' })
    await request.post(`/act/activities/${row.id}/publish`, { status: 'PUBLISHED' })
    ElMessage.success('活动已发布')
    await load()
  } catch { /* ignore */ }
}
async function cancel(row) {
  try {
    const { value } = await ElMessageBox.prompt('请填写取消原因，取消后将通知已报名患者。', '取消活动', { inputPattern: /\S+/, inputErrorMessage: '取消原因不能为空' })
    await request.post(`/act/activities/${row.id}/cancel`, { reason: value })
    ElMessage.success('活动已取消')
    await load()
  } catch { /* ignore */ }
}
async function openRegs(row) {
  current.value = row
  regsDialog.value = true
  regsLoading.value = true
  regs.value = []
  try {
    const data = await request.get(`/act/activities/${row.id}/registrations`)
    regs.value = Array.isArray(data) ? data : data?.records || []
  } catch { /* ignore */ } finally { regsLoading.value = false }
}
onMounted(() => load())
</script>

<style scoped>
.block { padding: 18px 20px; }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>