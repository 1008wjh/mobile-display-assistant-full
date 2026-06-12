// pages/profile/profile.js
const app = getApp()

Page({
  data: {
    userInfo: null,
    stats: { favoritesCount: 0, historyCount: 0, cartCount: 0 },
    isLoggedIn: false,
    loginLoading: false,
    loginNickname: '',
    loginAvatar: ''
  },

  onLoad() {
    this._ready = true
    if (app.globalData.token) {
      this.loadProfile()
    } else {
      this.setData({ isLoggedIn: false, userInfo: null })
    }
  },

  onShow() {
    if (!this._ready) return
    if (app.globalData.token) {
      if (app.globalData.userInfo) {
        const u = app.globalData.userInfo
        this.setData({
          isLoggedIn: true,
          userInfo: u,
          stats: u.stats || this.data.stats
        })
      }
      this.loadProfile()
    } else {
      this.setData({ isLoggedIn: false, userInfo: null })
    }
  },

  loadProfile() {
    app.request({ url: '/user/profile', auth: true, useUserModule: true }).then(data => {
      app.globalData.userInfo = data
      wx.setStorageSync('userInfo', data)
      this.setData({
        isLoggedIn: true,
        userInfo: data,
        stats: data.stats || { favoritesCount: 0, historyCount: 0, cartCount: 0 }
      })
      this.loadCartCount()
    }).catch((err) => {
      if (err && err.code === 401) {
        app.globalData.token = ''
        app.globalData.userInfo = null
        wx.removeStorageSync('token')
        wx.removeStorageSync('userInfo')
        this.setData({ isLoggedIn: false, userInfo: null })
      }
    })
  },

  loadCartCount() {
    app.request({
      url: '/user/cart/count',
      method: 'GET',
      auth: true,
      useUserModule: true
    }).then(data => {
      const cartCount = data.totalCount || 0
      this.setData({
        'stats.cartCount': cartCount
      })
      app.globalData.cartCount = cartCount
    }).catch(() => {})
  },

  // ── 登录 ──────────────────────────

  onChooseAvatar(e) {
    const avatar = e.detail && e.detail.avatarUrl
    if (avatar) {
      this.setData({ loginAvatar: avatar })
    }
  },

  onNicknameInput(e) {
    this.setData({ loginNickname: e.detail.value })
  },

  onNicknameBlur(e) {
    this.setData({ loginNickname: e.detail.value })
  },

  async handleWechatLogin() {
    if (this.data.loginLoading) return

    const profile = this.getWechatProfile()
    if (!profile.nickname) {
      wx.showToast({ title: '请先填写微信昵称', icon: 'none' })
      return
    }

    this.setData({ loginLoading: true })
    app.login(profile).then(() => {
      this.setData({ loginLoading: false })
      this.loadProfile()
    }).catch((err) => {
      this.setData({ loginLoading: false })
      wx.showToast({ title: err.message || '微信登录失败', icon: 'none' })
    })
  },

  getWechatProfile() {
    return {
      nickname: (this.data.loginNickname || '').trim(),
      avatar: this.data.loginAvatar || ''
    }
  },

  // ── 已登录功能 ──────────────────────────

  logout() {
    wx.showModal({
      title: '退出登录',
      content: '确定要退出登录吗？',
      confirmColor: '#f5222d',
      success: (res) => {
        if (!res.confirm) return
        app.globalData.token = ''
        app.globalData.userInfo = null
        wx.removeStorageSync('token')
        wx.removeStorageSync('userInfo')
        this.setData({
          isLoggedIn: false,
          userInfo: null,
          stats: { favoritesCount: 0, historyCount: 0, cartCount: 0 },
          loginLoading: false
        })
        wx.reLaunch({ url: '/pages/welcome/welcome' })
      }
    })
  },

  goFavorites() {
    this.checkLogin(() => wx.navigateTo({ url: '/pages/favorites/favorites' }))
  },

  goCart() {
    this.checkLogin(() => wx.navigateTo({ url: '/pages/cart/cart' }))
  },

  goHistory() {
    this.checkLogin(() => wx.navigateTo({ url: '/pages/history/history' }))
  },

  goConversations() {
    this.checkLogin(() => wx.switchTab({ url: '/pages/messages/messages' }))
  },

  goHelp() {
    const phoneNumber = '17332903926'
    wx.showModal({
      title: '帮助与客服',
      content: '管理端负责人：平台管理员\n联系电话：17332903926\n可协助处理账号问题、商品咨询、交易异常、投诉反馈等问题。',
      confirmText: '拨打电话',
      cancelText: '知道了',
      success: res => {
        if (res.confirm) {
          wx.makePhoneCall({ phoneNumber })
        }
      }
    })
  },

  goEditProfile() {
    this.checkLogin(() => wx.navigateTo({ url: '/pages/edit-profile/edit-profile' }))
  },

  checkLogin(callback) {
    if (app.globalData.token) {
      callback()
    } else {
      wx.showToast({ title: '请先登录', icon: 'none' })
    }
  },

  maskPhone(phone) {
    if (!phone) return ''
    return phone.replace(/(\d{3})\d{4}(\d{4})/, '$1****$2')
  }
})
