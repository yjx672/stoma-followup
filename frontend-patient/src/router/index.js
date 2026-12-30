import { createRouter, createWebHashHistory } from 'vue-router'
import { usePatientAuthStore } from '../stores/patientAuth'

const routes = [
  { path: '/', redirect: '/home' },
  { path: '/bind', name: 'bind', component: () => import('../views/bind/BindView.vue'), meta: { public: true, title: '扫码绑定' } },
  { path: '/home', name: 'home', component: () => import('../views/home/HomeView.vue'), meta: { tab: true, title: '首页' } },
  { path: '/plan', name: 'plan', component: () => import('../views/plan/PlanView.vue'), meta: { tab: true, title: '随访计划' } },
  { path: '/follow/:planId', name: 'follow', component: () => import('../views/follow/FollowView.vue'), meta: { title: '随访问卷' } },
  { path: '/result/:recordId', name: 'result', component: () => import('../views/follow/ResultView.vue'), meta: { title: '随访结果' } },
  { path: '/edu', name: 'edu', component: () => import('../views/edu/EduListView.vue'), meta: { title: '健康宣教' } },
  { path: '/edu/:id', name: 'eduDetail', component: () => import('../views/edu/EduDetailView.vue'), meta: { title: '宣教详情' } },
  { path: '/consult', name: 'consult', component: () => import('../views/consult/ConsultView.vue'), meta: { tab: true, title: '咨询' } },
  { path: '/activity', name: 'activity', component: () => import('../views/activity/ActivityView.vue'), meta: { title: '公益活动' } },
  { path: '/survey', name: 'survey', component: () => import('../views/survey/SurveyView.vue'), meta: { title: '满意度调查' } },
  { path: '/report', name: 'report', component: () => import('../views/report/ReportListView.vue'), meta: { title: '康复报告' } },
  { path: '/report/:id', name: 'reportDetail', component: () => import('../views/report/ReportDetailView.vue'), meta: { title: '报告详情' } },
  { path: '/messages', name: 'messages', component: () => import('../views/message/MessageView.vue'), meta: { title: '站内消息' } },
  { path: '/mine', name: 'mine', component: () => import('../views/mine/MineView.vue'), meta: { tab: true, title: '我的' } },
  { path: '/:pathMatch(.*)*', redirect: '/home' }
]

const router = createRouter({ history: createWebHashHistory(), routes })

router.beforeEach(async (to) => {
  const store = usePatientAuthStore()
  document.title = `${to.meta?.title || '随访服务'} - 造口术后随访`
  if (to.meta?.public) {
    if (store.jwt) return { name: 'home' }
    return true
  }
  if (store.jwt) return true
  // JWT 过期或首次进入：用本机设备令牌静默自动登录
  if (store.deviceToken) {
    try {
      await store.autoLogin()
      return true
    } catch {
      store.clearSession()
      return { name: 'bind' }
    }
  }
  return { name: 'bind' }
})

export default router