import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import router from '@/router'

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '',
  timeout: 15000
})

const requestLock = new Map()

function getLockKey(config) {
  return `${config.method}:${config.url}:${JSON.stringify(config.data || config.params || '')}`
}

request.interceptors.request.use(config => {
  const authStore = useAuthStore()
  if (authStore.token) {
    config.headers.Authorization = `Bearer ${authStore.token}`
  }

  const lockKey = getLockKey(config)
  const lastTime = requestLock.get(lockKey)
  if (lastTime && Date.now() - lastTime < 1000) {
    return Promise.reject(new Error('DUPLICATE_REQUEST'))
  }

  return config
})

request.interceptors.response.use(
  response => {
    const config = response.config
    const lockKey = getLockKey(config)
    requestLock.set(lockKey, Date.now())

    const res = response.data
    if (res.code !== 200) {
      ElMessage.error(res.message || '请求失败')

      if (res.code === 401) {
        useAuthStore().logout()
        router.push('/login')
      }
      if (res.code === 403) {
        ElMessage.error('无权限访问')
      }

      return Promise.reject(new Error(res.message))
    }
    return res
  },
  error => {
    if (error.message === 'DUPLICATE_REQUEST') return
    ElMessage.error(error.message || '网络错误')
    return Promise.reject(error)
  }
)

export default request
