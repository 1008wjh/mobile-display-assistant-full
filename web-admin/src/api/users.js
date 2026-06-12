import request from './request'

export function getUserList(params) {
  return request.get('/v1/admin/users', { params })
}

export function getUserDetail(id) {
  return request.get(`/v1/admin/users/${id}`)
}

export function warnUser(id, reason) {
  return request.post(`/v1/admin/users/${id}/warn`, { reason })
}

export function banUser(id, reason) {
  return request.post(`/v1/admin/users/${id}/ban`, { reason })
}

export function unbanUser(id, reason) {
  return request.post(`/v1/admin/users/${id}/unban`, { reason })
}
