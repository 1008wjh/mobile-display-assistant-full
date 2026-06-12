import request from './request'

export function getLogList(params) {
  return request.get('/v1/admin/logs', { params })
}

export function getLogDetail(id) {
  return request.get(`/v1/admin/logs/${id}`)
}
