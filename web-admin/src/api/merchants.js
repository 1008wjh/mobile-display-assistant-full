import request from './request'

export function getMerchantList(params) {
  return request.get('/v1/admin/merchants', { params })
}

export function getMerchantDetail(id) {
  return request.get(`/v1/admin/merchants/${id}`)
}

export function delistProduct(merchantId, data) {
  return request.post(`/v1/admin/merchants/${merchantId}/delist-product`, data)
}

export function warnMerchant(id, reason) {
  return request.post(`/v1/admin/merchants/${id}/warn`, { reason })
}

export function banMerchant(id, reason) {
  return request.post(`/v1/admin/merchants/${id}/ban`, { reason })
}

export function getApplicationList(params) {
  return request.get('/v1/admin/merchant-applications', { params })
}

export function getApplicationDetail(id) {
  return request.get(`/v1/admin/merchant-applications/${id}`)
}

export function approveApplication(id) {
  return request.post(`/v1/admin/merchant-applications/${id}/approve`)
}

export function rejectApplication(id, reason) {
  return request.post(`/v1/admin/merchant-applications/${id}/reject`, { reason })
}

export function batchApproveApplications(ids) {
  return request.post('/v1/admin/merchant-applications/batch-approve', { ids })
}
