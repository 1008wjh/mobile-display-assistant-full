const app = getApp()

Page({
  data: {
    agreed: false,
    loading: false
  },

  toggleAgreed() { this.setData({ agreed: !this.data.agreed }) },

  ensureAgreed() {
    if (!this.data.agreed) {
      wx.showToast({ title: '请先同意服务协议与隐私政策', icon: 'none' })
      return false
    }
    return true
  },

  async handleWechatLogin() {
    if (this.data.loading || !this.ensureAgreed()) return
    this.setData({ loading: true })
    try {
      await app.login()
      wx.setStorageSync('agreedPolicy', true)
      wx.switchTab({ url: '/pages/index/index' })
    } catch (e) {
      wx.showToast({ title: e.message || '微信登录失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  },

  goService() { wx.navigateTo({ url: '/pages/service-agreement/service-agreement' }) },
  goPrivacy() { wx.navigateTo({ url: '/pages/privacy-policy/privacy-policy' }) }
})
