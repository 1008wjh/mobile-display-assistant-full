// app.js
const { MERCHANT_BASE_URL, USER_BASE_URL, USER_API_ORIGIN } = require('./utils/config.js')

App({
  globalData: {
    token: '',
    userInfo: null,
    merchantBaseUrl: MERCHANT_BASE_URL,
    userBaseUrl: USER_BASE_URL,
    baseUrl: USER_API_ORIGIN,
    imReady: false,
    messageBadge: 0,
    badgeFallbackTimer: null,
    badgeRefreshTimer: null
  },

  getNavMetrics() {
    const sysInfo = wx.getSystemInfoSync()
    let menuButtonInfo = wx.getMenuButtonBoundingClientRect()
    const statusBarHeight = sysInfo.statusBarHeight || 0

    if (!menuButtonInfo || !menuButtonInfo.top) {
      menuButtonInfo = {
        top: statusBarHeight + 4,
        bottom: statusBarHeight + 36,
        height: 32
      }
    }

    const navGap = menuButtonInfo.top - statusBarHeight
    const navBarHeight = menuButtonInfo.bottom + navGap

    return {
      statusBarHeight,
      navBarHeight,
      navPaddingTop: menuButtonInfo.top,
      navButtonHeight: menuButtonInfo.height || 32,
      navButtonTop: menuButtonInfo.top
    }
  },

  onLaunch() {
    const token = wx.getStorageSync('token')
    const userInfo = wx.getStorageSync('userInfo')
    if (token) {
      this.globalData.token = token
      this.globalData.userInfo = userInfo
      this.initIM()
      this.refreshMessageBadge()
      return
    }
    wx.removeStorageSync('token')
    wx.removeStorageSync('userInfo')
    this.globalData.token = ''
    this.globalData.userInfo = null
    setTimeout(() => {
      wx.reLaunch({ url: '/pages/welcome/welcome' })
    }, 0)
  },

  onShow() {
    this.startBadgeSync()
  },

  onHide() {
    this.stopBadgeSync()
  },

  // 统一请求方法
  // useUserModule: true 表示调用 user-module (8082)，false 表示调用 merchant-module (8080)
  request(options) {
    const { url, method = 'GET', data = {}, auth = false, useUserModule = false } = options
    const BASE_URL = useUserModule ? USER_BASE_URL : MERCHANT_BASE_URL
    const header = { 'Content-Type': 'application/json' }
    if (auth && this.globalData.token) {
      header['Authorization'] = `Bearer ${this.globalData.token}`
    }
    return new Promise((resolve, reject) => {
      wx.request({
        url: `${BASE_URL}${url}`,
        method,
        data,
        header,
        success(res) {
          if (res.statusCode === 401) {
            reject({ code: 401, message: '未登录' })
          } else if (res.data.code === 200) {
            resolve(res.data.data)
          } else {
            reject(res.data)
          }
        },
        fail(err) {
          reject(err)
        }
      })
    })
  },

  initIM() {
    this.request({
      url: '/im/usersig',
      auth: true,
      useUserModule: true
    }).then(data => {
      const imService = require('./utils/im-service.js')
      this.installImBadgeListener(imService)
      imService.initIM(data.sdkAppId, data.userId, data.userSig, (success) => {
        this.globalData.imReady = success
        if (success) {
          this.scheduleMessageBadgeRefresh(300)
        }
      })
    }).catch(() => {})
  },

  /**
   * 检查并申请媒体权限（相机 + 相册）
   * 首次调用会弹出系统授权弹窗，用户拒绝后引导去设置页手动开启
   * @returns {Promise} resolve 表示权限已获取，reject 表示用户拒绝
   */
  authorizeMedia() {
    return new Promise((resolve, reject) => {
      // 先检查相机权限
      wx.getSetting({
        success: (settingRes) => {
          const cameraGranted = settingRes.authSetting['scope.camera']
          const albumGranted = settingRes.authSetting['scope.writePhotosAlbum']

          // 两个权限都已授权，直接通过
          if (cameraGranted && albumGranted) {
            resolve()
            return
          }

          // 有任一权限被明确拒绝（false），引导去设置页
          if (cameraGranted === false || albumGranted === false) {
            wx.showModal({
              title: '需要访问权限',
              content: '需要相机和相册权限才能上传图片，请在设置中开启后重试',
              confirmText: '去设置',
              cancelText: '取消',
              success: (modalRes) => {
                if (modalRes.confirm) {
                  wx.openSetting({
                    success: (openRes) => {
                      // 用户在设置页操作后再次检查
                      const c = openRes.authSetting['scope.camera']
                      const a = openRes.authSetting['scope.writePhotosAlbum']
                      if (c && a) {
                        resolve()
                      } else {
                        reject(new Error('权限未开启'))
                      }
                    },
                    fail: () => reject(new Error('打开设置失败'))
                  })
                } else {
                  reject(new Error('用户取消'))
                }
              }
            })
            return
          }

          // 权限未申请过（undefined），主动发起授权请求
          // 先申请相机
          wx.authorize({
            scope: 'scope.camera',
            success: () => {
              // 再申请相册
              wx.authorize({
                scope: 'scope.writePhotosAlbum',
                success: () => resolve(),
                fail: () => {
                  wx.showModal({
                    title: '需要相册权限',
                    content: '请在设置中开启相册权限后重试',
                    confirmText: '去设置',
                    cancelText: '取消',
                    success: (r) => {
                      if (r.confirm) wx.openSetting()
                    }
                  })
                  reject(new Error('相册权限被拒绝'))
                }
              })
            },
            fail: () => {
              wx.showModal({
                title: '需要相机权限',
                content: '请在设置中开启相机权限后重试',
                confirmText: '去设置',
                cancelText: '取消',
                success: (r) => {
                  if (r.confirm) wx.openSetting()
                }
              })
              reject(new Error('相机权限被拒绝'))
            }
          })
        },
        fail: () => reject(new Error('获取设置失败'))
      })
    })
  },

  // 微信登录（code 失效时自动重试一次）
  login(profile = {}) {
    const doLogin = () => new Promise((resolve, reject) => {
      wx.login({
        success: (loginRes) => {
          const avatar = profile.avatar || ''
          // 只接受腾讯云COS域名的URL，http://tmp/ 等临时路径都视为需要上传
          const isTempAvatar = avatar && !/^https:\/\/displayphone-1254057461\.cos\.ap-beijing\.myqcloud\.com\//.test(avatar)
          this.request({
            url: '/auth/wechat/login',
            method: 'POST',
            data: {
              code: loginRes.code,
              nickname: profile.nickname || '',
              avatar: isTempAvatar ? '' : avatar,
              phoneCode: profile.phoneCode || ''
            },
            useUserModule: true
          }).then(data => {
            this.globalData.token = data.token
            this.globalData.userInfo = data.userInfo
            wx.setStorageSync('token', data.token)
            wx.setStorageSync('userInfo', data.userInfo)
            this.initIM()
            this.startBadgeSync()
            this.refreshMessageBadge()
            if (isTempAvatar) {
              this.uploadAvatarAfterLogin(avatar, profile.nickname, data).then(resolve).catch(() => resolve(data))
            } else {
              resolve(data)
            }
          }).catch(reject)
        },
        fail: reject
      })
    })

    return doLogin().catch(err => {
      const msg = err.message || err.errmsg || ''
      if (msg.includes('invalid code')) {
        return doLogin()
      }
      throw err
    })
  },

  uploadAvatarAfterLogin(tempPath, nickname, loginData) {
    return new Promise((resolve, reject) => {
      wx.uploadFile({
        url: `${USER_BASE_URL}/upload/image/avatar`,
        filePath: tempPath,
        name: 'file',
        header: { Authorization: `Bearer ${this.globalData.token}` },
        success: (uploadRes) => {
          let avatarUrl = ''
          try {
            const body = JSON.parse(uploadRes.data)
            if (body.code === 200 && body.data && body.data.url) {
              avatarUrl = body.data.url
            }
          } catch (e) {}

          // 只有上传成功拿到COS URL才更新头像，否则保留原头像
          if (!avatarUrl) {
            resolve(loginData)
            return
          }

          const userInfo = this.globalData.userInfo || {}
          this.request({
            url: '/user/profile',
            method: 'PUT',
            data: {
              nickname: nickname || userInfo.nickname || '',
              phone: userInfo.phone || '',
              bio: userInfo.bio || '',
              avatar: avatarUrl
            },
            auth: true,
            useUserModule: true
          }).then(() => {
            const nextUserInfo = { ...userInfo, nickname: nickname || userInfo.nickname, avatar: avatarUrl }
            this.globalData.userInfo = nextUserInfo
            wx.setStorageSync('userInfo', nextUserInfo)
            resolve({ ...loginData, userInfo: nextUserInfo })
          }).catch(reject)
        },
        fail: () => {
          // 上传失败不写入临时路径，保留原头像
          resolve(loginData)
        }
      })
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
    const nextCount = Number(count) || 0
    this.globalData.messageBadge = nextCount
    this.applyMessageBadge(nextCount)
  },

  applyMessageBadge(count) {
    const index = 2
    if (count > 0) {
      wx.setTabBarBadge({
        index,
        text: count > 99 ? '99+' : String(count),
        fail: () => {}
      })
      return
    }

    wx.removeTabBarBadge({
      index,
      fail: () => {}
    })
  },

  refreshMessageBadge() {
    if (!this.globalData.token) {
      this.setMessageBadge(0)
      return Promise.resolve(0)
    }

    return this.request({
      url: '/user/conversations',
      data: { page: 1, limit: 1000 },
      auth: true,
      useUserModule: true
    }).then(res => {
      const list = res && res.list ? res.list : []
      const count = list.reduce((sum, item) => sum + (Number(item.unreadCount) || 0), 0)
      this.setMessageBadge(count)
      return count
    }).catch(() => this.globalData.messageBadge || 0)
  }
})
