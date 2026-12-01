import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { listMeets } from '@/api/meet'

const SIDEBAR_KEY = 'yuesai_sidebar_collapsed'
const GROUPS_KEY = 'yuesai_menu_groups'

function readSidebarCollapsed() {
  return localStorage.getItem(SIDEBAR_KEY) === '1'
}

function readGroupState() {
  try {
    const raw = localStorage.getItem(GROUPS_KEY)
    return raw ? JSON.parse(raw) : {}
  } catch (e) {
    return {}
  }
}

/**
 * 应用展示态：侧栏折叠、菜单分组折叠、当前赛事、公告抽屉开关。
 * 折叠态按《架构设计》§0 用 localStorage 持久化，默认全部展开。
 */
export const useAppStore = defineStore('app', () => {
  const sidebarCollapsed = ref(readSidebarCollapsed())
  const groupState = ref(readGroupState())
  const currentMeet = ref(null)
  const meets = ref([])
  const announcementDrawerVisible = ref(false)

  const currentMeetId = computed(() => currentMeet.value?.id || null)
  const currentMeetName = computed(() => currentMeet.value?.name || '—')
  const currentMeetStatus = computed(() => currentMeet.value?.status || '')

  function toggleSidebar() {
    sidebarCollapsed.value = !sidebarCollapsed.value
    localStorage.setItem(SIDEBAR_KEY, sidebarCollapsed.value ? '1' : '0')
  }

  /** 组标题点击展开/收起；状态以「角色:分组标题」为键持久化 */
  function toggleGroup(role, title) {
    const key = `${role}:${title}`
    const next = { ...groupState.value }
    // 默认展开：未记录视为展开，点击后折叠
    next[key] = next[key] === false ? true : false
    groupState.value = next
    localStorage.setItem(GROUPS_KEY, JSON.stringify(next))
  }

  /** 读取分组是否展开（默认 true） */
  function isGroupOpen(role, title) {
    const key = `${role}:${title}`
    return groupState.value[key] !== false
  }

  function openAnnouncementDrawer() {
    announcementDrawerVisible.value = true
  }

  function closeAnnouncementDrawer() {
    announcementDrawerVisible.value = false
  }

  /** 载入赛事列表，并把活动赛事（或最近一届）设为当前赛事 */
  async function loadMeets(silent = true) {
    try {
      const data = await listMeets({}, { silentError: silent })
      const list = Array.isArray(data) ? data : data?.records || []
      meets.value = list
      const active = list.find((m) => ['REGISTRATION', 'CLOSED', 'RUNNING'].includes(m.status))
      const chosen = active || list[0] || null
      if (!currentMeet.value || !list.some((m) => m.id === currentMeet.value.id)) {
        currentMeet.value = chosen
      }
      return list
    } catch (e) {
      return []
    }
  }

  function setCurrentMeet(meet) {
    currentMeet.value = meet || null
  }

  return {
    sidebarCollapsed,
    groupState,
    currentMeet,
    meets,
    announcementDrawerVisible,
    currentMeetId,
    currentMeetName,
    currentMeetStatus,
    toggleSidebar,
    toggleGroup,
    isGroupOpen,
    openAnnouncementDrawer,
    closeAnnouncementDrawer,
    loadMeets,
    setCurrentMeet,
  }
})
