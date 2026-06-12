const { request } = require('../../utils/request.js')

Page({
  data: {
    userInfo: { id: '', shopName: '', avatar: '', shopLogo: '' },
    stats: { listedCount: 0, pendingCount: 0, rejectedCount: 0 }
  },

  onShow() {
    if (typeof this.getTabBar === 'function' && this.getTabBar()) {
      this.getTabBar().setData({ selected: 4 })
      this.getTabBar().updateBadges()
    }
    this.loadUserInfo()
    this.fetchStats()
    // 每次显示页面时刷新店铺logo缓存
    this.refreshShopLogo()
  },

  loadUserInfo() {
    const cachedInfo = wx.getStorageSync('merchant_info') || {}
    this.setData({
      userInfo: {
        id: cachedInfo.id || '',
        shopName: cachedInfo.nickname || cachedInfo.shopName || '',
        avatar: cachedInfo.avatar || '',
        shopLogo: cachedInfo.shopLogo || ''
      }
    })
  },

  // 刷新店铺logo缓存
  refreshShopLogo() {
    const app = getApp()
    if (!app.globalData.token) return
    request({ url: '/v1/merchant/shop-info', method: 'GET' })
      .then(data => {
        if (data && data.logo) {
          const merchantInfo = wx.getStorageSync('merchant_info') || {}
          merchantInfo.shopLogo = data.logo
          wx.setStorageSync('merchant_info', merchantInfo)
          app.globalData.userInfo = merchantInfo
          this.setData({ 'userInfo.shopLogo': data.logo })
        }
      })
      .catch(() => {})
  },

  fetchStats() {
    request({
      url: '/v1/merchant/dashboard',
      method: 'GET'
    }).then(data => {
      this.setData({
        stats: {
          listedCount: data.listedPhones || 0,
          pendingCount: data.pendingPhones || 0,
          rejectedCount: data.rejectedPhones || 0
        }
      })
    }).catch(() => {})
  },

  goToInventory(e) {
    const targetStatus = e.currentTarget.dataset.status
    const app = getApp()
    if (!app.globalData) app.globalData = {}
    app.globalData.inventoryStatus = targetStatus
    wx.switchTab({ url: '/pages/inventory/inventory' })
  },

  goToSettings() {
    wx.navigateTo({ url: '/pages/settings/settings' })
  },

  goToShopInfo() {
    wx.navigateTo({ url: '/pages/shop-info/shop-info' })
  },

  goToConsult() {
    wx.switchTab({ url: '/pages/messages/messages' })
  },

  onGeneratePoster() {
    wx.navigateTo({ url: '/pages/shop-poster/shop-poster' })
  },

  goToSpuAudit() {
    // 跳转到独立的"我的新机型审核"页面，查看四状态记录
    wx.navigateTo({ url: '/pages/spu-audit/spu-audit' });
  },

  contactAdmin() {
    const phoneNumber = '17332903926'
    wx.showModal({
      title: '联系我们',
      content: '管理端负责人：平台管理员\n联系电话：17332903926\n可协助处理商品审核、商家资料、交易异常等问题。',
      confirmText: '拨打电话',
      cancelText: '知道了',
      success: res => {
        if (res.confirm) {
          wx.makePhoneCall({ phoneNumber })
        }
      }
    })
  }
})
