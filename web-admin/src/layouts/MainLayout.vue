<template>
  <el-container class="layout-container">
    <div v-if="isOffline" class="offline-bar">
      网络已断开，请检查连接
    </div>
    <div v-if="authStore.isTokenExpiringSoon" class="expiry-bar">
      登录即将过期，请保存数据后重新登录
    </div>

    <el-aside :width="sidebarCollapsed ? '64px' : '220px'" class="layout-aside">
      <div class="logo" :class="{ collapsed: sidebarCollapsed }">
        <span v-if="!sidebarCollapsed">管理后台</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        :collapse="sidebarCollapsed"
        :collapse-transition="false"
        class="sidebar-menu"
      >
        <el-menu-item index="/dashboard" @click="go('/dashboard')">
          <el-icon><data-analysis /></el-icon>
          <span>仪表盘</span>
        </el-menu-item>
        <el-menu-item index="/users" @click="go('/users')">
          <el-icon><user /></el-icon>
          <span>用户管理</span>
        </el-menu-item>
        <el-menu-item index="/merchants" @click="go('/merchants')">
          <el-icon><shop /></el-icon>
          <span>商家管理</span>
        </el-menu-item>
        <el-menu-item index="/merchants/applications" @click="go('/merchants/applications')">
          <el-icon><document /></el-icon>
          <span>入驻审核</span>
        </el-menu-item>
        <el-menu-item index="/audit" @click="go('/audit')">
          <el-icon><checked /></el-icon>
          <span>商品审核</span>
        </el-menu-item>
        <el-menu-item index="/spu-audit" @click="go('/spu-audit')">
          <el-icon><box /></el-icon>
          <span>新机型审核</span>
        </el-menu-item>
        <el-menu-item index="/conversations" @click="go('/conversations')">
          <el-icon><chat-dot-round /></el-icon>
          <span>会话复检</span>
        </el-menu-item>
        <el-menu-item index="/notifications" @click="go('/notifications')">
          <el-icon><bell /></el-icon>
          <span>通知中心</span>
        </el-menu-item>
        <el-menu-item v-if="authStore.isSuperAdmin" index="/logs" @click="go('/logs')">
          <el-icon><list /></el-icon>
          <span>操作日志</span>
        </el-menu-item>
        <el-menu-item v-if="authStore.isSuperAdmin" index="/recheck" @click="go('/recheck')">
          <el-icon><refresh /></el-icon>
          <span>运营复检</span>
        </el-menu-item>
        <el-menu-item v-if="authStore.isSuperAdmin" index="/admins" @click="go('/admins')">
          <el-icon><setting /></el-icon>
          <span>管理员管理</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="layout-header">
        <div class="header-left">
          <el-icon class="sidebar-toggle" @click="appStore.toggleSidebar">
            <fold v-if="!sidebarCollapsed" />
            <expand v-else />
          </el-icon>
          <el-badge :value="unreadCount" :hidden="!unreadCount" class="notification-badge">
            <el-icon class="header-icon" @click="$router.push('/notifications')">
              <bell />
            </el-icon>
          </el-badge>
        </div>
        <div class="header-right">
          <el-tag :type="authStore.isSuperAdmin ? 'warning' : 'primary'" size="small">
            {{ authStore.adminInfo?.roleText || authStore.role }}
          </el-tag>
          <span class="user-name">{{ authStore.adminInfo?.nickname || authStore.adminInfo?.username }}</span>
          <el-button type="danger" size="small" plain @click="handleLogout">退出</el-button>
        </div>
      </el-header>

      <el-main class="layout-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import { getUnreadCount } from '@/api/notifications'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const appStore = useAppStore()

const sidebarCollapsed = computed(() => appStore.sidebarCollapsed)
const activeMenu = computed(() => route.path)
const unreadCount = ref(0)
const isOffline = ref(!navigator.onLine)
let unreadTimer = null

function goOnline() { isOffline.value = false }
function goOffline() { isOffline.value = true }

onMounted(() => {
  window.addEventListener('online', goOnline)
  window.addEventListener('offline', goOffline)
  authStore.checkTokenExpiry()
  fetchUnread()
  unreadTimer = setInterval(fetchUnread, 30000)
})

onUnmounted(() => {
  window.removeEventListener('online', goOnline)
  window.removeEventListener('offline', goOffline)
  clearInterval(unreadTimer)
})

async function fetchUnread() {
  try {
    const res = await getUnreadCount()
    unreadCount.value = res.data || 0
  } catch {}
}

function go(path) {
  if (route.path !== path) {
    router.push(path)
  }
}

function handleLogout() {
  authStore.logout()
}
</script>

<style scoped>
.layout-container {
  min-height: 100vh;
}

.offline-bar,
.expiry-bar {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 9999;
  text-align: center;
  padding: 6px;
  font-size: 13px;
  color: #fff;
}

.offline-bar {
  background: var(--el-color-warning);
}

.expiry-bar {
  background: var(--el-color-danger);
}

.layout-aside {
  background-color: var(--sidebar-bg);
  transition: width 0.28s;
  overflow: hidden;
}

.logo {
  height: 56px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 18px;
  font-weight: 600;
  letter-spacing: 1px;
  white-space: nowrap;
  overflow: hidden;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
}

.logo.collapsed {
  width: 64px;
}

.sidebar-menu {
  border-right: none;
  background-color: var(--sidebar-bg);
}

.sidebar-menu:not(.el-menu--collapse) {
  width: 220px;
}

.sidebar-menu.el-menu--collapse {
  width: 64px;
}

.sidebar-menu .el-menu-item {
  background-color: var(--sidebar-bg);
  color: var(--sidebar-text-color);
  height: 46px;
  line-height: 46px;
  margin: 2px 6px;
  border-radius: 6px;
  width: auto;
  transition: background-color 0.2s, color 0.2s;
}

.sidebar-menu .el-menu-item:hover {
  background-color: var(--sidebar-hover-bg);
  color: var(--el-color-primary-light-5);
}

.sidebar-menu .el-menu-item.is-active {
  background-color: var(--sidebar-active-bg);
  color: var(--sidebar-active-text-color);
}

.sidebar-menu .el-menu-item .el-icon {
  color: inherit;
  font-size: 18px;
}

.layout-header {
  background: var(--el-bg-color-overlay);
  border-bottom: 1px solid var(--el-border-color-light);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  height: 56px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.sidebar-toggle {
  cursor: pointer;
  font-size: 20px;
  color: var(--el-text-color-regular);
  transition: color 0.2s;
}

.sidebar-toggle:hover {
  color: var(--el-color-primary);
}

.header-icon {
  cursor: pointer;
  font-size: 20px;
  color: var(--el-text-color-regular);
  transition: color 0.2s;
}

.header-icon:hover {
  color: var(--el-color-primary);
}

.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-name {
  color: var(--el-text-color-primary);
  font-size: var(--el-font-size-base);
}

.layout-main {
  background: var(--page-bg);
  padding: 24px;
  min-height: calc(100vh - 56px);
}
</style>
