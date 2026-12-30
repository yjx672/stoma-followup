<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">绑定码与记录</h2>
        <p class="page-desc">为患者生成 6 位绑定码（24 小时有效，错误 5 次锁定），并查看近期绑定留痕。</p>
      </div>
    </div>

    <div class="page-card block">
      <div class="toolbar">
        <el-select v-model="patientId" clearable filterable placeholder="选择患者（可不选，由患者绑定后建档）" style="width: 320px">
          <el-option v-for="p in patients" :key="p.id" :label="`${p.patientName}（#${p.id} ${p.phoneMasked || ''}）`" :value="p.id" />
        </el-select>
        <el-button type="primary" :loading="generating" @click="generate">生成绑定码</el-button>
        <div class="spacer"></div>
        <el-button @click="loadAll">刷新</el-button>
      </div>

      <div v-if="latest" class="latest">
        <div class="latest-info">
          <el-tag type="success" effect="dark">最新绑定码</el-tag>
          <div class="big-code">{{ latest.bindCode }}</div>
          <p class="muted">有效期至 {{ fmt(latest.expireAt) }}；请患者使用预留手机号完成绑定。</p>
          <div class="latest-actions">
            <el-button type="primary" plain @click="copyCode(latest.bindCode)">复制绑定码</el-button>
            <el-button v-if="qrSrc(latest)" @click="qrVisible = true">放大二维码</el-button>
          </div>
        </div>
        <img v-if="qrSrc(latest)" :src="qrSrc(latest)" class="qr" alt="绑定二维码" />
      </div>

      <el-table :data="codes" v-loading="loading" stripe border>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="bindCode" label="绑定码" width="110">
          <template #default="{ row }"><span class="mono strong">{{ row.bindCode }}</span></template>
        </el-table-column>
        <el-table-column prop="patientId" label="指定患者ID" width="105" />
        <el-table-column prop="staffId" label="生成医护ID" width="105" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ACTIVE' ? 'success' : row.status === 'USED' ? 'primary' : 'info'" size="small">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="failCount" label="失败次数" width="90" />
        <el-table-column prop="expireAt" label="过期时间" width="165"><template #default="{ row }">{{ fmt(row.expireAt) }}</template></el-table-column>
        <el-table-column prop="usedAt" label="使用时间" width="165"><template #default="{ row }">{{ fmt(row.usedAt) }}</template></el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="165"><template #default="{ row }">{{ fmt(row.createTime) }}</template></el-table-column>
        <template #empty><div class="empty-hint">暂无绑定码记录</div></template>
      </el-table>
      <div class="pager" v-if="codeTotal > codePageSize">
        <el-pagination v-model:current-page="codePage" :page-size="codePageSize" :total="codeTotal" layout="total, prev, pager, next" @current-change="loadCodes" />
      </div>
    </div>

    <div class="page-card block">
      <div class="section-title">近期绑定留痕</div>
      <el-table :data="logs" v-loading="loading" stripe border size="small">
        <el-table-column prop="patientId" label="患者ID" width="85" />
        <el-table-column prop="actionType" label="动作" width="110" />
        <el-table-column prop="fromStaffId" label="原医护" width="90" />
        <el-table-column prop="toStaffId" label="目标医护" width="95" />
        <el-table-column prop="operatorId" label="操作人" width="90" />
        <el-table-column prop="reason" label="原因" min-width="220" show-overflow-tooltip />
        <el-table-column prop="createTime" label="时间" width="165"><template #default="{ row }">{{ fmt(row.createTime) }}</template></el-table-column>
        <template #empty><div class="empty-hint">暂无绑定留痕</div></template>
      </el-table>
    </div>

    <el-dialog v-model="qrVisible" title="绑定二维码" width="360px" align-center>
      <div class="qr-dialog" v-if="latest">
        <img :src="qrSrc(latest)" alt="绑定二维码" />
        <div class="big-code sm">{{ latest.bindCode }}</div>
        <p class="muted">{{ latest.qrPayload }}</p>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '../../utils/request'

const patients = ref([])
const patientId = ref(null)
const latest = ref(null)
const codes = ref([])
const logs = ref([])
const loading = ref(false)
const generating = ref(false)
const codePage = ref(1)
const codePageSize = 10
const codeTotal = ref(0)
const qrVisible = ref(false)

function qrSrc(row) {
  const b = row?.qrBase64
  if (!b) return ''
  return b.startsWith('data:') ? b : `data:image/png;base64,${b}`
}
function fmt(v) {
  if (!v) return '—'
  return String(v).replace('T', ' ').slice(0, 16)
}
function statusLabel(v) {
  return { ACTIVE: '有效', USED: '已使用', EXPIRED: '已过期', REVOKED: '已锁定/撤销' }[v] || v
}
async function copyCode(code) {
  try { await navigator.clipboard.writeText(code); ElMessage.success('绑定码已复制') } catch { ElMessage.info('绑定码：' + code) }
}

async function loadCodes() {
  const data = await request.get('/bind/codes', { params: { pageNum: codePage.value, pageSize: codePageSize } })
  codes.value = data.records || []
  codeTotal.value = Number(data.total || codes.value.length)
}

async function loadAll() {
  loading.value = true
  try {
    await Promise.all([
      loadCodes(),
      request.get('/bind/logs', { params: { pageNum: 1, pageSize: 10 } }).then((d) => { logs.value = (d.records || d || []).slice ? (d.records || d) : [] }),
      request.get('/patients', { params: { pageNum: 1, pageSize: 100 } }).then((d) => { patients.value = d.records || [] })
    ])
  } catch { /* ignore */ } finally { loading.value = false }
}

async function generate() {
  generating.value = true
  try {
    const body = patientId.value ? { patientId: patientId.value } : {}
    const data = await request.post('/bind/codes', body)
    latest.value = data
    ElMessage.success('绑定码生成成功')
    await loadCodes()
  } catch { /* ignore */ } finally { generating.value = false }
}

onMounted(loadAll)
</script>

<style scoped>
.block { padding: 18px 20px; margin-bottom: 16px; }
.latest { display: flex; align-items: center; justify-content: space-between; gap: 18px; background: linear-gradient(110deg, #f1f8ff, #f2fbf9); border: 1px solid #d8e8f8; border-radius: 14px; padding: 16px 20px; margin-bottom: 16px; }
.latest-info { flex: 1; }
.big-code { font-size: 36px; font-weight: 800; letter-spacing: 8px; color: #14539c; margin: 8px 0 4px; font-family: ui-monospace, Menlo, Consolas, monospace; }
.big-code.sm { font-size: 28px; }
.latest-actions { display: flex; gap: 8px; margin-top: 8px; }
.qr { width: 136px; height: 136px; border-radius: 10px; background: #fff; padding: 6px; border: 1px solid #dbe7f5; }
.qr-dialog { text-align: center; }
.qr-dialog img { width: 230px; height: 230px; border: 1px solid #e5e7eb; border-radius: 12px; padding: 6px; }
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
.section-title { font-weight: 700; color: #111827; margin-bottom: 10px; }
.strong { font-weight: 700; color: #14539c; }
</style>