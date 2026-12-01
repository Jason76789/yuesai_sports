<template>
  <aside class="side-menu" :class="{ collapsed }">
    <!-- 品牌区 -->
    <div class="brand">
      <div class="brand-logo">跃</div>
      <div v-if="!collapsed" class="brand-text">
        <div class="brand-name">跃赛</div>
        <div class="brand-sub">高校田径赛事报名管理系统</div>
      </div>
    </div>

    <el-scrollbar class="menu-scroll">
      <div v-for="group in menuGroups" :key="group.title" class="menu-group">
        <!-- 可点击的分组标题（带展开/收起箭头，默认全展开） -->
        <div class="group-title" :class="{ 'is-collapsed': collapsed }" @click="onToggleGroup(group.title)">
          <el-icon class="group-arrow">
            <ArrowDown v-if="isOpen(group.title)" />
            <ArrowRight v-else />
          </el-icon>
          <span v-if="!collapsed" class="group-label">{{ group.title }}</span>
        </div>

        <div v-if="isOpen(group.title)" class="group-items">
          <router-link
            v-for="item in group.items"
            :key="item.path"
            :to="item.path"
            class="menu-item"
            :class="{ active: isActive(item.path) }"
            :title="collapsed ? item.title : ''"
          >
            <el-icon class="menu-icon"><component :is="item.icon" /></el-icon>
            <span v-if="!collapsed" class="menu-label">{{ item.title }}</span>
          </router-link>
        </div>
      </div>
    </el-scrollbar>

    <!-- 整体折叠开关 -->
    <div class="collapse-bar" @click="appStore.toggleSidebar()">
      <el-icon><component :is="collapsed ? 'Expand' : 'Fold'" /></el-icon>
      <span v-if="!collapsed">收起侧栏</span>
    </div>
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
        { title: '公告与统计', path: '/admin/announcements', icon: 'Megaphone' },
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
        { title: '本院统计', path: '/leader/stats', icon: 'BarChart' },
        { title: '个人中心', path: '/profile', icon: 'User' },
      ],
    },
  ],
}

const menuGroups = computed(() => MENU_CONFIG[role.value] || [])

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
.side-menu {
  width: var(--sidebar-width);
  flex: 0 0 var(--sidebar-width);
  height: 100vh;
  background: var(--color-primary);
  color: #d7e6ea;
  display: flex;
  flex-direction: column;
  transition: width 0.2s ease, flex-basis 0.2s ease;
  overflow: hidden;
}
.side-menu.collapsed {
  width: var(--sidebar-width-collapsed);
  flex-basis: var(--sidebar-width-collapsed);
}

.brand {
  height: var(--header-height);
  flex: 0 0 var(--header-height);
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 16px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.12);
}
.brand-logo {
  width: 32px;
  height: 32px;
  flex: 0 0 32px;
  border-radius: var(--radius-base);
  background: var(--color-accent);
  color: #fff;
  font-weight: 700;
  font-size: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.brand-text {
  min-width: 0;
}
.brand-name {
  font-size: 18px;
  font-weight: 700;
  color: #fff;
  line-height: 1.2;
}
.brand-sub {
  font-size: 10px;
  color: #a8c6cd;
  white-space: nowrap;
  margin-top: 2px;
}

.menu-scroll {
  flex: 1;
  padding: 12px 8px;
}

.menu-group {
  margin-bottom: 10px;
}
.group-title {
  display: flex;
  align-items: center;
  gap: 6px;
  height: 32px;
  padding: 0 10px;
  font-size: 12px;
  color: #8fb3bc;
  cursor: pointer;
  user-select: none;
  border-radius: var(--radius-small);
}
.group-title:hover {
  color: #fff;
  background: rgba(255, 255, 255, 0.06);
}
.group-title.is-collapsed {
  justify-content: center;
  padding: 0;
}
.group-arrow {
  font-size: 12px;
}
.group-label {
  letter-spacing: 0.5px;
}

.group-items {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.menu-item {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 40px;
  padding: 0 12px;
  border-radius: var(--radius-base);
  color: #d7e6ea;
  text-decoration: none;
  font-size: 14px;
  white-space: nowrap;
  transition: background 0.15s ease, color 0.15s ease;
}
.collapsed .menu-item {
  justify-content: center;
  padding: 0;
}
.menu-item:hover {
  background: rgba(255, 255, 255, 0.1);
  color: #fff;
}
.menu-item.active {
  background: var(--color-accent);
  color: #fff;
  font-weight: 600;
  border-radius: var(--radius-base);
}
.menu-icon {
  font-size: 17px;
  flex: 0 0 17px;
}
.menu-label {
  overflow: hidden;
  text-overflow: ellipsis;
}

.collapse-bar {
  height: 44px;
  flex: 0 0 44px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  border-top: 1px solid rgba(255, 255, 255, 0.12);
  cursor: pointer;
  font-size: 13px;
  color: #a8c6cd;
}
.collapse-bar:hover {
  color: #fff;
  background: rgba(255, 255, 255, 0.06);
}
</style>
