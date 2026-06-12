import request from './request'

export function login(data) {
  return request.post('/v1/admin/auth/login', data)
}

export function logout() {
  return request.post('/v1/admin/auth/logout')
}

export function changePassword(data) {
  return request.put('/v1/admin/auth/password', data)
}
