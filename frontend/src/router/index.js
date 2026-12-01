import { createRouter, createWebHistory } from 'vue-router'
import { getToken } from '@/utils/token'
import { useUserStore } from '@/stores/user'

const ALL = ['ATHLETE', 'LEADER', 'ADMIN']

/**
 * 18 页面路由。meta.public 的登录页走独立布局；
 * meta.roles 声明可见角色，守卫统一拦截（真实权限仍以后端为准）。
 */
const routes = [
  { path: '/', redirect: '/home' },
  {
    path: '/login',
    name: 'LoginView',
    component: () => import('@/views/login/LoginView.vue'),
    meta: { public: true, title: '登录' },
  },
  {
    path: '/home',
    name: 'HomeView',
    component: () => import('@/views/home/HomeView.vue'),
    meta: { roles: ALL, title: '赛事首页' },
  },
  {
    path: '/events',
    name: 'EventListView',
    component: () => import('@/views/event/EventListView.vue'),
    meta: { roles: ['ATHLETE'], title: '项目列表' },
  },
  {
    path: '/events/:id',
    name: 'EventDetailView',
    component: () => import('@/views/event/EventDetailView.vue'),
    meta: { roles: ['ATHLETE'], title: '项目详情', activeMenu: '/events' },
  },
  {
    path: '/my-registrations',
    name: 'MyRegistrationsView',
    component: () => import('@/views/registration/MyRegistrationsView.vue'),
    meta: { roles: ['ATHLETE'], title: '我的报名' },
  },
  {
    path: '/schedule',
    name: 'ScheduleView',
    component: () => import('@/views/schedule/ScheduleView.vue'),
    meta: { roles: ALL, title: '赛程查询' },
  },
  {
    path: '/results',
    name: 'ResultsView',
    component: () => import('@/views/result/ResultsView.vue'),
    meta: { roles: ALL, title: '成绩与积分' },
  },
  {
    path: '/profile',
    name: 'ProfileView',
    component: () => import('@/views/profile/ProfileView.vue'),
    meta: { roles: ALL, title: '个人中心' },
  },
  {
    path: '/leader/review',
    name: 'LeaderReviewView',
    component: () => import('@/views/leader/LeaderReviewView.vue'),
    meta: { roles: ['LEADER'], title: '本院报名审核' },
  },
  {
    path: '/leader/stats',
    name: 'LeaderStatsView',
    component: () => import('@/views/leader/LeaderStatsView.vue'),
    meta: { roles: ['LEADER'], title: '本院统计' },
  },
  {
    path: '/admin/meets',
    name: 'AdminMeetsView',
    component: () => import('@/views/admin/AdminMeetsView.vue'),
    meta: { roles: ['ADMIN'], title: '赛事与项目管理' },
  },
  {
    path: '/admin/venues',
    name: 'AdminVenuesView',
    component: () => import('@/views/admin/AdminVenuesView.vue'),
    meta: { roles: ['ADMIN'], title: '场地与时段' },
  },
  {
    path: '/admin/review',
    name: 'AdminReviewView',
    component: () => import('@/views/admin/AdminReviewView.vue'),
    meta: { roles: ['ADMIN'], title: '报名复核' },
  },
  {
    path: '/admin/schedule',
    name: 'AdminScheduleView',
    component: () => import('@/views/admin/AdminScheduleView.vue'),
    meta: { roles: ['ADMIN'], title: '赛程管理' },
  },
  {
    path: '/admin/results',
    name: 'AdminResultsView',
    component: () => import('@/views/admin/AdminResultsView.vue'),
    meta: { roles: ['ADMIN'], title: '成绩管理' },
  },
  {
    path: '/admin/accounts',
    name: 'AdminAccountsView',
    component: () => import('@/views/admin/AdminAccountsView.vue'),
    meta: { roles: ['ADMIN'], title: '账号与院系' },
  },
  {
    path: '/admin/announcements',
    name: 'AdminAnnouncementsView',
    component: () => import('@/views/admin/AdminAnnouncementsView.vue'),
    meta: { roles: ['ADMIN'], title: '公告与统计' },
  },
  {
    path: '/admin/logs',
    name: 'AdminLogsView',
    component: () => import('@/views/admin/AdminLogsView.vue'),
    meta: { roles: ['ADMIN'], title: '操作日志' },
  },
  { path: '/:pathMatch(.*)*', redirect: '/home' },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  },
})

router.beforeEach(async (to, from, next) => {
  const token = getToken()
  // 登录页：已登录用户直接回首页
  if (to.meta.public) {
    if (to.path === '/login' && token) {
      next('/home')
    } else {
      next()
    }
    return
  }
  // 未登录：跳登录页
  if (!token) {
    next('/login')
    return
  }
  const userStore = useUserStore()
  // 刷新页面后内存态丢失：用 /auth/me 补齐展示态角色
  if (!userStore.user) {
    await userStore.fetchMe(true)
  }
  const roles = to.meta.roles
  if (roles && userStore.role && !roles.includes(userStore.role)) {
    next('/home')
    return
  }
  next()
})

export default router
