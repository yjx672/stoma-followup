<template>
  <div class="page workbench">
    <div class="hero">
      <div>
        <div class="hero-badge">医护工作台</div>
        <h1>您好，{{ auth.user?.displayName || auth.user?.realName || '医护老师' }}</h1>
        <p>今日随访待办已为您整理，优先处理临期、当日及逾期未访患者。</p>
        <div class="hero-actions">
          <el-button type="primary" @click="$router.push('/follow/todos')">查看随访待办</el-button>
          <el-button @click="$router.push('/plan/plans')">生成随访计划</el-button>
          <el-button @click="$router.push('/human/tickets')">人工工单池</el-button>
        </div>
      </div>
      <div class="hero-date">
        <span class="d">{{ dateInfo.day }}</span>
        <span class="m">{{ dateInfo.month }}</span>
        <span class="w">{{ dateInfo.week }}</span>
      </div>
    </div>

    <div class="stats">
      <div class="stat-card" v-for="s in stats" :key="s.key" @click="s.to && $router.push(s.to)">
        <div class="stat-icon" :style="{ background: s.bg, color: s.color }">{{ s.icon }}</div>
        <div class="stat-body">
          <div class="stat-label">{{ s.label }}</div>
          <div class="stat-value">{{ s.value }}<small v-if="s.unit">{{ s.unit }}</small></div>
          <div class="stat-hint">{{ s.hint }}</div>
        </div>
        <div class="stat-arrow" v-if="s.to">→</div>
      </div>
    </div>

    <div class="grid">
      <div class="page-card panel">
        <div class="panel-head">
          <div>
            <h3>今日随访待办</h3>
            <p>按 T-1、当日、逾期优先级排序</p>
          </div>
          <el-button link type="primary" @click="$router.push('/follow/todos')">全部待办 →</el-button>
        </div>
        <el-table :data="todoRows" v-loading="loading" size="small" @row-click="(r) => $router.push('/follow/todos')">
          <el-table-column prop="patientName" label="患者" width="100" />
          <el-table-column prop="timepointName" label="时点" width="90" />
          <el-table-column prop="planDate" label="计划日期" width="105" />
          <el-table-column label="状态" width="95">
            <template #default="{ row }">
              <el-tag v-if="row.isOverdue" type="danger" size="small">已逾期</el-tag>
              <el-tag v-else-if="row.isDueToday" type="warning" size="small">今日随访</el-tag>
              <el-tag v-else-if="row.isTomorrow" type="primary" size="small">明日随访</el-tag>
              <el-tag v-else type="info" size="small">待随访</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="scaleName" label="量表" min-width="130" show-overflow-tooltip />
          <template #empty><div class="empty-hint">暂无待办，所有随访计划均已处理</div></template>
        </el-table>
      </div>

      <div class="right-col">
        <div class="page-card panel">
          <div class="panel-head"><div><h3>科室康复概览</h3><p>来自康复报告统计接口</p></div></div>
          <div class="overview" v-loading="loading">
            <div class="overview-item" v-for="(v, k) in overviewList" :key="k">
              <span>{{ v.label }}</span><strong>{{ v.value }}</strong>
            </div>
          </div>
        </div>
        <div class="page-card panel shortcuts">
          <div class="panel-head"><div><h3>快捷入口</h3></div></div>
          <div class="shortcut-grid">
            <button v-for="q in shortcuts" :key="q.to" @click="$router.push(q.to)"><span>{{ q.icon }}</span>{{ q.label }}</button>
          </div>
        </div>
        <div class="page-card notice">
          <strong>质控提示</strong>
          <p>量表、随访模板、工作时段、审批流与急症词库均需“确认生效”后才用于临床与工单计算；操作过程全程留痕。</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useAuthStore } from '../../stores/auth'
import request from '../../utils/request'

const auth = useAuthStore()
const loading = ref(false)
const todoRows = ref([])
const overview = ref({})
const counts = reactive({ todo: 0, tickets: 0, plans: 0, approvals: 0, reports: 0 })

