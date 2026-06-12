import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import router from '@/router'

function parseJwt(token) {
  try {
    const payload = token.split('.')[1]
    return JSON.parse(atob(payload))
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('admin_token') || '')
  const adminInfo = ref(JSON.parse(localStorage.getItem('admin_info') || 'null'))
  const permissions = ref(JSON.parse(localStorage.getItem('admin_permissions') || '{}'))

  const isLoggedIn = computed(() => !!token.value)
  const role = computed(() => adminInfo.value?.role || '')
  const isSuperAdmin = computed(() => role.value === 'super_admin')

  const tokenExp = computed(() => {
    const payload = parseJwt(token.value)
    return payload?.exp ? payload.exp * 1000 : null
  })

  const isTokenExpiringSoon = computed(() => {
    if (!tokenExp.value) return false
    return Date.now() > tokenExp.value - 5 * 60 * 1000
  })

  function setAuth(newToken, userInfo, userPermissions) {
    token.value = newToken
    adminInfo.value = userInfo
    permissions.value = userPermissions || {}
    localStorage.setItem('admin_token', newToken)
    localStorage.setItem('admin_info', JSON.stringify(userInfo))
    localStorage.setItem('admin_permissions', JSON.stringify(userPermissions || {}))
  }

  function logout() {
    token.value = ''
    adminInfo.value = null
    permissions.value = {}
    localStorage.removeItem('admin_token')
    localStorage.removeItem('admin_info')
    localStorage.removeItem('admin_permissions')
    router.push('/login')
  }

  function checkTokenExpiry() {
    if (!token.value) return
    const payload = parseJwt(token.value)
    if (!payload || !payload.exp) return
    const expMs = payload.exp * 1000
    if (Date.now() >= expMs) {
      logout()
    }
  }

  return { token, adminInfo, isLoggedIn, role, isSuperAdmin, permissions, tokenExp, isTokenExpiringSoon, setAuth, logout, checkTokenExpiry }
})
