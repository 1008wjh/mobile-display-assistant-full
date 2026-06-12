const { request } = require('../../utils/request')

Page({
  data: {
    info: null,
    loading: true
  },

  onLoad() {
    this.loadStatus()
  },

  onShow() {
    if (!this.data.loading) {
      this.loadStatus()
    }
  },

  async loadStatus() {
    try {
      const data = await request({ url: '/v1/user/apply-status' })
      this.setData({ info: data, loading: false })
    } catch (e) {
      this.setData({ loading: false })
    }
  },

  goApply() {
    wx.navigateTo({ url: '/pages/apply/apply' })
  },

  goLogin() {
    wx.removeStorageSync('merchant_token')
    wx.removeStorageSync('merchant_info')
    getApp().globalData.token = ''
    getApp().globalData.userInfo = null
    wx.reLaunch({ url: '/pages/login/login' })
  }
})
