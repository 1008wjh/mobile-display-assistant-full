import request from './request'

export function getConversationList(params) {
  return request.get('/v1/admin/conversations', { params })
}

export function searchConversations(params) {
  return request.get('/v1/admin/conversations/search', { params })
}

export function getConversationDetail(id) {
  return request.get(`/v1/admin/conversations/${id}`)
}

export function getConversationMessages(conversationId) {
  return request.get(`/v1/admin/conversations/${conversationId}/messages`)
}

export function flagConversation(conversationId, reason) {
  return request.post(`/v1/admin/conversations/${conversationId}/flag`, { reason })
}

export function unflagConversation(conversationId) {
  return request.post(`/v1/admin/conversations/${conversationId}/unflag`)
}
