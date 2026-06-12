import request from './request'

export function getPendingList(params) {
  return request.get('/v1/admin/merchant-phones/pending', { params })
}

export function getListedList(params) {
  return request.get('/v1/admin/merchant-phones/listed', { params })
}

export function getPhoneDetail(id) {
  return request.get(`/v1/admin/merchant-phones/${id}`)
}

export function approvePhone(id) {
  return request.post(`/v1/admin/merchant-phones/${id}/approve`)
}

export function rejectPhone(id, reason) {
  return request.post(`/v1/admin/merchant-phones/${id}/reject`, { reason })
}

export function forceOffline(id, reason) {
  return request.post(`/v1/admin/merchant-phones/${id}/force-offline`, { reason })
}

export function batchApprovePhones(ids) {
  return request.post('/v1/admin/merchant-phones/batch-approve', { ids })
}

export function batchForceOfflinePhones(ids, reason) {
  return request.post('/v1/admin/merchant-phones/batch-force-offline', { ids, reason })
}
