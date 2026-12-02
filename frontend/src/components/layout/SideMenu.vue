<template>
  <aside class="side-menu" :class="{ collapsed }">
    <!-- 品牌区 -->
    <div class="brand">
      <img v-if="collapsed" class="brand-logo" src="/logo-mark.svg" alt="跃赛" />
      <template v-else>
        <img class="brand-mark" src="/logo-mark.svg" alt="" aria-hidden="true" />
        <div class="brand-text">
          <div class="brand-name">跃赛</div>
          <div class="brand-sub">赛事管理平台</div>
        </div>
      </template>
    </div>

    <el-scrollbar class="menu-scroll">
      <div v-for="group in menuGroups" :key="group.title" class="menu-group">
        <!-- 可点击的分组标题（带展开/收起箭头，默认全展开） -->
        <button type="button" :aria-expanded="isOpen(group.title)" :aria-label="group.title" class="group-title" :class="{ 'is-collapsed': collapsed }" @click="onToggleGroup(group.title)">
          <el-icon class="group-arrow">
            <ArrowDown v-if="isOpen(group.title)" />
            <ArrowRight v-else />
          </el-icon>
          <span v-if="!collapsed" class="group-label">{{ group.title }}</span>
        </button>

        <div v-if="isOpen(group.title)" class="group-items">
          <router-link
            v-for="item in group.items"
            :key="item.path"
            :to="item.path"
            @click="closeMobileMenu"
            class="menu-item"
            :class="{ active: isActive(item.path) }"
            :title="collapsed ? item.title : ''"
            :aria-label="item.title"
            :aria-current="isActive(item.path) ? 'page' : undefined"
          >
            <el-icon class="menu-icon"><component :is="item.icon" /></el-icon>
            <span v-if="!collapsed" class="menu-label">{{ item.title }}</span>
          </router-link>
        </div>
      </div>
    </el-scrollbar>

    <!-- 整体折叠开关 -->
    <button type="button" :aria-label="collapsed ? '展开导航' : '收起导航'" :aria-expanded="!collapsed" class="collapse-bar" @click="appStore.toggleSidebar()">
      <el-icon><component :is="collapsed ? 'Expand' : 'Fold'" /></el-icon>
      <span v-if="!collapsed">收起侧栏</span>
    </button>
  </aside>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useAppStore } from '@/stores/app'

const route = useRoute()
const userStore = useUserStore()
const appStore = useAppStore()

const collapsed = computed(() => appStore.sidebarCollapsed)
const role = computed(() => userStore.role)

/** 三角色配置化菜单：语义化独立图标，分组与顺序严格按 PRD 第五章 */
const MENU_CONFIG = {
  ADMIN: [
    {
      title: '通用视图',
      items: [
        { title: '赛事首页', path: '/home', icon: 'HomeFilled' },
        { title: '赛程查询', path: '/schedule', icon: 'Calendar' },
        { title: '成绩与积分', path: '/results', icon: 'Trophy' },
        { title: '个人中心', path: '/profile', icon: 'User' },
      ],
    },
    {
      title: '赛事管理',
      items: [
        { title: '赛事与项目管理', path: '/admin/meets', icon: 'Flag' },
        { title: '场地与时段', path: '/admin/venues', icon: 'Place' },
        { title: '报名复核', path: '/admin/review', icon: 'CircleCheckFilled' },
        { title: '赛程管理', path: '/admin/schedule', icon: 'Grid' },
        { title: '成绩管理', path: '/admin/results', icon: 'Timer' },
        { title: '账号与院系', path: '/admin/accounts', icon: 'OfficeBuilding' },
        { title: '公告与统计', path: '/admin/announcements', icon: 'Bell' },
        { title: '操作日志', path: '/admin/logs', icon: 'Document' },
      ],
    },
  ],
  ATHLETE: [
    {
      title: '赛事浏览',
      items: [
        { title: '赛事首页', path: '/home', icon: 'HomeFilled' },
        { title: '项目列表', path: '/events', icon: 'List' },
        { title: '赛程查询', path: '/schedule', icon: 'Calendar' },
        { title: '成绩与积分', path: '/results', icon: 'Trophy' },
      ],
    },
    {
      title: '报名事务',
      items: [
        { title: '我的报名', path: '/my-registrations', icon: 'Tickets' },
        { title: '个人中心', path: '/profile', icon: 'User' },
      ],
    },
  ],
  LEADER: [
    {
      title: '赛事浏览',
      items: [
        { title: '赛事首页', path: '/home', icon: 'HomeFilled' },
        { title: '赛程查询', path: '/schedule', icon: 'Calendar' },
        { title: '成绩与积分', path: '/results', icon: 'Trophy' },
      ],
    },
    {
      title: '审核事务',
      items: [
        { title: '本院报名审核', path: '/leader/review', icon: 'CircleCheckFilled' },
        { title: '本院统计', path: '/leader/stats', icon: 'Histogram' },
        { title: '个人中心', path: '/profile', icon: 'User' },
      ],
    },
  ],
}