const dateInfo = computed(() => {
  const d = new Date()
  return {
    day: String(d.getDate()).padStart(2, '0'),
    month: `${d.getFullYear()}年${d.getMonth() + 1}月`,
    week: ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六'][d.getDay()]
  }
})

const stats = computed(() => [
  { key: 'todo', label: '待随访计划', value: counts.todo, unit: '项', hint: '含临期、当日与逾期未访', icon: '访', color: '#1677ff', bg: '#e8f2ff', to: '/follow/todos' },
  { key: 'tickets', label: '人工咨询工单', value: counts.tickets, unit: '单', hint: '共享池待认领及处理中', icon: '工', color: '#0e9f8a', bg: '#e6f7f4', to: '/human/tickets' },
  { key: 'plans', label: '累计随访计划', value: counts.plans, unit: '项', hint: '全科患者 180 天随访计划', icon: '计', color: '#7c3aed', bg: '#f1eafe', to: '/plan/plans' },
  { key: 'approvals', label: '待我审批', value: counts.approvals, unit: '条', hint: '计划调整超限与患者注销申请', icon: '审', color: '#d97706', bg: '#fff4e5', to: '/flow/todos' },
])

const overviewList = computed(() => {
  const o = overview.value || {}
  const keys = [
    ['totalPlans', '计划总数'], ['completedCount', '已完成'], ['ontimeRate', '按期率(%)'],
    ['patients', '管理患者'], ['reportCount', '已生成报告'], ['pendingCount', '待处理']
  ]
  const list = []
  keys.forEach(([k, label]) => { if (o[k] !== undefined && o[k] !== null) list.push({ label, value: o[k] }) })
  if (!list.length) {
    Object.keys(o).slice(0, 6).forEach((k) => {
      const v = o[k]
      if (typeof v !== 'object') list.push({ label: k, value: v })
    })
  }
  return list.length ? list : [{ label: '暂无统计数据', value: '—' }]
})

const shortcuts = [
  { label: '患者档案', icon: '档', to: '/bind/patients' },
  { label: '绑定码', icon: '码', to: '/bind/codes' },
  { label: '随访记录', icon: '录', to: '/follow/records' },
  { label: '康复报告', icon: '报', to: '/report/reports' },
  { label: '健康宣教', icon: '教', to: '/edu/articles' },
  { label: '满意度', icon: '调', to: '/survey/summary' }
]

async function fetchAll() {
  loading.value = true
  const safe = (p) => p.catch(() => null)
  const [todos, tickets, plans, approvals, deptStats] = await Promise.all([
    safe(request.get('/follow/todos', { params: { pageNum: 1, pageSize: 8 }, silent: true })),
    safe(request.get('/human/tickets', { params: { pageNum: 1, pageSize: 1 }, silent: true })),
    safe(request.get('/plan/plans', { params: { pageNum: 1, pageSize: 1 }, silent: true })),
    safe(request.get('/flow/instances/todos', { silent: true })),
    safe(request.get('/report/dept/stats', { silent: true }))
  ])
  if (todos) {
    todoRows.value = todos.records || todos.list || []
    counts.todo = Number(todos.total ?? todoRows.value.length)
  }
  if (tickets) counts.tickets = Number(tickets.total ?? 0)
  if (plans) counts.plans = Number(plans.total ?? 0)
  if (Array.isArray(approvals)) counts.approvals = approvals.length
  else if (approvals && Array.isArray(approvals.records)) counts.approvals = approvals.records.length
  overview.value = deptStats || {}
  loading.value = false
}

onMounted(fetchAll)
</script>

