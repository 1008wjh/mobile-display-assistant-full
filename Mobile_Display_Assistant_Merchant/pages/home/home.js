const { request } = require('../../utils/request.js')

Page({
  data: {
    todayText: '',
    loading: false,
    home: {
      shopName: '太和手机专营店',
      listedPhones: 0,
      pendingPhones: 0,
      rejectedPhones: 0,
      todayMessages: 0,
      unreadMessages: 0,
      totalViews: 0,
      totalCollections: 0,
      recentConversations: []
    }
  },

  onShow() {
    if (typeof this.getTabBar === 'function' && this.getTabBar()) {
      this.getTabBar().setData({ selected: 0 })
      this.getTabBar().updateBadges()
    }
    this.setTodayText()
    this.loadHome()
  },

  onPullDownRefresh() {
    this.loadHome().then(() => {
      wx.stopPullDownRefresh()
    })
  },

  setTodayText() {
    const now = new Date()
    const weekMap = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
    this.setData({
      todayText: `${now.getMonth() + 1}月${now.getDate()}日 ${weekMap[now.getDay()]}`
    })
  },

  loadHome() {
    this.setData({ loading: true })
    return request({
      url: '/v1/merchant/dashboard/home',
      method: 'GET'
    }).then(data => {
      const cachedInfo = wx.getStorageSync('merchant_info') || {}
      const home = {
        shopName: data.shopName || cachedInfo.shopName || cachedInfo.nickname || '太和手机专营店',
        listedPhones: data.listedPhones || 0,
        pendingPhones: data.pendingPhones || 0,
        rejectedPhones: data.rejectedPhones || 0,
        todayMessages: data.todayMessages || 0,
        unreadMessages: data.unreadMessages || 0,
        totalViews: data.totalViews || 0,
        totalCollections: data.totalCollections || 0,
        recentConversations: this.normalizeConversations(data.recentConversations || [])
      }

      this.setData({ home, loading: false })
      this.syncBadges(home)
    }).catch(() => {
      this.setData({ loading: false })
    })
  },

  normalizeConversations(list) {
    return list.map(item => ({
      ...item,
      unreadCount: item.unreadCount || 0,
      lastMsgContent: item.lastMsgContent || '暂无消息',
      timeFormatted: item.timeFormatted || this.formatTime(item.lastMsgTime)
    }))
  },

  syncBadges(home) {
    const app = getApp()
    if (!app.globalData) app.globalData = {}
    app.globalData.inventoryBadge = home.rejectedPhones || 0
    app.globalData.messageBadge = home.unreadMessages || 0

    if (typeof this.getTabBar === 'function' && this.getTabBar()) {
      this.getTabBar().updateBadges()
    }
  },

  goChat(e) {
    const { id, userId, name, avatar } = e.currentTarget.dataset
    let url = `/pages/chat/chat?conversationId=${id}&userName=${encodeURIComponent(name || '客户')}`
    if (userId) {
      url += `&userId=${userId}`
    }
    if (avatar) {
      url += `&userAvatar=${encodeURIComponent(avatar)}`
    }
    wx.navigateTo({ url })
  },

  formatTime(timestamp) {
    if (!timestamp) return ''
    const date = new Date(timestamp)
    const now = new Date()
    const diff = now - date
    if (diff < 60000) return '刚刚'
    if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
    if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
    if (diff < 604800000) return `${Math.floor(diff / 86400000)}天前`
    return `${date.getMonth() + 1}-${date.getDate()}`
  }
})
