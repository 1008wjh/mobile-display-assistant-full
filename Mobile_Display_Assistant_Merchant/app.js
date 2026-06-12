const { MERCHANT_API_ORIGIN } = require('./utils/config.js')

App({
  globalData: {
    baseUrl: MERCHANT_API_ORIGIN,
    token: '',
    userInfo: null,
    inventoryBadge: 0,
    messageBadge: 0,
    imReady: false,
    imService: null,
    badgeFallbackTimer: null,
    badgeRefreshTimer: null
  },

  onLaunch() {
    const token = wx.getStorageSync('merchant_token')
    const userInfo = wx.getStorageSync('merchant_info')
    if (token) {
      this.globalData.token = token
      this.globalData.userInfo = userInfo
      this.initIM(userInfo)
      this.refreshMessageBadge()
      return
    }
    wx.removeStorageSync('merchant_token')
    wx.removeStorageSync('merchant_info')
    this.globalData.token = ''
    this.globalData.userInfo = null
    setTimeout(() => {
      wx.reLaunch({ url: '/pages/login/login' })
    }, 0)
  },

  onShow() {
    this.startBadgeSync()
  },

  onHide() {
    this.stopBadgeSync()
  },

  initIM(userInfo) {
    if (!userInfo || !userInfo.id) {
      console.log('[App] 无法初始化IM：用户信息不完整')
      return
    }
    
    const baseUrl = this.globalData.baseUrl
    wx.request({
      url: `${baseUrl}/v1/merchant/im-config`,
      method: 'GET',
      header: {
        'Authorization': `Bearer ${this.globalData.token}`
      },
      success: (res) => {
        if (res.data.code === 200) {
          const data = res.data.data
          const imService = require('./utils/im-service.js')
          this.globalData.imService = imService
          this.installImBadgeListener(imService)
          imService.initIM(data.sdkAppId, data.userId, data.userSig, (success) => {
            this.globalData.imReady = success
            if (success) {
              this.scheduleMessageBadgeRefresh(300)
            }
            console.log('[App] IM初始化', success ? '成功' : '失败')
          })
        }
      },
      fail: (err) => {
        console.error('[App] IM初始化失败', err)
      }
    })
  },

  checkLogin() {
    return !!this.globalData.token
  },

  goLogin() {
    wx.navigateTo({ url: '/pages/login/login' })
  },

  login(profile = {}) {
    return new Promise((resolve, reject) => {
      wx.login({
        success: (loginRes) => {
          if (!loginRes.code) {
            reject(new Error('微信登录凭证获取失败'))
            return
          }
          const avatar = profile.avatar || ''
          // 只接受腾讯云COS域名的URL，http://tmp/ 等临时路径都视为需要上传
          const isTempAvatar = avatar && !/^https:\/\/displayphone-1254057461\.cos\.ap-beijing\.myqcloud\.com\//.test(avatar)
          wx.request({
            url: `${this.globalData.baseUrl}/v1/auth/wechat/login`,
            method: 'POST',
            data: {
              code: loginRes.code,
              nickname: profile.nickname || '',
              avatar: isTempAvatar ? '' : avatar,
              phoneCode: profile.phoneCode || ''
            },
            header: { 'Content-Type': 'application/json' },
            success: (res) => {
              const body = res.data || {}
              if (res.statusCode === 200 && body.code === 200) {
                const data = body.data
                this.globalData.token = data.token
                this.globalData.userInfo = data.userInfo
                wx.setStorageSync('merchant_token', data.token)
                wx.setStorageSync('merchant_info', data.userInfo)
                this.initIM(data.userInfo)
                this.startBadgeSync()
                this.refreshMessageBadge()
                // 登录成功后获取店铺logo
                this.fetchShopLogoAndCache(data.token)
                if (isTempAvatar) {
                  this.uploadAvatarAfterLogin(avatar, profile.nickname, data).then(resolve).catch(() => resolve(data))
                } else {
                  resolve(data)
                }
              } else {
                reject(new Error(body.message || '登录失败'))
              }
            },
            fail: reject
          })
        },
        fail: reject
      })
    })
  },

  uploadAvatarAfterLogin(tempPath, nickname, loginData) {
    return new Promise((resolve, reject) => {
      wx.uploadFile({
        url: `${this.globalData.baseUrl}/v1/upload/image/avatar`,
        filePath: tempPath,
        name: 'file',
        header: { Authorization: `Bearer ${this.globalData.token}` },
        success: (uploadRes) => {
          let avatarUrl = tempPath
          try {
            const body = JSON.parse(uploadRes.data)
            avatarUrl = body.code === 200 && body.data ? body.data.url : tempPath
          } catch (e) {}
          this.refreshWechatProfile(avatarUrl, nickname, loginData).then(resolve).catch(reject)
        },
        fail: reject
      })
    })
  },

  refreshWechatProfile(avatarUrl, nickname, fallbackData) {
    return new Promise((resolve, reject) => {
      wx.login({
        success: (loginRes) => {
          wx.request({
            url: `${this.globalData.baseUrl}/v1/auth/wechat/login`,
            method: 'POST',
            data: {
              code: loginRes.code,
              nickname: nickname || fallbackData.userInfo?.nickname || '',
              avatar: avatarUrl,
              phoneCode: ''
            },
            header: { 'Content-Type': 'application/json' },
            success: (res) => {
              const body = res.data || {}
              if (res.statusCode === 200 && body.code === 200) {
                const data = body.data
                this.globalData.token = data.token
                this.globalData.userInfo = data.userInfo
                wx.setStorageSync('merchant_token', data.token)
                wx.setStorageSync('merchant_info', data.userInfo)
                this.initIM(data.userInfo)
                this.startBadgeSync()
                this.refreshMessageBadge()
                // 登录成功后获取店铺logo
                this.fetchShopLogoAndCache(data.token)
                resolve(data)
              } else {
                reject(new Error(body.message || '资料更新失败'))
              }
            },
            fail: reject
          })
        },
        fail: reject
      })
    })
  },

  // 获取店铺logo并缓存到merchant_info
  fetchShopLogoAndCache(token) {
    wx.request({
      url: `${this.globalData.baseUrl}/v1/merchant/shop-info`,
      method: 'GET',
      header: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${token}`
      },
      success: (res) => {
        const body = res.data || {}
        if (res.statusCode === 200 && body.code === 200 && body.data && body.data.logo) {
          const merchantInfo = wx.getStorageSync('merchant_info') || {}
          merchantInfo.shopLogo = body.data.logo
          wx.setStorageSync('merchant_info', merchantInfo)
          this.globalData.userInfo = merchantInfo
        }
      }
    })
  },

  installImBadgeListener(imService) {
    if (!imService || typeof imService.setBadgeRefreshListener !== 'function') return
    imService.setBadgeRefreshListener(() => {
      this.scheduleMessageBadgeRefresh(300)
    })
  },

  scheduleMessageBadgeRefresh(delay = 0) {
    if (this.globalData.badgeRefreshTimer) {
      clearTimeout(this.globalData.badgeRefreshTimer)
    }
    this.globalData.badgeRefreshTimer = setTimeout(() => {
      this.globalData.badgeRefreshTimer = null
      this.refreshMessageBadge()
    }, delay)
  },

  startBadgeSync() {
    if (!this.globalData.token) return
    this.stopBadgeSync()
    this.refreshMessageBadge()
    this.globalData.badgeFallbackTimer = setInterval(() => {
      this.refreshMessageBadge()
    }, 60000)
  },

  stopBadgeSync() {
    if (this.globalData.badgeFallbackTimer) {
      clearInterval(this.globalData.badgeFallbackTimer)
      this.globalData.badgeFallbackTimer = null
    }
  },

  setMessageBadge(count) {
    this.globalData.messageBadge = Number(count) || 0
    this.refreshCurrentTabBar()
  },

  refreshMessageBadge() {
    const token = this.globalData.token || wx.getStorageSync('merchant_token')
    if (!token) {
      this.setMessageBadge(0)
      return Promise.resolve(0)
    }

    return new Promise((resolve) => {
      wx.request({
        url: `${this.globalData.baseUrl}/v1/conversations`,
        method: 'GET',
        data: { page: 1, limit: 1000 },
        header: {
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${token}`
        },
        success: (res) => {
          const body = res.data || {}
          if (res.statusCode === 200 && body.code === 200) {
            const list = body.data && body.data.list ? body.data.list : []
            const count = list.reduce((sum, item) => sum + (Number(item.unreadCount) || 0), 0)
            this.setMessageBadge(count)
            resolve(count)
            return
          }
          resolve(this.globalData.messageBadge || 0)
        },
        fail: () => {
          resolve(this.globalData.messageBadge || 0)
        }
      })
    })
  },

  refreshCurrentTabBar() {
    const pages = typeof getCurrentPages === 'function' ? getCurrentPages() : []
    const currentPage = pages[pages.length - 1]
    if (currentPage && typeof currentPage.getTabBar === 'function') {
      const tabBar = currentPage.getTabBar()
      if (tabBar && typeof tabBar.updateBadges === 'function') {
        tabBar.updateBadges()
      }
    }
  },

  updateBadges() {
    return this.refreshMessageBadge()
  }
})
