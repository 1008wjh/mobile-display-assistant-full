const app = getApp()

Page({
  data: {
    agreed: false,
    loading: false
  },

  toggleAgree() { this.setData({ agreed: !this.data.agreed }) },

  ensureAgreed() {
    if (!this.data.agreed) {
      wx.showToast({ title: '请先同意服务协议和隐私政策', icon: 'none' })
      return false
    }
    return true
  },

  async handleWechatLogin() {
    if (this.data.loading || !this.ensureAgreed()) return
    this.setData({ loading: true })
    try {
      const data = await app.login()
      this.goAfterLogin(data)
    } catch (e) {
      wx.showToast({ title: e.message || '微信登录失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  },

  goAfterLogin(data) {
    const role = data.userInfo?.role || data.role || 'user'
    if (role === 'merchant') {
      wx.switchTab({ url: '/pages/home/home' })
    } else {
      wx.navigateTo({ url: '/pages/apply/apply' })
    }
  },

  goService() {
    wx.navigateTo({ url: '/pages/service-agreement/service-agreement' })
  },

  goPrivacy() {
    wx.navigateTo({ url: '/pages/privacy-policy/privacy-policy' })
  }
})
