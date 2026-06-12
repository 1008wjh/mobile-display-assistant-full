const { request } = require('../../utils/request')

Page({
  data: {
    // 设置数据
    contactPhone: '',
    isWatermarkOn: false,
    isNotificationOn: true,
    isWechatBound: false,
    cacheSize: '0.00 MB',

    // 换绑手机弹窗
    showPhoneModal: false,
    newPhone: '',
    smsCode: '',
    codeSent: false,
    countdown: 0
  },

  onLoad() {
    this.fetchSettings()
    this.calculateCacheSize()
  },

  /** 阻止事件冒泡（弹窗内容区 catchtap 使用） */
  noop() {},

  // ==================== 数据加载 ====================

  /** 从后端获取设置信息 */
  fetchSettings() {
    request({ url: '/v1/user/settings', method: 'GET' }).then(data => {
      this.setData({
        contactPhone: data.defaultContactPhone || '',
        isWatermarkOn: !!data.isWatermarkOn,
        isNotificationOn: data.isNotificationOn !== false,
        isWechatBound: !!data.isWechatBound
      })
    }).catch(() => {})
  },

  /** 保存设置到后端 */
  saveToServer(patch) {
    const payload = {
      defaultContactPhone: this.data.contactPhone,
      isWatermarkOn: this.data.isWatermarkOn,
      isNotificationOn: this.data.isNotificationOn,
      ...patch
    }
    request({ url: '/v1/user/settings', method: 'PUT', data: payload })
  },

  /** 计算本地缓存大小 */
  calculateCacheSize() {
    try {
      const res = wx.getStorageInfoSync()
      const kb = res.currentSize
      this.setData({
        cacheSize: kb < 1024 ? kb + ' KB' : (kb / 1024).toFixed(2) + ' MB'
      })
    } catch (e) {
      this.setData({ cacheSize: '0.00 MB' })
    }
  },

  // ==================== 卡片一：账号安全 ====================

  onChangePhone() {
    this.setData({ showPhoneModal: true, newPhone: '', smsCode: '', codeSent: false, countdown: 0 })
  },

  onClosePhoneModal() {
    this.setData({ showPhoneModal: false })
  },

  onNewPhoneInput(e) { this.setData({ newPhone: e.detail.value }) },
  onSmsCodeInput(e) { this.setData({ smsCode: e.detail.value }) },

  /** 发送验证码 */
  onSendCode() {
    const { newPhone } = this.data
    if (!/^1[3-9]\d{9}$/.test(newPhone)) {
      wx.showToast({ title: '请输入正确手机号', icon: 'none' }); return
    }

    request({
      url: '/v1/sms/send-code',
      method: 'POST',
      data: { phone: newPhone }
    }).then(() => {
      this.setData({ codeSent: true, countdown: 60 })
      this.startCountdown()
      wx.showToast({ title: '验证码已发送', icon: 'success' })
    }).catch(err => {
      wx.showToast({ title: err.message || '发送失败', icon: 'none' })
    })
  },

  startCountdown() {
    const timer = setInterval(() => {
      if (this.data.countdown <= 1) {
        clearInterval(timer)
        this.setData({ countdown: 0, codeSent: false })
      } else {
        this.setData({ countdown: this.data.countdown - 1 })
      }
    }, 1000)
  },

  /** 提交换绑 */
  onSubmitPhone() {
    const { newPhone, smsCode } = this.data
    if (!/^1[3-9]\d{9}$/.test(newPhone)) {
      wx.showToast({ title: '请输入正确手机号', icon: 'none' }); return
    }
    if (!smsCode) {
      wx.showToast({ title: '请输入验证码', icon: 'none' }); return
    }

    wx.showLoading({ title: '提交中' })
    request({
      url: '/v1/user/phone',
      method: 'PUT',
      data: { newPhone, smsCode }
    }).then(() => {
      wx.hideLoading()
      this.setData({ showPhoneModal: false })
      wx.showToast({ title: '手机号更换成功', icon: 'success' })
      this.fetchSettings()
    }).catch(err => {
      wx.hideLoading()
      wx.showToast({ title: err.message || '更换失败', icon: 'none' })
    })
  },

  /** 注销账号 */
  onDeactivateAccount() {
    wx.showModal({
      title: '注销账号',
      content: '账号注销后所有数据将被清除且无法恢复，确定要继续吗？',
      confirmText: '确认注销',
      confirmColor: '#FF4D4F',
      success: (res) => {
        if (res.confirm) {
          wx.showLoading({ title: '注销中' })
          request({
            url: '/v1/user/account',
            method: 'DELETE'
          }).then(() => {
            wx.hideLoading()
            wx.removeStorageSync('merchant_token')
            wx.removeStorageSync('merchant_info')
            const app = getApp()
            app.globalData.token = ''
            app.globalData.userInfo = null
            wx.reLaunch({ url: '/pages/login/login' })
          }).catch(err => {
            wx.hideLoading()
            wx.showToast({ title: err.message || '注销失败', icon: 'none' })
          })
        }
      }
    })
  },

  // ==================== 卡片二：业务设置 ====================

  onDefaultContact() {
    wx.showModal({
      title: '默认联系方式',
      editable: true,
      placeholderText: '请输入手机号',
      success: (res) => {
        if (res.confirm && res.content) {
          const value = res.content.trim()
          this.setData({ contactPhone: value })
          this.saveToServer({ defaultContactPhone: value })
          wx.showToast({ title: '已保存', icon: 'success' })
        }
      }
    })
  },

  onUnbindWechat() {
    wx.showModal({
      title: '解绑微信',
      content: '解绑后将无法使用微信登录该账号，确定要继续吗？',
      confirmText: '确认解绑',
      confirmColor: '#FF4D4F',
      success: (res) => {
        if (!res.confirm) return
        wx.showLoading({ title: '解绑中' })
        request({
          url: '/v1/user/wechat-bind',
          method: 'DELETE'
        }).then(() => {
          wx.hideLoading()
          wx.showToast({ title: '解绑成功', icon: 'success' })
          this.setData({ isWechatBound: false })
        }).catch(err => {
          wx.hideLoading()
          wx.showToast({ title: err.message || '解绑失败', icon: 'none' })
        })
      }
    })
  },

  onToggleWatermark(e) {
    const val = e.detail.value
    this.setData({ isWatermarkOn: val })
    this.saveToServer({ isWatermarkOn: val })
  },

  // ==================== 卡片三：通用 ====================

  onToggleNotification(e) {
    const val = e.detail.value
    this.setData({ isNotificationOn: val })
    this.saveToServer({ isNotificationOn: val })
    if (!val) {
      wx.showToast({ title: '已关闭，可能会错过客户咨询哦', icon: 'none', duration: 2000 })
    }
  },

  onClearCache() {
    if (this.data.cacheSize === '0 KB' || this.data.cacheSize === '0.00 MB') {
      wx.showToast({ title: '暂无缓存可清理', icon: 'none' }); return
    }
    wx.showModal({
      title: '清理缓存',
      content: '确定要清理本地缓存吗？不会删除您的商家数据。',
      confirmColor: '#1890FF',
      success: (res) => {
        if (res.confirm) {
          const token = wx.getStorageSync('merchant_token')
          const info = wx.getStorageSync('merchant_info')
          wx.clearStorageSync()
          if (token) wx.setStorageSync('merchant_token', token)
          if (info) wx.setStorageSync('merchant_info', info)
          this.calculateCacheSize()
          wx.showToast({ title: '清理完成', icon: 'success' })
        }
      }
    })
  },

  // ==================== 卡片四：关于 ====================

  onHelpCenter() {
    wx.showToast({ title: '功能开发中', icon: 'none' })
  },

  onPrivacyPolicy() {
    wx.showActionSheet({
      itemList: ['用户服务协议', '隐私政策'],
      success: (res) => {
        if (res.tapIndex === 0) {
          wx.navigateTo({ url: '/pages/service-agreement/service-agreement' })
          return
        }
        if (res.tapIndex === 1) {
          wx.navigateTo({ url: '/pages/privacy-policy/privacy-policy' })
        }
      }
    })
  },

  onAbout() {
    wx.showModal({
      title: '关于太和二手手机',
      content: '版本 v2.0.0\n太和二手手机信息撮合平台\n让二手交易更简单',
      showCancel: false,
      confirmText: '知道了'
    })
  },

  // ==================== 退出登录 ====================

  onLogout() {
    wx.showModal({
      title: '退出登录',
      content: '确定要退出当前账号吗？',
      confirmColor: '#FF4D4F',
      success: (res) => {
        if (res.confirm) {
          wx.showLoading({ title: '正在退出' })
          request({ url: '/v1/auth/logout', method: 'POST' }).finally(() => {
            wx.hideLoading()
            wx.removeStorageSync('merchant_token')
            wx.removeStorageSync('merchant_info')
            const app = getApp()
            app.globalData.token = ''
            app.globalData.userInfo = null
            wx.reLaunch({ url: '/pages/login/login' })
          })
        }
      }
    })
  }
})
