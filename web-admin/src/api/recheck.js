import request from './request'

export function getRecheckList(params) {
  return request.get('/v1/admin/recheck', { params })
}

export function getRecheckDetail(id) {
  return request.get(`/v1/admin/recheck/${id}`)
}

export function rollbackRecheck(id, remark) {
  return request.post(`/v1/admin/recheck/${id}/rollback`, { remark })
}

export function modifyRecheck(id, newDetail, remark) {
  return request.post(`/v1/admin/recheck/${id}/modify`, { newDetail, remark })
}

export function getRecheckActions() {
  return request.get('/v1/admin/recheck/actions')
}
