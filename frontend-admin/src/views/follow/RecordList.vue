<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">随访记录</h2>
        <p class="page-desc">查看全部随访问卷提交记录、计分结果、风险等级与补录说明。</p>
      </div>
    </div>
    <div class="page-card block">
      <div class="toolbar">
        <el-input v-model.trim="query.patientName" placeholder="患者姓名" clearable style="width:180px" @keyup.enter="load(1)" @clear="load(1)" />
        <el-select v-model="query.timepointCode" placeholder="时点" clearable style="width:120px" @change="load(1)">
          <el-option v-for="tp in ['D0','D7','D30','D90','D180']" :key="tp" :label="tp" :value="tp" />
        </el-select>
        <el-select v-model="query.timelinessStatus" placeholder="及时性" clearable style="width:130px" @change="load(1)">
          <el-option label="按期" value="ONTIME" /><el-option label="延迟" value="DELAYED" /><el-option label="逾期" value="OVERDUE" />
        </el-select>
        <el-select v-model="query.isSupplement" placeholder="是否补录" clearable style="width:130px" @change="load(1)">
          <el-option label="正常提交" value="false" /><el-option label="补录" value="true" />
        </el-select>
        <el-button type="primary" plain @click="load(1)">查询</el-button>
        <div class="spacer"></div>
        <el-button @click="load()">刷新</el-button>
      </div>
      <el-table :data="rows" v-loading="loading" stripe border>
        <el-table-column prop="id" label="记录ID" width="80" />
        <el-table-column prop="patientName" label="患者" width="105" />
        <el-table-column prop="timepointName" label="时点" width="105" />
        <el-table-column prop="scaleName" label="量表" min-width="140" />
        <el-table-column prop="planDate" label="计划日期" width="108" />
        <el-table-column prop="totalScore" label="总分" width="70" />
        <el-table-column prop="riskLevel" label="风险等级" width="105">
          <template #default="{ row }"><el-tag :type="['GOOD','NORMAL'].includes(row.riskLevel) ? 'success' : 'danger'" size="small">{{ riskLabel(row.riskLevel) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="timelinessStatus" label="及时性" width="95">
          <template #default="{ row }"><el-tag :type="timelinessType(row.timelinessStatus)" size="small">{{ timelinessMap[row.timelinessStatus] || row.timelinessStatus || '—' }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="isSupplement" label="补录" width="80"><template #default="{ row }">{{ row.isSupplement === 1 ? '是' : '否' }}</template></el-table-column>
        <el-table-column prop="submitRole" label="提交方" width="90"><template #default="{ row }">{{ row.submitRole === 'PATIENT' ? '患者' : '医护' }}</template></el-table-column>
        <el-table-column prop="submitTime" label="提交时间" width="160"><template #default="{ row }">{{ fmt(row.submitTime) }}</template></el-table-column>
        <el-table-column label="操作" width="80" fixed="right"><template #default="{ row }"><el-button link type="primary" @click="openDetail(row)">详情</el-button></template></el-table-column>
        <template #empty><div class="empty-hint">暂无随访记录</div></template>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" :total="total" @size-change="load(1)" @current-change="load()" />
      </div>
    </div>

    <el-drawer v-model="drawer" title="随访记录详情" size="640px">
      <div v-loading="detailLoading" v-if="detail">
        <div class="kv-grid detail-kv">
          <div class="kv-item"><span class="k">患者</span>{{ detail.patientName }}（{{ detail.phoneMasked }}）</div>
          <div class="kv-item"><span class="k">时点</span>{{ detail.timepointName }}（{{ detail.timepointCode }}）</div>
          <div class="kv-item"><span class="k">量表</span>{{ detail.scaleName }}（v{{ detail.scaleVersion }}）</div>
          <div class="kv-item"><span class="k">总分</span><strong>{{ detail.totalScore }}</strong></div>
          <div class="kv-item"><span class="k">风险等级</span><el-tag :type="['GOOD','NORMAL'].includes(detail.riskLevel) ? 'success' : 'danger'" size="small">{{ riskLabel(detail.riskLevel) }}</el-tag></div>
          <div class="kv-item"><span class="k">及时性</span>{{ timelinessMap[detail.timelinessStatus] || detail.timelinessStatus || '—' }}</div>
          <div class="kv-item"><span class="k">提交方</span>{{ detail.submitRole === 'PATIENT' ? '患者自填' : '医护代录/补录' }}（{{ detail.submitUserName || '—' }}）</div>
          <div class="kv-item"><span class="k">提交时间</span>{{ fmt(detail.submitTime) }}</div>
          <div class="kv-item"><span class="k">计划日期</span>{{ detail.planDate }}（原 {{ detail.originPlanDate }}）</div>
          <div class="kv-item"><span class="k">建议人工</span>{{ detail.suggestHuman === 1 ? '是' : '否' }}</div>
        </div>
        <div class="block-title">健康提示</div>
        <p class="pre-line tip-box">{{ detail.tipTextSnap || '—' }}</p>
        <template v-if="detail.isSupplement === 1">
          <div class="block-title">补录原因</div>
          <p class="tip-box">{{ detail.supplementReason || '—' }}</p>
        </template>
        <template v-if="detail.staffNote">
          <div class="block-title">医护备注</div>
          <p class="tip-box">{{ detail.staffNote }}</p>
        </template>
        <div class="block-title">作答明细</div>
        <el-table :data="detail.answers || []" border size="small">
          <el-table-column prop="itemNo" label="题号" width="60" />
          <el-table-column prop="questionText" label="题目" min-width="180" />
          <el-table-column prop="optionTextSnap" label="选择/作答" min-width="140">
            <template #default="{ row }">{{ row.optionTextSnap || row.textAnswer || '—' }}</template>
          </el-table-column>
          <el-table-column prop="score" label="得分" width="65" />
        </el-table>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import request from '../../utils/request'

