import { useAuthStore } from '@/stores/auth'

export function hasPermission(action) {
  const authStore = useAuthStore()
  return !!authStore.permissions?.[action]
}

export function isSuperAdmin() {
  return useAuthStore().isSuperAdmin
}
