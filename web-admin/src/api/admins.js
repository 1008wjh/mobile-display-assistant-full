import request from './request'

export function getAdminList(params) {
  return request.get('/v1/admin/admins', { params })
}

export function createAdmin(data) {
  return request.post('/v1/admin/admins', data)
}

export function updateAdmin(id, data) {
  return request.put(`/v1/admin/admins/${id}`, data)
}

export function toggleAdminStatus(id, status) {
  return request.put(`/v1/admin/admins/${id}/status`, { status })
}

export function resetAdminPassword(id, newPassword) {
  return request.put(`/v1/admin/admins/${id}/reset-password`, { newPassword })
}