const timelinessMap = { ONTIME: '按期', DELAYED: '延迟', OVERDUE: '逾期' }
function riskLabel(v) { return { GOOD: '良好', NORMAL: '一般', ATTENTION: '需关注', HIGH: '高风险' }[v] || v || '—' }
function timelinessType(v) { return { ONTIME: 'success', DELAYED: 'warning', OVERDUE: 'danger' }[v] || 'info' }
function fmt(v) { return v ? String(v).replace('T', ' ').slice(0, 16) : '—' }

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const query = reactive({ pageNum: 1, pageSize: 10, patientName: '', timepointCode: '', timelinessStatus: '', isSupplement: '' })
const drawer = ref(false)
const detailLoading = ref(false)
const detail = ref(null)

async function load(page) {
  if (page) query.pageNum = page
  loading.value = true
  try {
    const params = {}
    Object.entries(query).forEach(([k, v]) => { if (v !== '' && v !== null && v !== undefined) params[k] = v })
    const data = await request.get('/follow/records', { params })
    rows.value = data.records || []
    total.value = Number(data.total || 0)
  } catch { /* ignore */ } finally { loading.value = false }
}

async function openDetail(row) {
  drawer.value = true
  detailLoading.value = true
  detail.value = null
  try {
    detail.value = await request.get(`/follow/records/${row.id}`)
  } catch { drawer.value = false } finally { detailLoading.value = false }
}

onMounted(() => load())
</script>

<style scoped>
.block { padding: 18px 20px; }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
.detail-kv { background: #f8fafd; border-radius: 10px; padding: 14px; margin-bottom: 14px; }
.block-title { font-weight: 700; color: #111827; margin: 14px 0 6px; }
.tip-box { margin: 0; background: #f7f9fc; border-radius: 8px; padding: 10px 12px; color: #374151; font-size: 13px; line-height: 1.7; }
</style>