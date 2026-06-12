import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/LoginView.vue'),
    meta: { title: '登录', requiresAuth: false }
  },
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/DashboardView.vue'),
        meta: { title: '仪表盘', roles: ['admin', 'super_admin'] }
      },
      {
        path: 'users',
        name: 'Users',
        component: () => import('@/views/users/UserListView.vue'),
        meta: { title: '用户管理', roles: ['admin', 'super_admin'] }
      },
      {
        path: 'users/:id',
        name: 'UserDetail',
        component: () => import('@/views/users/UserDetailView.vue'),
        meta: { title: '用户详情', roles: ['admin', 'super_admin'] }
      },
      {
        path: 'merchants',
        name: 'Merchants',
        component: () => import('@/views/merchants/MerchantListView.vue'),
        meta: { title: '商家管理', roles: ['admin', 'super_admin'] }
      },
      {
        path: 'merchants/:id',
        name: 'MerchantDetail',
        component: () => import('@/views/merchants/MerchantDetailView.vue'),
        meta: { title: '商家详情', roles: ['admin', 'super_admin'] }
      },
      {
        path: 'merchants/applications',
        name: 'MerchantApplications',
        component: () => import('@/views/merchants/MerchantApplicationView.vue'),
        meta: { title: '入驻申请审核', roles: ['admin', 'super_admin'] }
      },
      {
        path: 'audit',
        name: 'Audit',
        component: () => import('@/views/audit/AuditView.vue'),
        meta: { title: '商品审核', roles: ['admin', 'super_admin'] }
      },
      {
        path: 'spu-audit',
        name: 'SpuAudit',
        component: () => import('@/views/spu-audit/SpuAuditView.vue'),
        meta: { title: '新机型审核', roles: ['admin', 'super_admin'] }
      },
      {
        path: 'conversations',
        name: 'Conversations',
        component: () => import('@/views/conversations/ConversationListView.vue'),
        meta: { title: '会话复检', roles: ['admin', 'super_admin'] }
      },
      {
        path: 'conversations/:id',
        name: 'ConversationDetail',
        component: () => import('@/views/conversations/ConversationDetailView.vue'),
        meta: { title: '会话详情', roles: ['admin', 'super_admin'] }
      },
      {
        path: 'notifications',
        name: 'Notifications',
        component: () => import('@/views/notifications/NotificationView.vue'),
        meta: { title: '通知中心', roles: ['admin', 'super_admin'] }
      },
      {
        path: 'logs',
        name: 'Logs',
        component: () => import('@/views/logs/LogListView.vue'),
        meta: { title: '操作日志', roles: ['super_admin'] }
      },
      {
        path: 'recheck',
        name: 'Recheck',
        component: () => import('@/views/recheck/RecheckView.vue'),
        meta: { title: '运营复检', roles: ['super_admin'] }
      },
      {
        path: 'admins',
        name: 'Admins',
        component: () => import('@/views/admins/AdminManageView.vue'),
        meta: { title: '管理员管理', roles: ['super_admin'] }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const authStore = useAuthStore()
  if (to.meta.requiresAuth !== false && !authStore.isLoggedIn) {
    return next('/login')
  }
  if (to.path === '/login' && authStore.isLoggedIn) {
    return next('/dashboard')
  }
  next()
})

router.afterEach((to) => {
  document.title = (to.meta.title || '管理后台') + ' - 太和二手手机'
})

export default router
