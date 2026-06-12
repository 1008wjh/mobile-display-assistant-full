import request from './request'

export function getSpuPendingList(params) {
  return request.get('/v1/admin/spu-audit/pending', { params })
}

export function getSpuApprovedList(params) {
  return request.get('/v1/admin/spu-audit/approved', { params })
}

export function getSpuRejectedList(params) {
  return request.get('/v1/admin/spu-audit/rejected', { params })
}

export function getSpuAuditDetail(id) {
  return request.get(`/v1/admin/spu-audit/${id}`)
}

export function approveSpu(id, remark) {
  return request.post(`/v1/admin/spu-audit/${id}/approve`, { remark })
}

export function rejectSpu(id, reason) {
  return request.post(`/v1/admin/spu-audit/${id}/reject`, { reason })
}

export function batchApproveSpu(ids, remark) {
  return request.post('/v1/admin/spu-audit/batch-approve', { ids, remark })
}
