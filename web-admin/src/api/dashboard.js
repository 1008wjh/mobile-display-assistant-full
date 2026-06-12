import request from './request'

export function getDashboard() {
  return request.get('/v1/admin/dashboard')
}
