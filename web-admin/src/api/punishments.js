import request from './request'

export function unban(id, targetType) {
  return request.post(`/v1/admin/punishments/${id}/unban`, { targetType })
}