<style scoped>
.hero {
  display: flex; justify-content: space-between; gap: 24px; padding: 26px 28px; border-radius: 18px;
  background: linear-gradient(120deg, #0f3f82 0%, #145fb8 58%, #0e8a94 100%); color: #fff; margin-bottom: 18px;
  box-shadow: 0 10px 26px rgba(18, 84, 160, .22);
}
.hero-badge { display: inline-block; padding: 4px 10px; border-radius: 999px; background: rgba(255,255,255,.14); font-size: 12px; letter-spacing: 1px; margin-bottom: 10px; }
.hero h1 { margin: 0 0 8px; font-size: 25px; }
.hero p { margin: 0 0 18px; color: #cfe3fb; font-size: 13.5px; }
.hero-actions { display: flex; gap: 10px; flex-wrap: wrap; }
.hero-actions :deep(.el-button--primary) { background: #fff; color: #14539c; border-color: #fff; font-weight: 600; }
.hero-actions :deep(.el-button:not(.el-button--primary)) { background: rgba(255,255,255,.12); color: #fff; border-color: rgba(255,255,255,.35); }
.hero-date { display: flex; flex-direction: column; align-items: center; justify-content: center; min-width: 120px; border-left: 1px solid rgba(255,255,255,.2); padding-left: 24px; }
.hero-date .d { font-size: 46px; font-weight: 800; line-height: 1; }
.hero-date .m { font-size: 12.5px; color: #cfe3fb; margin-top: 7px; }
.hero-date .w { font-size: 13px; margin-top: 2px; }
.stats { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 14px; margin-bottom: 18px; }
.stat-card { background: #fff; border: 1px solid #edf1f7; border-radius: 14px; padding: 16px; display: flex; align-items: center; gap: 12px; cursor: pointer; transition: all .16s ease; }
.stat-card:hover { transform: translateY(-2px); box-shadow: 0 8px 20px rgba(15, 23, 42, .07); border-color: #d6e4fb; }
.stat-icon { width: 44px; height: 44px; border-radius: 12px; display: flex; align-items: center; justify-content: center; font-weight: 700; font-size: 17px; flex-shrink: 0; }
.stat-body { flex: 1; min-width: 0; }
.stat-label { color: #6b7280; font-size: 12.5px; }
.stat-value { font-size: 24px; font-weight: 800; color: #111827; line-height: 1.25; }
.stat-value small { font-size: 12px; font-weight: 400; color: #6b7280; margin-left: 3px; }
.stat-hint { color: #9aa3b2; font-size: 11.5px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.stat-arrow { color: #9ca3af; font-size: 16px; }
.grid { display: grid; grid-template-columns: minmax(0, 1.55fr) minmax(300px, .8fr); gap: 16px; align-items: start; }
.panel { padding: 16px 18px; }
.panel-head { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 10px; }
.panel-head h3 { margin: 0 0 3px; font-size: 15px; color: #111827; }
.panel-head p { margin: 0; color: #8a94a6; font-size: 12px; }
.right-col { display: flex; flex-direction: column; gap: 16px; }
.overview { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
.overview-item { background: #f7f9fc; border-radius: 10px; padding: 10px 12px; display: flex; flex-direction: column; gap: 4px; }
.overview-item span { font-size: 12px; color: #6b7280; }
.overview-item strong { font-size: 18px; color: #14539c; }
.shortcut-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; }
.shortcut-grid button { border: 1px solid #e8eef6; background: #fafcff; border-radius: 10px; padding: 11px 6px; display: flex; flex-direction: column; align-items: center; gap: 6px; cursor: pointer; color: #374151; font-size: 12.5px; }
.shortcut-grid button span { width: 28px; height: 28px; border-radius: 8px; background: #e8f2ff; color: #1677ff; display: flex; align-items: center; justify-content: center; font-weight: 700; }
.shortcut-grid button:hover { border-color: #1677ff; color: #1677ff; background: #f2f8ff; }
.notice { padding: 14px 16px; background: #fff9ee; border: 1px solid #f7e2b8; color: #8a5a12; font-size: 12.5px; line-height: 1.7; }
.notice strong { display: block; margin-bottom: 3px; color: #9a5b00; }
.notice p { margin: 0; }
@media (max-width: 1100px) { .stats { grid-template-columns: 1fr 1fr; } .grid { grid-template-columns: 1fr; } }
@media (max-width: 640px) { .hero-date { display: none; } .stats { grid-template-columns: 1fr; } }
</style>