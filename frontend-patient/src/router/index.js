import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    redirect: '/home'
  },
  {
    path: '/bind',
    name: 'bind',
    component: () => import('../views/bind/BindView.vue')
  },
  {
    path: '/home',
    name: 'home',
    component: () => import('../views/home/HomeView.vue')
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  const token = localStorage.getItem('stoma_patient_token')
  if (to.name !== 'bind' && !token) {
    return { name: 'bind' }
  }
  if (to.name === 'bind' && token) {
    return { name: 'home' }
  }
  return true
})

export default router