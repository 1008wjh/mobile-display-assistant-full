import request from './request'

export function getNotificationList(params) {
  return request.get('/v1/admin/notifications', { params })
}

export function markRead(id) {
  return request.put(`/v1/admin/notifications/${id}/read`)
}

export function markReadAll() {
  return request.put('/v1/admin/notifications/read-all')
}

export function getUnreadCount() {
  return request.get('/v1/admin/notifications/unread-count')
}
