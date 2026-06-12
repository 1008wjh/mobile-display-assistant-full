const { request } = require('../../utils/request.js')

Page({
  data: {
    conversations: [],
    loading: true,
    refreshing: false,
    page: 1,
    hasMore: true
  },

  onLoad() {
    this.fetchConversations()
  },

  onShow() {
    if (typeof this.getTabBar === 'function' && this.getTabBar()) {
      this.getTabBar().setData({ selected: 3 })
      this.getTabBar().updateBadges()
    }
    if (this.data.conversations.length > 0) {
      this.refreshConversations()
    }
    // 启动定时刷新，每10秒更新会话列表
    this.startAutoRefresh()
  },

  onHide() {
    this.stopAutoRefresh()
  },

  onUnload() {
    this.stopAutoRefresh()
  },

  startAutoRefresh() {
    this.stopAutoRefresh()
    this._refreshTimer = setInterval(() => {
      this.refreshConversations()
    }, 10000)
  },

  stopAutoRefresh() {
    if (this._refreshTimer) {
      clearInterval(this._refreshTimer)
      this._refreshTimer = null
    }
  },

  onReachBottom() {
    if (this.data.hasMore && !this.data.loading) {
      this.loadMore()
    }
  },

  onPullDownRefresh() {
    this.setData({ refreshing: true })
    this.refreshConversations()
  },

  fetchConversations() {
    this.setData({ loading: true })
    request({
      url: '/v1/conversations',
      method: 'GET',
      data: { page: 1, limit: 20 }
    }).then(res => {
      const list = res && res.list ? res.list : []
      const conversations = list.map(item => {
        if (!item.timeFormatted && item.lastMsgTime) {
          item.timeFormatted = this.formatTime(item.lastMsgTime)
        }
        return item
      })
      this.setData({
        conversations: conversations,
        loading: false,
        page: 1,
        hasMore: list.length >= 20
      })
      this.syncMessageBadge()
    }).catch(() => {
      this.setData({ loading: false })
    })
  },

  refreshConversations() {
    request({
      url: '/v1/conversations',
      method: 'GET',
      data: { page: 1, limit: 20 }
    }).then(res => {
      const list = res && res.list ? res.list : []
      const conversations = list.map(item => {
        if (!item.timeFormatted && item.lastMsgTime) {
          item.timeFormatted = this.formatTime(item.lastMsgTime)
        }
        return item
      })
      this.setData({
        conversations: conversations,
        page: 1,
        hasMore: list.length >= 20,
        refreshing: false
      })
      this.syncMessageBadge()
      wx.stopPullDownRefresh()
    }).catch(() => {
      this.setData({ refreshing: false })
      wx.stopPullDownRefresh()
    })
  },

  loadMore() {
    const nextPage = this.data.page + 1
    this.setData({ loading: true })
    request({
      url: '/v1/conversations',
      method: 'GET',
      data: { page: nextPage, limit: 20 }
    }).then(res => {
      const list = (res && res.list ? res.list : []).map(item => {
        if (!item.timeFormatted && item.lastMsgTime) {
          item.timeFormatted = this.formatTime(item.lastMsgTime)
        }
        return item
      })
      this.setData({
        conversations: [...this.data.conversations, ...list],
        page: nextPage,
        loading: false,
        hasMore: list.length >= 20
      })
      this.syncMessageBadge()
    }).catch(() => {
      this.setData({ loading: false })
    })
  },

  syncMessageBadge() {
    const app = getApp()
    if (app && typeof app.refreshMessageBadge === 'function') {
      app.refreshMessageBadge()
      return
    }
    if (app && typeof app.setMessageBadge === 'function') {
      const count = this.data.conversations.reduce((sum, item) => sum + (Number(item.unreadCount) || 0), 0)
      app.setMessageBadge(count)
    }
  },

  goChat(e) {
    const { id, name, avatar, phone, userId } = e.currentTarget.dataset
    let url = `/pages/chat/chat?conversationId=${id}&userName=${encodeURIComponent(name || '客户')}`
    if (userId) {
      url += `&userId=${userId}`
    }
    if (avatar) {
      url += `&userAvatar=${encodeURIComponent(avatar)}`
    }
    if (phone) {
      url += `&phoneInfo=${encodeURIComponent(JSON.stringify(phone))}`
    }
    wx.navigateTo({ url })
  },

  formatTime(timestamp) {
    if (!timestamp) return ''
    const d = new Date(timestamp)
    const now = new Date()
    const diff = now - d
    if (diff < 60000) return '刚刚'
    if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
    if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
    if (diff < 604800000) return `${Math.floor(diff / 86400000)}天前`
    return `${d.getMonth() + 1}-${d.getDate()}`
  }
})
