import { createRouter, createWebHashHistory } from 'vue-router'
import { tokenStore } from '../api/http'

const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/LoginView.vue'),
      meta: { public: true }
    },
    {
      path: '/',
      component: () => import('../components/AppShell.vue'),
      children: [
        { path: '', redirect: '/dashboard' },
        {
          path: 'dashboard',
          name: 'dashboard',
          component: () => import('../views/DashboardView.vue'),
          meta: { title: '学习看板', kicker: 'Overview' }
        },
        {
          path: 'graph',
          name: 'graph',
          component: () => import('../views/GraphView.vue'),
          meta: { title: '知识图谱', kicker: 'Knowledge Graph' }
        },
        {
          path: 'plan',
          name: 'plan',
          component: () => import('../views/PlanView.vue'),
          meta: { title: '学习路径', kicker: 'AI Roadmap' }
        },
        {
          path: 'diagnose',
          name: 'diagnose',
          component: () => import('../views/DiagnoseView.vue'),
          meta: { title: '错题诊断', kicker: 'Diagnosis' }
        },
        {
          path: 'design',
          name: 'design',
          component: () => import('../views/DesignSpecView.vue'),
          meta: { title: '设计规范', kicker: 'Design System' }
        }
      ]
    },
    { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
  ]
})

router.beforeEach((to) => {
  const logged = Boolean(tokenStore.get())
  if (!to.meta.public && !logged) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.name === 'login' && logged) {
    return { name: 'dashboard' }
  }
  return true
})

export default router
