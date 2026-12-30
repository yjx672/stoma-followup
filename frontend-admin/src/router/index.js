import { createRouter, createWebHashHistory } from 'vue-router'

const viewModules = import.meta.glob('../views/**/*.vue')

export const menuRoutes = [
  { path: 'workbench', name: 'Workbench', component: 'workbench/WorkbenchView', title: '待办工作台' },
  { path: 'bind/patients', name: 'PatientList', component: 'bind/PatientList', title: '患者档案' },
  { path: 'bind/codes', name: 'BindCode', component: 'bind/BindCode', title: '绑定码与记录' },
  { path: 'bind/logs', name: 'BindLogs', component: 'bind/BindLogs', title: '绑定留痕' },
  { path: 'med/pre-assessments', name: 'PreAssessment', component: 'med/PreAssessment', title: '访前评估' },
  { path: 'med/surgeries', name: 'SurgeryRecord', component: 'med/SurgeryRecord', title: '手术与造口' },
  { path: 'med/discharge-edu', name: 'DischargeEdu', component: 'med/DischargeEdu', title: '出院宣教' },
  { path: 'scale/scales', name: 'ScaleManage', component: 'scale/ScaleManage', title: '量表配置' },
  { path: 'scale/templates', name: 'TemplateManage', component: 'scale/TemplateManage', title: '随访模板' },
  { path: 'plan/plans', name: 'PlanList', component: 'plan/PlanList', title: '随访计划' },
  { path: 'follow/todos', name: 'FollowTodo', component: 'follow/TodoList', title: '随访执行' },
  { path: 'follow/records', name: 'FollowRecord', component: 'follow/RecordList', title: '随访记录' },
  { path: 'edu/articles', name: 'ArticleManage', component: 'edu/ArticleManage', title: '健康宣教' },
  { path: 'ai/knowledge', name: 'KnowledgeManage', component: 'ai/KnowledgeManage', title: 'AI 知识库' },
  { path: 'ai/prompts', name: 'PromptManage', component: 'ai/PromptManage', title: '提示词模板' },
  { path: 'ai/emergency', name: 'EmergencyKeywords', component: 'ai/EmergencyKeywords', title: '急症词库' },
  { path: 'ai/qa-records', name: 'QaRecords', component: 'ai/QaRecords', title: '问答记录' },
  { path: 'human/tickets', name: 'TicketPool', component: 'human/TicketPool', title: '工单池' },
  { path: 'human/rules', name: 'WorkRules', component: 'human/WorkRules', title: '时效与排班' },
  { path: 'act/activities', name: 'ActivityManage', component: 'act/ActivityManage', title: '公益活动' },
  { path: 'survey/summary', name: 'SurveySummary', component: 'survey/SurveySummary', title: '满意度调查' },
  { path: 'report/reports', name: 'ReportCenter', component: 'report/ReportCenter', title: '康复报告与统计' },
  { path: 'flow/todos', name: 'ApprovalTodos', component: 'flow/ApprovalTodos', title: '审批待办' },
  { path: 'flow/cancellations', name: 'CancellationList', component: 'flow/CancellationList', title: '注销申请' },
  { path: 'flow/defs', name: 'FlowDefs', component: 'flow/FlowDefs', title: '审批流配置' },
  { path: 'adm/users', name: 'UserManage', component: 'adm/UserManage', title: '用户管理' },
  { path: 'adm/roles', name: 'RoleManage', component: 'adm/RoleManage', title: '角色管理' },
  { path: 'adm/menus', name: 'MenuTree', component: 'adm/MenuTree', title: '菜单权限' },
  { path: 'adm/dicts', name: 'DictManage', component: 'adm/DictManage', title: '数据字典' },
  { path: 'adm/logs', name: 'OperLogs', component: 'adm/OperLogs', title: '操作日志' },
  { path: 'org/hospitals', name: 'HospitalManage', component: 'org/HospitalManage', title: '医院管理' },
  { path: 'org/departments', name: 'DepartmentManage', component: 'org/DepartmentManage', title: '科室管理' },
  { path: 'org/staff', name: 'StaffManage', component: 'org/StaffManage', title: '医护档案' }
]

const routes = [
  { path: '/login', name: 'Login', component: () => import('../views/login/LoginView.vue'), meta: { public: true, title: '登录' } },
  {
    path: '/',
    component: () => import('../layout/AdminLayout.vue'),
    redirect: '/workbench',
    children: menuRoutes.map((r) => ({
      path: r.path,
      name: r.name,
      component: viewModules[`../views/${r.component}.vue`],
      meta: { title: r.title }
    }))
  },
  { path: '/:pathMatch(.*)*', redirect: '/workbench' }
]

const router = createRouter({ history: createWebHashHistory(), routes })

router.beforeEach((to) => {
  document.title = `${to.meta?.title || '工作台'} - 造口术后随访系统`
  const token = localStorage.getItem('stoma_admin_token')
  if (!to.meta?.public && !token) return { path: '/login', query: { redirect: to.fullPath } }
  if (to.path === '/login' && token) return '/workbench'
  return true
})

export default router