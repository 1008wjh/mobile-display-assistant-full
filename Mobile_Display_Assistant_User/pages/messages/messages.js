const app = getApp()

Page({
  data: {
    navHeight: 0,      // 导航栏总高度
    navTop: 0,         // 胶囊距离顶部高度
    capsuleHeight: 0,  // 胶囊本身的高度
    list: [],
    loading: true,
    refreshing: false,
    page: 1,
    hasMore: true,
    showMerchantDropdown: false,
    merchantList: [],
    _searchTimer: null
  },

  onLoad() {
    const { navBarHeight, navButtonTop, navButtonHeight } = app.getNavMetrics()
    
    this.setData({
      navHeight: navBarHeight,
      navTop: navButtonTop,
      capsuleHeight: navButtonHeight
    });

    this.fetchConversations();
  },

  onShow() {
    if (this.data.list.length > 0) {
      this.refreshConversations()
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
    app.request({
      url: '/user/conversations',
      method: 'GET',
      data: { page: 1, limit: 20 },
      auth: true,
      useUserModule: true
    }).then(res => {
      const list = res && res.list ? res.list : []
      const conversations = list.map(item => {
        if (!item.timeFormatted && item.lastMsgTime) {
          item.timeFormatted = this.formatTime(item.lastMsgTime)
        }
        return item
      })
      this.setData({
        list: conversations,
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
    app.request({
      url: '/user/conversations',
      method: 'GET',
      data: { page: 1, limit: 20 },
      auth: true,
      useUserModule: true
    }).then(res => {
      const list = res && res.list ? res.list : []
      const conversations = list.map(item => {
        if (!item.timeFormatted && item.lastMsgTime) {
          item.timeFormatted = this.formatTime(item.lastMsgTime)
        }
        return item
      })
      this.setData({
        list: conversations,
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
    app.request({
      url: '/user/conversations',
      method: 'GET',
      data: { page: nextPage, limit: 20 },
      auth: true,
      useUserModule: true
    }).then(res => {
      const list = (res && res.list ? res.list : []).map(item => {
        if (!item.timeFormatted && item.lastMsgTime) {
          item.timeFormatted = this.formatTime(item.lastMsgTime)
        }
        return item
      })
      this.setData({
        list: [...this.data.list, ...list],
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
    if (app && typeof app.refreshMessageBadge === 'function') {
      app.refreshMessageBadge()
      return
    }
    if (app && typeof app.setMessageBadge === 'function') {
      const count = this.data.list.reduce((sum, item) => sum + (Number(item.unreadCount) || 0), 0)
      app.setMessageBadge(count)
    }
  },

  goChat(e) {
    const { id, merchantId, name, avatar, phone } = e.currentTarget.dataset
    let url = `/pages/chat/chat?conversationId=${id}&userName=${encodeURIComponent(name || '商家')}`
    if (merchantId) {
      url += `&merchantId=${merchantId}`
    }
    if (avatar) {
      url += `&opponentAvatar=${encodeURIComponent(avatar)}`
    }
    if (phone) {
      url += `&phoneInfo=${encodeURIComponent(JSON.stringify(phone))}`
    }
    wx.navigateTo({ url })
  },

  goToSearch(e) {
    const keyword = e.detail.value || '';
    if (keyword && keyword.length >= 1) {
      if (this._searchTimer) clearTimeout(this._searchTimer)
      this._searchTimer = setTimeout(() => {
        this.searchMerchants(keyword)
      }, 300)
    } else {
      this.setData({ showMerchantDropdown: false, merchantList: [] })
    }
  },

  searchMerchants(keyword) {
    app.request({
      url: '/merchants/search',
      method: 'GET',
      data: { keyword, limit: 6 },
      useUserModule: true
    }).then(data => {
      this.setData({
        merchantList: data || [],
        showMerchantDropdown: data && data.length > 0
      })
    }).catch(() => {
      this.setData({ showMerchantDropdown: false })
    })
  },

  onMerchantSelect(e) {
    const merchant = e.currentTarget.dataset.merchant
    this.setData({ showMerchantDropdown: false, merchantList: [] })

    if (!app.globalData.token) {
      wx.showToast({ title: '请先登录', icon: 'none' })
      return
    }

    app.request({
      url: '/user/conversations/start-with-merchant',
      method: 'POST',
      data: { merchantId: merchant.merchantId },
      auth: true,
      useUserModule: true
    }).then(data => {
      wx.navigateTo({
        url: `/pages/chat/chat?conversationId=${data.conversationId}&merchantId=${data.merchantId || merchant.merchantId}&userName=${encodeURIComponent(data.merchantName || merchant.merchantName || '商家')}&opponentAvatar=${encodeURIComponent(data.merchantAvatar || merchant.merchantAvatar || '')}`
      })
    }).catch(() => {
      wx.showToast({ title: '发起聊天失败', icon: 'none' })
    })
  },

  hideMerchantDropdown() {
    this.setData({ showMerchantDropdown: false, merchantList: [] })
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