const menuGroups = computed(() => MENU_CONFIG[role.value] || [])

function closeMobileMenu() {
  if (window.matchMedia('(max-width: 768px)').matches && !collapsed.value) appStore.toggleSidebar()
}

function isOpen(title) {
  return appStore.isGroupOpen(role.value, title)
}

function onToggleGroup(title) {
  appStore.toggleGroup(role.value, title)
}

/** 当前路由高亮；项目详情通过 meta.activeMenu 高亮「项目列表」 */
function isActive(path) {
  const activePath = route.meta.activeMenu || route.path
  return activePath === path
}
</script>

<style scoped>
.side-menu { width: var(--sidebar-width); flex: 0 0 var(--sidebar-width); height: 100dvh; background: var(--color-nav); border-right: 1px solid var(--color-divider); display: flex; flex-direction: column; overflow: hidden; transition: width .2s, flex-basis .2s; }
.side-menu.collapsed { width: var(--sidebar-width-collapsed); flex-basis: var(--sidebar-width-collapsed); }
.brand { height: 100px; flex: 0 0 100px; display: flex; align-items: center; gap: 12px; padding: 0 24px; }
.brand-logo { width: 28px; height: 28px; display: block; flex-shrink: 0; }
.brand-mark { width: 36px; height: 36px; display: block; flex-shrink: 0; }
.brand-name { color: var(--color-text-primary); font-size: 20px; font-weight: 650; letter-spacing: 1px; }
.brand-sub { font-size: 11px; color: var(--color-text-muted); margin-top: 5px; }
.brand-text { min-width: 0; white-space: nowrap; }
.collapsed .brand { padding: 0; justify-content: center; }
.menu-scroll { flex: 1; padding: 8px 12px; }
.menu-group { margin-bottom: 28px; }
.group-title { display: flex; align-items: center; gap: 6px; height: 32px; padding: 0 12px; color: var(--color-text-muted); font-size: 11px; cursor: pointer; }
.group-title, .collapse-bar { border: 0; background: transparent; font-family: inherit; width: 100%; }
.group-title.is-collapsed { justify-content: center; padding: 0; }
.group-arrow { font-size: 10px; }
.group-items { display: flex; flex-direction: column; gap: 3px; }
.menu-item { display: flex; align-items: center; gap: 12px; height: 40px; padding: 0 12px; border-radius: 6px; color: var(--color-nav-text); text-decoration: none; font-size: 13px; white-space: nowrap; transition: background .18s, color .18s; }
.menu-item:hover { background: var(--color-divider); }
.menu-item.active { background: var(--color-primary-soft); color: var(--color-accent); font-weight: 600; }
.menu-icon { font-size: 16px; flex: 0 0 16px; }
.menu-label { overflow: hidden; text-overflow: ellipsis; }
.collapsed .menu-item { justify-content: center; padding: 0; }
.collapse-bar { min-height: 52px; display: flex; align-items: center; justify-content: center; gap: 8px; color: var(--color-text-muted); font-size: 12px; cursor: pointer; border-top: 1px solid var(--color-divider); }
.collapse-bar:hover { color: var(--color-text-primary); }
@media(max-width:768px) { .side-menu:not(.collapsed) { position: fixed; inset: 0 auto 0 0; z-index: 2001; box-shadow: 16px 0 60px rgb(0 0 0 / 12%); } }
</style>
